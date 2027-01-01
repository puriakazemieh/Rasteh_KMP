package local.exchange

import com.kazemieh.common.AppResult
import com.kazemieh.common.exchange.*
import com.kazemieh.data.exchange.ExchangeRepositoryImpl
import com.kazemieh.network.exchange.ExchangeApi
import com.kazemieh.network.authorization.StoreAccessApi
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.call.body
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.bearerAuth
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.kazemieh.network.marketplace.MarketplaceApiImpl
import com.kazemieh.network.marketplace.dto.request.CreateProductRequest
import com.kazemieh.network.marketplace.dto.request.UpdateProductRequest
import java.util.UUID

private fun <T> AppResult<T>.ok(): T {
    check(this is AppResult.Success) { "Unexpected response, status " + (this as? AppResult.Error)?.code }
    return data
}

fun main() = runBlocking {
    val connection = readln().split(" ").map(String::toLong)
    val (port, buyer, product, category, city) = connection
    val shopId = connection[5]
    val clients = mutableListOf<HttpClient>()
    fun connect(): ExchangeRepositoryImpl {
        val token = readln()
        val client = HttpClient {
            followRedirects = false
            install(ContentNegotiation) { json(kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }) }
            defaultRequest {
                url("http://127.0.0.1:$port/")
                bearerAuth(token)
            }
        }
        clients.add(client)
        return ExchangeRepositoryImpl(ExchangeApi(client))
    }
    val customer = connect()
    val seller = connect()
    val admin = connect()
    var step = "exchange"
    try {
        check("PLATFORM_ROLE_MANAGE" !in StoreAccessApi(clients.first()).access(null).capabilities)
        check("PLATFORM_ROLE_MANAGE" in StoreAccessApi(clients.last()).access(null).capabilities)
        check((customer.queue() as? AppResult.Error)?.code == 403)
        check(admin.grant(buyer, CreditLimit(500000)).ok().amount == 500000L)
        val input = ListingInput(UUID.randomUUID().toString(), category, city, "هدفون", "سالم", "بهار", true, 3500)
        val ad = seller.create(input).ok()
        check(seller.mine().ok().any { it.id == ad.id })
        check(admin.queue().ok().any { it.id == ad.id })
        check(admin.moderate(ad.id).ok().state == "PENDING")
        check(admin.review(ad.id, AdAction(ad.revision, "APPROVE")).ok().state == "ACTIVE")
        check(customer.browse().ok().any { it.id == ad.id })
        customer.view(ad.id).ok()
        val offer = SendAdMessage(UUID.randomUUID().toString(), null, "موجود است؟", 3100)
        customer.send(ad.id, offer).ok()
        check(customer.contacted().ok().single().id == ad.id)
        check(seller.messages(ad.id).ok().single().offer == 3100L)
        val owner = seller.detail(ad.id).ok()
        val boost = owner.choices.first()
        check(seller.action(ad.id, AdAction(owner.revision, "PROMOTE", boost = boost.code,
            expectedCost = boost.cost, expectedDays = boost.days)).ok().promoted)
        val quote = customer.quote(product).ok()
        check(quote.dues.size == 4)
        val order = customer.purchase(Purchase(UUID.randomUUID().toString(), product, quote.total, quote.dues)).ok()
        val id = requireNotNull(order.orderId)
        check(order.dues.first().paid)
        println("ORDER $id")
        check(readln() == "COMPLETED")
        val plan = customer.plans().ok().single()
        check(plan.status == "COMPLETED")
        for (due in plan.dues.filterNot { it.paid }) customer.pay(id, PayDue(due.number, due.amount)).ok()
        val balance = seller.balances().ok().single()
        check(balance.net == 95003L && balance.canWithdraw)
        step = "prepare publication"
        val publishing = MarketplaceApiImpl(clients[1])
        val publishId = UUID.randomUUID().toString()
        val image = java.io.ByteArrayOutputStream()
        javax.imageio.ImageIO.write(java.awt.image.BufferedImage(18, 22, 1), "png", image)
        val draft = CreateProductRequest(balance.shopId, "کیف", price = 850000.0, stock = 5,
            photo = java.util.Base64.getEncoder().encodeToString(image.toByteArray()))
        step = "open chat"
        val buyerChat = com.kazemieh.network.interaction.InteractionApiImpl(clients[0])
        val sellerChat = com.kazemieh.network.interaction.InteractionApiImpl(clients[1])
        val thread = buyerChat.startConversation(com.kazemieh.network.interaction.dto.request.StartConversationRequest(shopId, product))
        check(sellerChat.getConversation(thread.id).lastProductId == product)
        val chatDraft = com.kazemieh.network.interaction.dto.request.SendMessageRequest(
            "عکس کالا", draft.photo, UUID.randomUUID().toString(),
        )
        val message = buyerChat.sendMessage(thread.id, chatDraft)
        check(message.hasPhoto && buyerChat.sendMessage(thread.id, chatDraft).id == message.id)
        check(sellerChat.getLatestMessages(thread.id).single().id == message.id)
        val chatImage = java.util.Base64.getDecoder().decode(sellerChat.getPhoto(thread.id, message.id))
        check(javax.imageio.ImageIO.read(chatImage.inputStream()).height == 22)
        for (path in listOf(
            "/api/chat/conversations/${thread.id}/messages/${message.id}/photo",
            "/api/chat/conversations/${thread.id}",
        )) {
            check(clients[2].get(path).status.value == 403)
        }
        step = "missing photo"
        val missingPhoto = clients[1].get("/api/chat/conversations/${thread.id}/messages/${message.id + 1}/photo")
        check(missingPhoto.status.value == 404) { "Unexpected missing-photo status ${missingPhoto.status.value}" }
        step = "chat warning"
        val warning = sellerChat.sendMessage(thread.id,
            com.kazemieh.network.interaction.dto.request.SendMessageRequest("لطفا ۵۰۰ تومن بیعانه کارت به کارت کنید تا نگه دارم"))
        check(warning.safetyWarning)
        step = "chat blocking"
        val buyerSafety = com.kazemieh.network.safety.ChatSafetyApiImpl(clients[0])
        val sellerId = connection[6]
        buyerSafety.blockUser(sellerId, "integration test").ok()
        check(clients[1].get("/api/chat/conversations/${thread.id}/messages/${message.id}/photo").status.value == 403)
        buyerSafety.unblockUser(sellerId).ok()
        step = "edit shop"
        val vendor = MarketplaceApiImpl(clients[1])
        val currentShop = vendor.getMyShops().single()
        val expected = com.kazemieh.network.marketplace.dto.request.ShopProfileFields(currentShop.name,
            currentShop.category.orEmpty(), currentShop.address.orEmpty(), currentShop.workingHoursJson.orEmpty(), currentShop.phone.orEmpty())
        val edit = com.kazemieh.network.marketplace.dto.request.EditShopProfileRequest(expected, expected.copy(hours = "۹ تا ۱۷"))
        suspend fun editStatus(client: HttpClient, request: com.kazemieh.network.marketplace.dto.request.EditShopProfileRequest) =
            client.put("/api/shops/$shopId/profile") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.status.value
        check(editStatus(clients[0], edit) == 403)
        check(vendor.updateShopProfile(shopId, edit).workingHoursJson == "۹ تا ۱۷")
        check(vendor.updateShopProfile(shopId, edit).workingHoursJson == "۹ تا ۱۷")
        check(editStatus(clients[1], edit.copy(profile = expected.copy(hours = "stale edit"))) == 409)
        step = "publish product"
        val published = publishing.createProduct(draft, publishId)
        check(publishing.createProduct(draft, publishId).id == published.id)
        step = "canonical name"
        val previousProfile = edit.profile
        val renamed = previousProfile.copy(name = "Parity test shop")
        vendor.updateShopProfile(shopId, edit.copy(expected = previousProfile, profile = renamed))
        val canonical = clients[0].get("/api/v1/search?q=Parity&entityType=SHOP").body<JsonObject>()
        val hit = canonical.getValue("items").jsonArray.single().jsonObject
        check(hit.getValue("legacyShopId").jsonPrimitive.content == shopId.toString())
        check(hit.getValue("title").jsonPrimitive.content == renamed.name)
        val shopLocation = hit.getValue("shopLocationId").jsonPrimitive.content.removePrefix("shop-location:")
        step = "follow shop"
        val trust = com.kazemieh.network.trust.TrustApiImpl(clients[0])
        val followRequest = com.kazemieh.network.trust.FollowShopDto(shopLocation)
        val followCheck = clients[0].post("/api/v1/trust/follows") {
            contentType(ContentType.Application.Json)
            setBody(followRequest)
        }
        if (followCheck.status.value !in 200..299) {
            val diagnostic = followCheck.body<JsonObject>()["errorCode"]?.jsonPrimitive?.content
            println("PROBE_ERROR follow post: HTTP ${followCheck.status.value}, $diagnostic")
            error("Follow POST failed")
        }
        trust.followShop(followRequest)
        step = "list follows"
        check(trust.listFollows().single().shopName == renamed.name)
        step = "review history"
        val text = "بررسی کالا با دادهٔ آزمون"
        val review = clients[0].post("/api/v1/trust/reviews") {
            contentType(ContentType.Application.Json)
            setBody(JsonObject(mapOf("shopLocationId" to JsonPrimitive(shopLocation),
                "rating" to JsonPrimitive(4), "comment" to JsonPrimitive(text),
                "productId" to JsonNull, "reservationId" to JsonNull)))
        }
        check(review.status.value in 200..299)
        check(trust.getActivity(0, 20, "REVIEW").single().reviewText == text)
        check(com.kazemieh.network.trust.TrustApiImpl(clients[1]).getActivity(0, 20, "REVIEW").isEmpty())
        step = "publication photo"
        val picture = requireNotNull(published.imageUrl)
        check(picture == "/api/v1/offers/marketplace/${published.id}/photo")
        val response = clients.first().get(picture) { headers.append("Accept", "image/jpeg, application/json") }
        check(response.status.value == 200 && javax.imageio.ImageIO.read(response.body<ByteArray>().inputStream()).height == 22)
        check(!publishing.updateProduct(published.id, UpdateProductRequest(active = false)).active)
        check(clients.first().get(picture) { headers.append("Accept", "image/jpeg, application/json") }.status.value == 404)
        publishing.deleteProduct(published.id)
        check(publishing.getMyShopProducts(balance.shopId).none { it.id == published.id })
        step = "settlement"
        val request = Payout("IR062960000000100324200001", balance.net, balance.orders, 90000)
        val receipt = seller.payout(balance.shopId, request).ok()
        check(receipt.withdrawals.single().status == "PENDING")
        println("PAYOUT ${receipt.withdrawals.single().id}")
        check(receipt.net == 0L)
        check(seller.payout(balance.shopId, request) is AppResult.Error)
        check("PLATFORM_ROLE_MANAGE" !in StoreAccessApi(clients.last()).access(null).capabilities)
        check((admin.queue() as? AppResult.Error)?.code == 403)
        step = "cart checkout"
        checkCartCheckout(clients[0], clients[1], connection[7], connection[8])
        step = "credit checkout"
        checkCreditCheckout(clients[0], product, connection[8])
        step = "wholesale checkout"
        checkWholesaleCheckout(clients[0], clients[1], city, shopLocation)
        step = "account sessions"
        checkIdentity(port)
        step = "vendor workspace"
        println("REVIEW_VENDOR")
        check(readln() == "REVIEW_READY")
        step = "seller payout review"
        checkPayoutReview(clients[0], clients[2], seller, receipt.withdrawals.single().id, order = balance.orders.single())
        step = "vendor workspace"
        checkVendor(clients[0], clients[1], clients[2], shopId, connection[9])
        step = "marketplace management"
        println("REVIEW_MANAGEMENT")
        val pendingShop = readln().toLong()
        checkManagement(clients[0], clients[1], clients[2], pendingShop, connection[6], connection[9], city, category)
        step = "customer support, savings and gifts"
        println("CUSTOMER_SERVICES")
        val (eligibleVariant, publishedDiscount) = readln().split(" ").map(String::toLong)
        checkCustomerServices(clients[0], clients[1], clients[2], eligibleVariant, publishedDiscount)
        step = "market discovery"
        println("MARKET_DISCOVERY")
        val marketFixture = readln().split(" ")
        checkMarketDiscovery(clients[0], clients[1], clients[2], city, category,
            marketFixture[0].toLong(), marketFixture[1].toLong(), marketFixture[2].toLong(), marketFixture[3])
        step = "direct seller bank verification"
        println("DIRECT_PAYOUT")
        checkDirectPayout(port, shopId, readln().toLong(), customer, seller)
        println("EXCHANGE_OK")
    } catch (failure: Throwable) {
        val line = failure.stackTrace.firstOrNull { it.fileName in setOf("ExchangeProbe.kt", "IdentityProbe.kt", "VendorProbe.kt", "ManagementProbe.kt", "CustomerServicesProbe.kt", "MarketDiscoveryProbe.kt", "PayoutProbe.kt") }?.lineNumber
        val status = (failure as? com.kazemieh.network.common.ApiException)?.code
        println("PROBE_ERROR $step $checkoutStep $identityStep $vendorStep $managementStep $customerServicesStep $discoveryStep: ${failure.javaClass.simpleName}, HTTP $status, line $line")
        throw failure
    } finally {
        clients.forEach { it.close() }
    }
}
