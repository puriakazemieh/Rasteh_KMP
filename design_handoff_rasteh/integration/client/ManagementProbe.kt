package local.exchange

import com.kazemieh.network.authorization.StoreAccessApi
import com.kazemieh.network.common.ApiException
import com.kazemieh.network.exchange.ExchangeApi
import com.kazemieh.common.exchange.ListingInput
import com.kazemieh.network.marketplace.MarketplaceApiImpl
import com.kazemieh.network.marketplace.dto.request.CreateReportRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.UUID
import javax.imageio.ImageIO
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal var managementStep = ""

private suspend fun expectStatus(status: Int, call: suspend () -> Any?) {
    val failure = runCatching { call() }.exceptionOrNull()
    check(failure is ApiException && failure.code == status)
}

internal suspend fun checkManagement(
    buyer: HttpClient, seller: HttpClient, manager: HttpClient, pendingShop: Long,
    sellerId: Long, managerId: Long, city: Long, category: Long,
) {
    val customer = MarketplaceApiImpl(buyer)
    val admin = MarketplaceApiImpl(manager)
    val adminAccess = StoreAccessApi(seller)
    managementStep = "independent manager read"
    expectStatus(403) { StoreAccessApi(buyer).platformManagers() }
    val capabilities = adminAccess.access(null).capabilities
    check("PLATFORM_ROLE_READ" in capabilities && "PLATFORM_ROLE_MANAGE" !in capabilities)
    val managers = adminAccess.platformManagers()
    check(managers.map { it.role }.toSet() == setOf("ADMIN", "SUPERADMIN"))
    check(managers.any { it.userId == sellerId } && managers.any { it.userId == managerId })
    check(seller.post("/api/admin/roles") {
        contentType(ContentType.Application.Json)
        setBody(JsonObject(mapOf("userId" to JsonPrimitive(sellerId), "role" to JsonPrimitive("FIELD_AGENT"))))
    }.status.value == 403)

    managementStep = "persisted shop rejection"
    val original = admin.getAdminShops("PENDING").single { it.id == pendingShop }
    expectStatus(400) { admin.rejectShop(pendingShop, "  ", original.reviewRevision) }
    expectStatus(403) { customer.rejectShop(pendingShop, "بدون مجوز", original.reviewRevision) }
    val rejected = admin.rejectShop(pendingShop, "   سند محل فعالیت ناخواناست  ", original.reviewRevision)
    check(rejected.status == "REJECTED" && rejected.rejectionReason == "سند محل فعالیت ناخواناست")
    check(rejected.reviewedByUserId == managerId && rejected.reviewedAt != null && rejected.reviewRevision == 1L)
    check(admin.getAdminShops("REJECTED").single { it.id == pendingShop } == rejected)
    check(admin.rejectShop(pendingShop, "سند محل فعالیت ناخواناست", original.reviewRevision) == rejected)
    expectStatus(409) { admin.approveShop(pendingShop, original.reviewRevision) }
    check(MarketplaceApiImpl(seller).getMyShops().single { it.id == pendingShop }.rejectionReason == null)

    managementStep = "report decision timeline"
    val report = customer.createReport(CreateReportRequest("SHOP", pendingShop, "مغایرت قیمت"))
    check(report.decisions.isEmpty() && report.decisionRevision == null)
    expectStatus(403) { customer.getAdminReport(report.id) }
    val detail = admin.getAdminReport(report.id)
    check(detail.status == "OPEN" && detail.decisionRevision == 0L && detail.decisions.isEmpty())
    expectStatus(400) { admin.resolveReport(report.id, "UNKNOWN", null, 0L) }
    val resolved = admin.resolveReport(report.id, "RESOLVED", "مدرک بررسی شد", detail.decisionRevision)
    check(resolved.decisions.single().let {
        it.status == "RESOLVED" && it.previousStatus == "OPEN" && it.actorUserId == managerId &&
            it.reason == "مدرک بررسی شد" && it.decidedAt.isNotBlank()
    })
    check(admin.resolveReport(report.id, "RESOLVED", "مدرک بررسی شد", 0L) == resolved)
    val otherAdmin = MarketplaceApiImpl(seller)
    expectStatus(409) { otherAdmin.resolveReport(report.id, "DISMISSED", null, 0L) }
    otherAdmin.resolveReport(report.id, "DISMISSED", null, resolved.decisionRevision)
    val decisions = admin.getAdminReport(report.id).decisions
    check(decisions.map { it.revision } == listOf(2L, 1L))
    check(decisions.first().previousStatus == "RESOLVED" && decisions.first().actorUserId == sellerId)

    managementStep = "server queue and duplicated ad"
    val publicAds = ExchangeApi(buyer)
    val adminAds = ExchangeApi(manager)
    expectStatus(403) { publicAds.moderationPage("", null, null) }
    val description = "بسته‌بندی و تمام متعلقات دستگاه موجود است"
    val input = ListingInput(UUID.randomUUID().toString(), category, city, "كیبورد كمیاب", description, "مرکز", true, 5200)
    val source = publicAds.create(input)
    val duplicate = publicAds.create(input.copy(id = UUID.randomUUID().toString(),
        title = "کیبورد  کمیاب", description = "  " + description.replace(" ", "  ") + "  "))
    val different = ExchangeApi(seller).create(input.copy(id = UUID.randomUUID().toString(), title = "کیبورد کمیاب"))
    val found = adminAds.moderationPage("کیبورد کمیاب", "PENDING", null)
    check(found.items.map { it.id }.toSet() == setOf(source.id, duplicate.id, different.id))
    check(adminAds.moderationPage("کیبورد کمیاب", "APPEALED", null).items.isEmpty())
    check(adminAds.moderationPage(source.id, null, null).items.single().id == source.id)
    val paginated = mutableListOf<String>()
    var cursor: String? = null
    do {
        val page = adminAds.moderationPage("", "PENDING", cursor, 100)
        paginated.addAll(page.items.map { it.id })
        cursor = page.nextCursor
    } while (cursor != null && paginated.size <= 500)
    check(paginated.size == paginated.toSet().size && paginated.indexOf(source.id) >= 210)
    val assessment = requireNotNull(adminAds.moderate(source.id).duplicateAssessment)
    check(!assessment.hasMore && assessment.matches.single().let { it.id == duplicate.id && it.indicator == "TEXT" })
    check(adminAds.moderate(different.id).duplicateAssessment?.matches?.isEmpty() == true)
    check(publicAds.detail(source.id).duplicateAssessment == null)
    expectStatus(403) { publicAds.moderate(source.id) }

    managementStep = "duplicate photo from another seller"
    val bytes = ByteArrayOutputStream()
    check(ImageIO.write(BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB), "png", bytes))
    val photo = Base64.getEncoder().encodeToString(bytes.toByteArray())
    val photoAd = input.copy(id = UUID.randomUUID().toString(), title = "صفحه‌کلید", photo = photo)
    publicAds.create(photoAd)
    val matchingPhoto = ExchangeApi(seller).create(photoAd.copy(
        id = UUID.randomUUID().toString(), title = "صفحه کلید", description = "تصویر یکسان با متن متفاوت",
    ))
    check(adminAds.moderate(photoAd.id).duplicateAssessment?.matches?.single()?.let {
        it.id == matchingPhoto.id && it.indicator == "PHOTO"
    } == true)
}
