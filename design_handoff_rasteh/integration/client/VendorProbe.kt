package local.exchange

import com.kazemieh.network.advanced.AdvancedApiImpl
import com.kazemieh.network.common.safeApiCallRaw
import com.kazemieh.network.interaction.InteractionApiImpl
import com.kazemieh.network.interaction.dto.request.StartConversationRequest
import com.kazemieh.network.onboarding.ApplicationProgressApi
import com.kazemieh.network.onboarding.OnboardingApiImpl
import com.kazemieh.network.onboarding.ReviewDecision
import com.kazemieh.network.onboarding.ShopApplicationRequest
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

internal var vendorStep = ""
    private set

suspend fun checkVendor(buyer: HttpClient, owner: HttpClient, reviewer: HttpClient, shopId: Long, supportId: Long) {
    vendorStep = "daily dashboard"
    val dashboard = AdvancedApiImpl(owner)
    val before = dashboard.getVendorAnalytics(shopId).week
    check(before.size == 7 && before.last().sales >= 100003)
    repeat(2) { check(buyer.get("/api/shops/$shopId").status.value == 200) }
    val today = dashboard.getVendorAnalytics(shopId).week.last()
    check(today.visits == before.last().visits + 2)
    check(runCatching { AdvancedApiImpl(buyer).getVendorAnalytics(shopId) }.isFailure)

    vendorStep = "scoped inbox and support member"
    val chats = InteractionApiImpl(buyer)
    val conversation = chats.startConversation(StartConversationRequest(shopId))
    check(InteractionApiImpl(owner).getShopConversations(shopId, 0).items.all { it.shopId == shopId })
    check(runCatching { chats.getShopConversations(shopId, 0) }.isFailure)
    check(runCatching { InteractionApiImpl(reviewer).getShopConversations(shopId, 0) }.isFailure)
    val invite = safeApiCallRaw<JsonObject> {
        owner.post("/api/shops/$shopId/memberships") {
            contentType(ContentType.Application.Json)
            setBody(JsonObject(mapOf("userId" to kotlinx.serialization.json.JsonPrimitive(supportId),
                "role" to kotlinx.serialization.json.JsonPrimitive("SUPPORT"))))
        }
    }
    val membershipId = invite.getValue("id").jsonPrimitive.content
    check(reviewer.post("/api/shops/$shopId/memberships/$membershipId/accept").status.value in 200..299)
    val support = InteractionApiImpl(reviewer)
    check(support.getShopConversations(shopId, 0).items.any { it.id == conversation.id && it.customerName != null })
    check(support.getConversation(conversation.id).shopId == shopId)
    check(runCatching { support.getShopConversations(shopId + 10000, 0) }.isFailure)

    vendorStep = "private evidence and ownership"
    val application = OnboardingApiImpl(buyer)
    val progress = ApplicationProgressApi(buyer)
    val adminProgress = ApplicationProgressApi(reviewer)
    val draft = application.createDraft(ShopApplicationRequest(UUID.randomUUID().toString(),
        "Ownership fixture", "09120000622", "Test market"))
    val raster = java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_RGB)
    val image = java.io.ByteArrayOutputStream().also { javax.imageio.ImageIO.write(raster, "png", it) }
    val photo = java.util.Base64.getEncoder().encodeToString(image.toByteArray())
    val document = progress.upload(draft.id, photo)
    check(progress.upload(draft.id, photo).id == document.id)
    check(progress.detail(draft.id).documents.single().available)
    check(runCatching { ApplicationProgressApi(owner).document(draft.id, document.id) }.isFailure)
    check(adminProgress.document(draft.id, document.id).isNotEmpty())
    check(application.consent(draft.id).status == "CONSENTED")
    check(application.submit(draft.id).status == "SUBMITTED")
    check(OnboardingApiImpl(reviewer).review(draft.id, ReviewDecision("APPROVED", null)).status == "CLAIM_PENDING")
    check(progress.sendCode(draft.id).let { it.sent && it.retryAfterSeconds == 120 })
    check(progress.sendCode(draft.id).let { !it.sent && it.retryAfterSeconds in 1..120 })
    println("READ_VENDOR_CODE ${draft.id}")
    val code = readln()
    check(runCatching { progress.verify(draft.id, "000000") }.isFailure)
    progress.verify(draft.id, code)
    check(progress.detail(draft.id).claimStatus == "VERIFIED")
    check(adminProgress.reviewClaims().any { it.id == draft.id })
    adminProgress.approve(draft.id)
    check(progress.mine().first { it.id == draft.id }.status == "ACTIVE")
    check(runCatching { adminProgress.approve(draft.id) }.isFailure)
}
