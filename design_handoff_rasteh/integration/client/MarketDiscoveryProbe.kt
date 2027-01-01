package local.exchange

import com.kazemieh.common.discovery.MarketPoint
import com.kazemieh.common.exchange.AdAction
import com.kazemieh.common.exchange.ListingInput
import com.kazemieh.network.common.ApiException
import com.kazemieh.network.discovery.DiscoveryFeedApiImpl
import com.kazemieh.network.discovery.SaveSearchDto
import com.kazemieh.network.exchange.ExchangeApi
import com.kazemieh.network.marketplace.MarketplaceApiImpl
import io.ktor.client.HttpClient
import java.util.UUID
import java.util.Base64
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

internal var discoveryStep = ""

internal suspend fun checkMarketDiscovery(
    buyer: HttpClient, seller: HttpClient, manager: HttpClient, city: Long, category: Long,
    location: Long, shop: Long, product: Long, areaId: String,
) {
    val discovery = DiscoveryFeedApiImpl(buyer)
    discoveryStep = "stable neighborhood directory"
    val pages = discovery.neighborhoods(city, "كیان", 0)
    val area = pages.items.single { it.id == areaId }
    check(area.name == "کیان" && area.cityId == city)
    check(discovery.neighborhoods(city + 1, "کیان", 0).items.none { it.id == areaId })

    discoveryStep = "published directions"
    val route = discovery.marketRoute(location, shop)
    check(route.source == "PUBLISHED" && route.steps.map { it.title } == listOf("ورودی شرقی", "طبقهٔ اول", "واحد ۱۲"))
    check(route.steps[1].distanceMeters == 40)
    val wrongMarket = runCatching { discovery.marketRoute(location + 200, shop) }.exceptionOrNull()
    check((wrongMarket as? ApiException)?.code == 404)

    discoveryStep = "manual and GPS feeds"
    val origin = MarketPoint(35.701, 51.401)
    val nearby = discovery.getLocalFeed(neighborhoodId = areaId, point = origin)
    check(requireNotNull(nearby.single().distanceMeters) in 90..190)
    check(discovery.getLocalFeed(neighborhoodId = areaId).single().distanceMeters == null)
    check(discovery.getLocalFeed(neighborhoodId = areaId, point = MarketPoint(36.0, 51.0)).isEmpty())

    discoveryStep = "seller specs and real distance"
    val market = MarketplaceApiImpl(buyer)
    val comparison = market.compareProducts(product, origin)
    check(requireNotNull(comparison.first().sellerDistanceMeters) in 90..190)
    check(comparison.first().specifications.single().let { it.label == "ظرفیت" && it.value == "۲۵۶ گیگابایت" })
    check(market.compareProducts(product, null).all { it.sellerDistanceMeters == null })

    discoveryStep = "saved snapshot and effective filters"
    val saved = discovery.saveSearch(SaveSearchDto("کالای مسیر", cityId = city, maxPriceMinorUnits = 90000,
        minPriceMinorUnits = 10000, categoryId = category, sort = "cheapest", freshOnly = true, filterVersion = 1,
        condition = "NEW", neighborhoodIds = listOf(areaId)))
    val restored = discovery.listSavedSearches().single { it.id == saved.id }
    check(saved == restored && restored.filterVersion == 1 && restored.cityId == city && restored.categoryId == category)
    check(restored.minPriceMinorUnits == 10000L && restored.maxPriceMinorUnits == 90000L && restored.freshOnly &&
        restored.sort == "cheapest" && restored.condition == "NEW" && restored.neighborhoodIds == listOf(areaId))
    val reopened = market.searchProducts(restored.queryRaw, null, restored.condition, restored.minPriceMinorUnits?.div(10),
        restored.maxPriceMinorUnits?.div(10), restored.sort, restored.cityId, restored.categoryId, restored.freshOnly,
        restored.neighborhoodIds)
    check(reopened.any { it.id == product })
    check(market.searchProducts(restored.queryRaw, null, null, 1000L, 9000L, "cheapest",
        city + 400, restored.categoryId, true).isEmpty())
    check(market.searchProducts(restored.queryRaw, null, "USED", 1000L, 9000L, "cheapest",
        city, restored.categoryId, true, restored.neighborhoodIds).isEmpty())
    check(market.searchProducts(restored.queryRaw, null, "NEW", 1000L, 9000L, "cheapest",
        city, restored.categoryId, true, listOf(UUID.randomUUID().toString())).isEmpty())
    val older = discovery.saveSearch(SaveSearchDto("Legacy query"))
    check(discovery.listSavedSearches().single { it.id == older.id }.filterVersion == 0)
    check(DiscoveryFeedApiImpl(seller).listSavedSearches().none { it.id == saved.id || it.id == older.id })

    discoveryStep = "listing neighborhood association"
    val source = ListingInput(UUID.randomUUID().toString(), category, city, "آگهی کیان", "متن آگهی محله",
        "نام قدیمی", false, 2000, neighborhoodId = areaId, photos = listOf(testPhoto(0), testPhoto(0x44aa44)))
    val listings = ExchangeApi(seller)
    val ad = listings.create(source)
    check(ad.neighborhood == "کیان" && ad.photos.size == 2 && ad.photo == ad.photos.first())
    check(listings.create(source).photos == ad.photos)
    check(listings.detail(ad.id).photos == ad.photos)
    val changedMedia = runCatching { listings.create(source.copy(photos = source.photos.orEmpty().reversed())) }.exceptionOrNull()
    check((changedMedia as? ApiException)?.code == 400)
    ExchangeApi(manager).review(ad.id, AdAction(ad.revision, "APPROVE"))
    val browse = ExchangeApi(buyer)
    check(browse.browse(listOf(areaId)).single().id == ad.id)
    check(browse.browse(listOf(UUID.randomUUID().toString())).isEmpty())
    val mismatched = runCatching { listings.create(source.copy(id = UUID.randomUUID().toString(), cityId = city + 40)) }.exceptionOrNull()
    check((mismatched as? ApiException)?.code == 400)
}


private fun testPhoto(color: Int): String {
    val image = BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB)
    image.setRGB(16, 16, color)
    val bytes = ByteArrayOutputStream()
    check(ImageIO.write(image, "png", bytes))
    return Base64.getEncoder().encodeToString(bytes.toByteArray())
}
