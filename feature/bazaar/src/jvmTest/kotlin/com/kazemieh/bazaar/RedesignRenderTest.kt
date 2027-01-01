package com.kazemieh.bazaar

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import com.kazemieh.bazaar.component.LocalMarketImage
import org.jetbrains.compose.resources.decodeToImageBitmap
import androidx.compose.runtime.remember
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.kazemieh.domain.marketplace.Shop
import kotlin.test.assertTrue
import androidx.compose.ui.unit.dp
import com.kazemieh.domain.marketplace.Report
import com.kazemieh.domain.pricing.DailyPriceHistoryPoint
import androidx.compose.material3.Surface
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.kazemieh.common.exchange.*
import com.kazemieh.common.AppResult
import com.kazemieh.common.auth.AccountSession
import com.kazemieh.settings.ConnectedDevicesContent
import com.kazemieh.settings.ConnectedDevicesState
import com.kazemieh.common.AppLanguage
import com.kazemieh.common.AppThemeMode
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.Res as DesignRes
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlinx.coroutines.runBlocking
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.ProvideWindowSizeClass
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Rasteh
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class RedesignRenderTest {
    @Test
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun renderResponsiveContent() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        try { renderRoutes() } finally { Dispatchers.resetMain() }
    }

    private fun renderRoutes() {
        // Only individual handoff photographs are supplied to the real image component.
        val photos = listOf("generated", "generated-2", "generated-6", "generated-7", "generated-5", "generated-8")
            .mapNotNull { name ->
                File("../../$name.png").takeIf { it.isFile }?.let { name to it.readBytes().decodeToImageBitmap() }
            }.toMap()
        if ("generated-2" in photos && "generated-7" in photos) {
            val query = photos.getValue("generated-2").signature()
            assertEquals(0, photoDistance(query, query))
            assertTrue(photoDistance(query, photos.getValue("generated-7").signature()) > 0)
        }
        val categories = listOf("کیف و کفش", "پوشاک", "دیجیتال", "طلا", "خانه", "کتاب", "بازی", "زیبایی", "مبل", "همه")
        val icons = listOf("bag", "clothing", "mobile", "gold", "appliances", "book", "toy", "cosmetics", "sofa", "all")
        val home = RastehHomeState(
            rastehs = AppResult.Success(categories.mapIndexed { i, label -> Rasteh(i.toLong(), label, null, icons[i], i) }),
            newestProducts = AppResult.Success(listOf("کیف چرم آوا", "کتانی مدل سئول").mapIndexed { i, name ->
                Product(i.toLong(), 1, "چرم مهرا", name = name, description = "چرم طبیعی گاوی با بند بلند جداشدنی و دو جیب داخلی.",
                    price = if (i == 0) 2450000.0 else 1890000.0,
                    oldPrice = null, discountPercent = null, condition = "NEW", stock = 10,
                    categoryName = "کیف و کفش", emoji = null, imageUrl = if (i == 0) "generated-2" else "generated-6",
                    active = true, purchasable = true, shopLogo = "generated-7", shopLocation = "طبقه اول",
                    shopReviews = 28, shopRating = 4.9, catalogVariantId = 5)
            }),
        )
        val admin = AdminManageState(reports = AppResult.Success(listOf(
            Report(1, 0, "PRODUCT", 23, "قیمت نادرست", "OPEN", null),
            Report(2, 0, "SHOP", 42, "اطلاعات تماس ناقص", "OPEN", null),
        )))
        val product = (home.newestProducts as AppResult.Success).data.first().copy(isBuyable = true)
        val store = Shop(
            1, null, "بازار", null, "کیف", null, "فروشگاه آزمایشی", null, null, "BUYABLE",
            true, 4.5, 1, 0, null, true, true, null, null, null, null, null, null, null, "APPROVED",
        )
        val storefront = store.copy(name = "چرم مهرا", coverUrl = "generated-7", rating = 4.9, reviewsCount = 28,
            locationName = "بازار بزرگ تهران", floor = "طبقه اول", workingHoursJson = "شنبه تا پنجشنبه، ۹ تا ۲۰",
            phone = "۰۲۱", address = "طبقه اول، پلاک ۲۴")
        val products = listOf(product, product.copy(id = 2, name = "ساعت کلاسیک", imageUrl = "generated", price = 4800000.0),
            product.copy(id = 3, name = "کتانی", imageUrl = "generated-6"))
        val sellers = listOf(product.copy(id = 4, shopId = 2, shopName = "کیف پارسه", price = 2500000.0, shopRating = 4.5),
            product.copy(id = 5, shopId = 3, shopName = "گالری باران", price = 2700000.0, shopRating = 4.8))
        assertTrue(product.sameCartOffer(product))
        assertTrue(!product.sameCartOffer(product.copy(price = 10.0)))
        assertTrue(!product.sameCartOffer(product.copy(stock = 0)))
        assertTrue(!product.sameCartOffer(product.copy(catalogVariantId = null)))
        assertTrue(!product.sameCartOffer(product.copy(shopId = 2)))
        assertEquals(product, orderedSellers(sellers + product, false).first())
        assertEquals(4.9, orderedSellers(sellers + product, true).first().shopRating)
        val ad = Listing("d8fe505f-675d-4ba0-9c52-3b1a9d72fbbc", "هدفون بی‌سیم", "همراه جعبه، امکان تست حضوری",
            "صوتی", "تهران", "بهار", true, 520000, "ACTIVE", 3, 45, "2026-12-07",
            choices = listOf(Boost("TOP",35000,7), Boost("URGENT",55000,3), Boost("EXTEND",25000,30)),
            messages = 4, offers = 2, week = listOf(4L,8L,9L,3L,7L,8L,6L))
        val pending = ad.copy(state = "PENDING")
        val rejected = ad.copy(state = "REJECTED", events = listOf(AdEvent("REJECT", "تصویر نامرتبط است", "2026-12-08")))
        val credit = CreditPlan(1, product.name, 800000, 1800000, 1500000, (1..4).map {
            Due(it, 200000, "2027-0$it-01", false)
        }, quantity = 2, shipping = 6000, delivery = "COURIER", availableStock = 8, gatewayEnabled = true,
            fullPayment = Due(1, 800000, "2027-01-01", false))
        val samples = MarketRouteSamples(products, storefront)
        val directory = File("build/reports/redesign").apply { mkdirs() }
        val failed = mutableSetOf<String>()
        val failures = mutableListOf<Throwable>()
        for (width in listOf(320, 390, 600)) for (scale in listOf(1f, 1.5f)) {
            for (mode in listOf(AppThemeMode.LIGHT, AppThemeMode.DARK)) for (screen in listOf("home", "admin", "offline", "history", "product", "shop", "stores", "faq", "shopEdit", "perks", "shopQr", "cityPicker", "permissions", "results", "trustActivity",
                "adPending", "activeAd", "promoteAd", "closeAd", "credit", "installments", "myInstallments", "myAds",
                "moderationQueue", "moderationDetail", "appeal", "payout", "bookmarks", "bookmarksEmpty", "bookmarksOffline", "bookmarksLoading", "shopInfo", "reviews", "localListing", "sellers", "compareSpecs", "priceAlert", "visualSearch", "connectedDevices") + samples.keys) {
                if (screen in failed) continue
                try {
                    val scene = ImageComposeScene(width, 844, Density(1f, scale), LayoutDirection.Rtl) {
                        CompositionLocalProvider(LocalMarketImage provides { name -> photos[name] }) {
                        AppTheme(mode) {
                            ProvideWindowSizeClass {
                                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                    when (screen) {
                                        "connectedDevices" -> ConnectedDevicesContent(
                                            ConnectedDevicesState(AppResult.Success(listOf(
                                                AccountSession("first", "ANDROID", "2026-12-24T11:20:00Z", "2027-01-01T08:30:00Z", true),
                                                AccountSession("second", "WEB", "2026-12-27T09:20:00Z", "2026-12-30T10:10:00Z", false),
                                            ))), {}, {}, {},
                                        )
                                        "bookmarks", "bookmarksEmpty", "bookmarksOffline", "bookmarksLoading" -> {
                                            val saved = com.kazemieh.domain.interaction.Bookmark(1, null, null, null, 1, product.name,
                                                null, imageUrl = "generated-2", productPrice = 2450000)
                                            BookmarkContent(when (screen) {
                                                "bookmarksLoading" -> AppResult.Loading
                                                "bookmarksEmpty" -> AppResult.Success(emptyList())
                                                "bookmarksOffline" -> AppResult.Error("offline")
                                                else -> AppResult.Success(listOf(saved, saved.copy(id = 2, productId = 2, productName = "کتانی مدل سئول", imageUrl = "generated-6")))
                                            }, {}, {}, {}, {}, {}, {})
                                        }
                                        "adPending", "activeAd", "promoteAd", "closeAd", "credit", "installments",
                                        "myInstallments", "myAds", "moderationQueue", "moderationDetail", "appeal", "payout" -> {
                                            Column(Modifier.fillMaxSize().padding(18.dp)) {
                                                when (screen) {
                                                    "credit", "installments" -> CreditQuote(credit, screen == "installments", false, {}) {}
                                                    "myInstallments" -> PlanSummary(credit.copy(orderId = 21, status = "COMPLETED",
                                                        dues = credit.dues.map { it.copy(paid = it.number == 1) }), false) {}
                                                    "payout" -> SettlementSummary(SellerBalance(1, store.name, 800000, 40000,
                                                        210000, 760000, listOf(21), listOf(CashOut(8, 95000, "PENDING", "1324", null, "VERIFIED", "ملت")), canWithdraw = true), false) { _, _ -> }
                                                    "myAds" -> ListingList(listOf(ad, pending.copy(id = "pending")), ExchangePage.Mine, false) {}
                                                    "moderationQueue" -> ModerationQueueContent("", "",
                                                        listOf(pending, ad.copy(id = "b", state = "APPEALED"), ad.copy(id = "c", state = "REPORTED")),
                                                        false, false, null, true, {}, {}, {}, {}, {})
                                                    "moderationDetail" -> ListingDetails(pending.copy(
                                                        duplicateAssessment = DuplicateAssessment(emptyList(), false)),
                                                        ExchangePage.Review, false, startChat = {}) {}
                                                    else -> ListingDetails(when (screen) {
                                                        "appeal" -> rejected
                                                        "adPending" -> pending
                                                        else -> ad
                                                    }, ExchangePage.Mine, false, when (screen) {
                                                        "closeAd" -> "CLOSE"
                                                        "promoteAd" -> "PROMOTE"
                                                        "appeal" -> "APPEAL"
                                                        else -> ""
                                                    }, {}) {}
                                                }
                                            }
                                        }
                                        "shopQr" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                            StoreCodeContent(store.name, "https://example.org/p/shops/123")
                                        }
                                        "cityPicker" -> Column(Modifier.fillMaxSize().padding(18.dp)) {
                                            CityOption("تهران", "تهران", false) {}
                                            CityOption("کرج", "البرز", true) {}
                                        }
                                        "permissions" -> Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(stringResource(Resources.String.PlatformManagers), style = MaterialTheme.typography.titleLarge)
                                            OutlinedTextField("", {}, Modifier.fillMaxWidth(), singleLine = true,
                                                label = { Text(stringResource(Resources.String.PlatformManagerSearch)) })
                                            PlatformManagerCard(com.kazemieh.domain.authorization.PlatformManager(
                                                "a", 21, "آرمان صالحی", "SUPERADMIN", "2026-01-08"))
                                            PlatformManagerCard(com.kazemieh.domain.authorization.PlatformManager(
                                                "b", 31, "نسترن ملکی", "ADMIN", "2026-01-10"))
                                        }
                                        "results" -> Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            CanonicalSearchResultCard(com.kazemieh.domain.search.CanonicalSearchResult(
                                                "1", com.kazemieh.domain.search.SearchEntityType.PRODUCT, product.name, "2", store.name,
                                                priceMinorUnits = 200000, availableQuantity = 1, verified = true,
                                            ))
                                            CanonicalSearchResultCard(com.kazemieh.domain.search.CanonicalSearchResult(
                                                "2", com.kazemieh.domain.search.SearchEntityType.SHOP, store.name, "2", store.name, stale = true,
                                            ))
                                        }
                                        "trustActivity" -> Column(Modifier.fillMaxSize().padding(18.dp)) {
                                            ActivityRow(com.kazemieh.domain.trust.ActivityItem("a", "REPORT", "در انتظار", "گزارش فروشگاه"))
                                        }
                                        "shopEdit" -> Column(
                                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                                        ) {
                                            Text("ویرایش فروشگاه", style = MaterialTheme.typography.titleLarge)
                                            ShopDraftFields(UnsentShop("فروشگاه نمونه", "پوشاک", "بازار", "شنبه تا چهارشنبه", "")) {}
                                            androidx.compose.material3.Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                                                Text("ذخیرهٔ تغییرات")
                                            }
                                        }
                                        "perks" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(stringResource(Resources.String.CustomerSavings), style = MaterialTheme.typography.titleLarge)
                                            CustomerDiscountCard(com.kazemieh.common.services.CustomerDiscount(
                                                1, "MEHRA15", "PERCENTAGE", 15.0, 10_000_000.0, 3_000_000.0,
                                                null, "2026-10-23T20:29:59Z", "CLAIMED",
                                            ), true, {}, {})
                                            RewardProgress(com.kazemieh.domain.loyalty.UserStampCard(stampsEarned = 3),
                                                com.kazemieh.domain.loyalty.ShopStampProgram(titleFa = "کارت آزمایشی", rewardDescriptionFa = "ارسال رایگان"))
                                        }
                                        "faq" -> com.kazemieh.support.ContactUsScreen({}, {}, {}, {}) {
                                            Text(stringResource(Resources.String.SupportMyTickets), style = MaterialTheme.typography.titleMedium)
                                            com.kazemieh.support.SupportTicketCard(com.kazemieh.common.services.SupportTicket(
                                                "fixture", "پیگیری بازپرداخت", "ANSWERED", "2026-10-23T09:00:00Z",
                                            )) {}
                                        }
                                        "home" -> HomeContent(home.copy(newestShops = AppResult.Success(listOf(storefront.copy(logoUrl = "generated-7")))), {}, {}, {}, {}, {}, {})
                                        "stores" -> HomeContent(home.copy(homeTab = HomeTab.SHOPS, newestShops = AppResult.Success(listOf(storefront))), {}, {}, {}, {}, {}, {})
                                        "sellers", "compareSpecs", "priceAlert" -> SellerComparison(
                                            if (screen == "compareSpecs") listOf(product.copy(sellerDistanceMeters = 350,
                                                specifications = listOf(com.kazemieh.common.discovery.ComparisonSpec("material", "جنس رویه", "چرم طبیعی")))) +
                                                sellers.map { it.copy(sellerDistanceMeters = 640, specifications = listOf(
                                                    com.kazemieh.common.discovery.ComparisonSpec("material", "جنس رویه", "چرم مصنوعی"),
                                                )) } else listOf(product) + sellers, null, {}, { _, _ -> },
                                            startSpecs = screen == "compareSpecs", startAlert = screen == "priceAlert")
                                        "shop", "shopInfo", "reviews" -> ShopContent(
                                            saved = emptySet(), pending = emptySet(), onBookmark = {}, retry = {},
                                            shop = storefront, products = AppResult.Success(products),
                                            reviews = AppResult.Success(listOf(com.kazemieh.domain.marketplace.Review(
                                                1, 1, 2, "مینا", 5, "دوخت کیف مرتب است.", null))),
                                            tab = when (screen) { "shop" -> 0; "reviews" -> 3; else -> 4 },
                                            onTab = {}, orderBusyProductId = null, onMessage = {}, onOffer = {}, onBuy = {},
                                            onProduct = {}, onAddReview = {}, onReport = {}, onOpenDirectory = {},
                                            onOpenTrustCard = {}, onOpenVerifiedReviews = {},
                                        )
                                        "product", "localListing" -> Column(Modifier.fillMaxSize()) {
                                            val item = if (screen == "product") product else product.copy(isBuyable = false,
                                                purchasable = false, catalogVariantId = null, condition = "USED", imageUrl = "generated-5",
                                                name = "هدفون استودیو", categoryName = "صوتی", description = "امکان تست حضوری")
                                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp)) {
                                                ProductOverview(item, false, false, if (item.isBuyable) sellers else emptyList(), {}, {}, {}, {})
                                            }
                                            StickyBar(item, false, {}, {}, {}, {})
                                        }
                                        "admin" -> Column(Modifier.fillMaxSize()) {
                                            AdminSections(1, 12, 2) {}
                                            ReportList(admin, {}) { _, _, _ -> }
                                        }
                                        "offline" -> HomeContent(home.copy(rastehs = AppResult.Error("offline"),
                                            newestProducts = AppResult.Error("offline")), {}, {}, {}, {}, {}, {})
                                        "visualSearch" -> PhotoSearchContent(photos["generated-2"],
                                            AppResult.Success(products), false, {}, {}, {}, {}, capture = {})
                                        in samples.keys -> samples.Render(screen, mode)
                                        "history" -> Column(Modifier.fillMaxSize().padding(18.dp)) {
                                            DailyPriceChart(listOf(120L, 114L, 123L, 109L, 112L).mapIndexed { i, price ->
                                                DailyPriceHistoryPoint("2026-01-0${i + 1}", price, price, price, 1)
                                            })
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                    try {
                        scene.render().use { image ->
                            assertEquals(width, image.width)
                            File(directory, "$screen-$width-$scale-$mode.png").writeBytes(checkNotNull(image.encodeToData()).bytes)
                        }
                    } finally {
                        scene.close()
                    }
                } catch (error: Exception) {
                    failed.add(screen)
                    failures += IllegalStateException("$screen-$width-$scale-$mode", error)
                }
            }
        }
        if (failed.isNotEmpty()) throw AssertionError("Render failed for $failed").apply {
            failures.forEach(::addSuppressed)
        }
    }

    @Test
    @OptIn(ExperimentalResourceApi::class)
    fun typographyUsesTheSameBilingualFamilyInEveryRole() {
        val sample = "راسته پ چ ژ گ ک ی ۰۱۲۳۴۵۶۷۸۹ Rasteh 0123456789"
        runBlocking {
            for (weight in listOf("regular", "medium", "bold", "extrabold")) {
                val data = DesignRes.readBytes("font/vazirmatn_$weight.ttf")
                val face = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, data.inputStream())
                assertTrue(face.family.startsWith("Vazirmatn"), face.family)
                assertEquals(-1, face.canDisplayUpTo(sample), "Missing a glyph in Vazirmatn $weight")
            }
        }

        for (mode in listOf(AppThemeMode.LIGHT, AppThemeMode.DARK)) for (language in AppLanguage.entries) {
            var checked = false
            val scene = ImageComposeScene(390, 320, Density(1f), LayoutDirection.Ltr) {
                AppTheme(mode, language) {
                    val typography = MaterialTheme.typography
                    val font = AppFont()
                    val styles = listOf(
                        typography.displayLarge, typography.displayMedium, typography.displaySmall,
                        typography.headlineLarge, typography.headlineMedium, typography.headlineSmall,
                        typography.titleLarge, typography.titleMedium, typography.titleSmall,
                        typography.bodyLarge, typography.bodyMedium, typography.bodySmall,
                        typography.labelLarge, typography.labelMedium, typography.labelSmall,
                        LocalTextStyle.current,
                    )
                    assertTrue(styles.all { it.fontFamily == font }, "$mode / $language")
                    checked = true
                    Text(sample, style = typography.headlineSmall)
                }
            }
            try {
                scene.render().close()
                assertTrue(checked)
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun liveThemeSwitchPreservesRememberedState() {
        val mode = mutableStateOf(AppThemeMode.LIGHT)
        var initial: Any? = null
        var latest: Any? = null
        val scene = ImageComposeScene(390, 844, Density(1f), LayoutDirection.Rtl) {
            AppTheme(mode.value) {
                val marker = remember { Any() }
                if (initial == null) initial = marker
                latest = marker
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
            }
        }
        try {
            fun frame(next: AppThemeMode): ByteArray {
                mode.value = next
                // Flush snapshot notifications before drawing the next frame offscreen.
                androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
                scene.render().close()
                return scene.render().use { checkNotNull(it.encodeToData()).bytes }
            }
            val light = frame(AppThemeMode.LIGHT)
            val dark = frame(AppThemeMode.DARK)
            assertTrue(!light.contentEquals(dark))
            assertTrue(light.contentEquals(frame(AppThemeMode.LIGHT)))
            assertTrue(initial != null && initial === latest)
        } finally {
            scene.close()
        }
    }
}
