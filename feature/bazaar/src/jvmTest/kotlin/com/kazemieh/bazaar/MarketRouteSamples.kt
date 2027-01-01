package com.kazemieh.bazaar

import com.kazemieh.common.checkout.CheckoutLine
import com.kazemieh.common.checkout.CheckoutQuote
import com.kazemieh.common.checkout.CheckoutReceipt
import com.kazemieh.common.checkout.ReceiptLine
import com.kazemieh.domain.address.Address
import androidx.compose.runtime.Composable
import com.kazemieh.common.AppResult
import com.kazemieh.domain.advanced.*
import com.kazemieh.domain.interaction.*
import com.kazemieh.domain.marketplace.*
import com.kazemieh.domain.services.*
import com.kazemieh.domain.discovery.*
import com.kazemieh.domain.features.*
import com.kazemieh.domain.indoor.*
import com.kazemieh.domain.meetup.*
import com.kazemieh.domain.reviews.*
import com.kazemieh.domain.rfq.*
import com.kazemieh.domain.safety.*
import com.kazemieh.domain.scorecard.*
import com.kazemieh.domain.wholesale.*
import kotlinx.coroutines.flow.emptyFlow
import com.kazemieh.auth.screen.*
import com.kazemieh.cart.*
import com.kazemieh.cart.checkout.*
import com.kazemieh.cart.payment_completed.*
import com.kazemieh.settings.*
import com.kazemieh.orders.tracking.*
import com.kazemieh.profile.*
import com.kazemieh.profile.club.*
import com.kazemieh.domain.wallet.*
import com.kazemieh.domain.story.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import com.kazemieh.main.*
import java.lang.reflect.Proxy

// Only used by the JVM scene test. A missing read or a write must fail the test.
private inline fun <reified T> fixtures(vararg data: Pair<String, Any>): T {
    val responses = mapOf(*data)
    return Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        AppResult.Success(responses.getValue(method.name))
    } as T
}

internal class MarketRouteSamples(private val products: List<Product>, private val shop: Shop) {
    private val date = "2026-10-23T09:00:00Z"
    private val advanced = fixtures<AdvancedRepository>(
        "getPosts" to listOf(Post(1, "مینا", "ورودی بازار تا چه ساعتی باز است؟", 2, date)),
        "getSubscription" to Subscription("VIP", false, null),
        "getNotifications" to listOf(NotificationItem(1, "سفارش آماده تحویل است", shop.name, false, date),
            NotificationItem(2, "پیشنهاد شما ثبت شد", products.first().name, true, date)),
        "getEvents" to listOf(MallEvent(1, 1, "نمایشگاه پاییزه", "طبقه اول بازار", date, date)),
        "getMyReferral" to Referral("TEST1234", 2, "PENDING"),
        "getWarranties" to listOf(Warranty(1, "ساعت کلاسیک", "DEMO", "2027-10-23", date)),
        "getActivity" to listOf(ActivityItem("ORDER", "خرید از بازار", "320000", date)),
        "getParking" to listOf(ParkingSession(1, "B-12", date, null, 24000.0, false)),
        "getLive" to listOf(LiveSession(1, 1, shop.name, "معرفی محصولات", "LIVE", 1, 12)),
        "getEscrows" to listOf(Escrow(1, 12, 150000.0, "HELD", null, date)),
    )
    private val services = fixtures<ServicesRepository>(
        "getGiftCards" to listOf(GiftCard(1, "TESTONLY", 150000.0, 100000.0, 1, date)),
        "getAppointments" to listOf(Appointment(1, 1, shop.name, date, "مراجعه حضوری", "CONFIRMED")),
        "getReturns" to listOf(ReturnRequest(1, 12, "مغایرت کالا", "PENDING", date)),
    )
    private val order = Order(12, shop.id, shop.name, 2, "سارا", "PREPARING", 2450000.0, "تحویل حضوری", date,
        listOf(OrderItem(1, 1, products.first().name, 2450000.0, 1, 2450000.0)))
    private val orders = listOf(order, order.copy(id = 13, status = "COMPLETED"), order.copy(id = 14, status = "READY"))
    private val category = Rasteh(1, "کیف و کفش", null, null, 1)
    private val city = City(1, "تهران", "تهران")
    private val location = MarketplaceLocation(1, 1, city.name, "بازار بزرگ", "MALL", "خیابان پانزده خرداد", 3, null, null, null)
    private val market = fixtures<MarketplaceRepository>("getMyOrders" to orders, "searchProducts" to products, "getMyShops" to listOf(shop),
        "getRastehs" to listOf(category), "getCities" to listOf(city),
        "getLocation" to location, "getShopsByLocation" to listOf(shop))
    private val options = ListingOptionsViewModel(market)
    private val adminVm = AdminManageViewModel(market)
    private val adminData = AdminManageState(rastehs = AppResult.Success(listOf(category)), cities = listOf(city))
    private val pricing = PriceHistoryViewModel(fixtures(), fixtures())
    private val filtered = SearchViewModel(market).apply {
        onQuery("کیف")
        applyFilters(ProductFilters(sort = ProductSort.Cheapest))
    }
    private val search = SearchViewModel(market)
    private val wayfind = WayfindViewModel(market).apply { load(1) }
    private val interactions = fixtures<InteractionRepository>("getConversations" to listOf(
        Conversation(1, shop.id, shop.name, null, 2, "مینا", date, "کالا موجود است؟")))
    private val vendor = VendorPanelState(shopId = shop.id, products = AppResult.Success(products),
        orders = AppResult.Success(orders), offers = AppResult.Success(listOf(
            Offer(1, shop.id, shop.name, 1, products.first().name, 2, "سارا", 2300000.0, "خرید حضوری", "PENDING", date))))
    private val inbox = ChatListViewModel(interactions)
    private val purchases = MyOrdersViewModel(market)
    private val events = EventsViewModel(advanced)
    private val parking = ParkingViewModel(advanced)
    private val escrow = EscrowViewModel(advanced)
    private val community = CommunityViewModel(advanced)
    private val live = LiveViewModel(advanced)
    private val subscription = VipSubViewModel(advanced)
    private val notifications = NotificationsViewModel(advanced)
    private val history = ActivityViewModel(advanced)
    private val referral = ReferralViewModel(advanced)
    private val warranties = WarrantyViewModel(advanced)
    private val gifts = GiftCardsViewModel(services)
    private val appointments = AppointmentsViewModel(services)
    private val returns = ReturnsViewModel(services)

    @Composable
    private fun Draft(step: Int) {
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val session = androidx.compose.runtime.remember { ExchangeSession(fixtures(), scope) }
        ListingForm(PersonalListingDraft(step, category, products.first().name, "همراه کیف نگهداری", false,
            "2300000", city, "انقلاب", picture = samplePhoto,
            otherPictures = if (step == 1) listOfNotNull(samplePhoto, samplePhoto) else emptyList()), {}, {}, options, session)
    }

    private val cart = com.kazemieh.domain.cart.Cart(listOf(com.kazemieh.domain.cart.CartItem(
        1, 1, 1, 1, products.first().name, "sample", null, mapOf("رنگ" to "مشکی"), 2400000.0, null,
        4, isActive = true, lineTotal = 2400000.0)), subtotal = 2400000.0, totalQty = 1)
    private val address = Address(1, "مینا احمدی", "۰۹۱۲۰۰۰۰۰۰۰", "ایران", "تهران", "تهران",
        "خیابان جمهوری، پلاک ۲۶", null, "۱۱۳۶۸۳۵۴۱۱", true)
    private val checkoutQuote = CheckoutQuote(listOf(CheckoutLine(1, 1, 2400000, 4)), 1, "STANDARD",
        "GATEWAY", 2400000, 60000, 2460000, 0, 2460000, true)
    private val transactions = com.kazemieh.domain.admin.AdminPage(
        listOf(WalletTransaction(1, 300000.0, "DEPOSIT", "افزایش موجودی", null, date)), 0, 20, 1, 1)

    private val sellerSignup = BecomeVendorViewModel(fixtures(), market)
    private val samplePhoto = java.io.File("../../generated-2.png").takeIf { it.isFile }?.let {
        java.util.Base64.getEncoder().encodeToString(it.readBytes())
    }
    private val productForm = AddProductViewModel(market).apply { photo(samplePhoto) }
    private val request = RfqRequest("1", products.first().name, quantity = 20, expiresAt = "2099-12-31T12:00:00Z")
    private val offers = RfqWithQuotes(request, listOf(
        RfqQuote("1", "1", "1", 18000000, availabilityNote = "آماده تحویل", validUntil = request.expiresAt),
        RfqQuote("2", "1", "2", 20500000, validUntil = request.expiresAt)))
    private fun historyFor(section: AccountSection) = AccountHistoryViewModel(
        fixtures("listFollows" to listOf(com.kazemieh.domain.trust.ShopFollow("1", "۱۲۳", shopName = shop.name)),
            "getActivity" to listOf(com.kazemieh.domain.trust.ActivityItem("1", "REVIEW", "تأیید شده", "نظر (۴/۵)",
                shopName = shop.name, reviewText = "برای تحویل حضوری هماهنگ کردند.", merchantReply = "از ثبت نظرتان متشکریم."))),
        fixtures("listVendorShops" to listOf(com.kazemieh.domain.workspace.VendorShopSummary("1", shop.name, 1, "1"))),
        fixtures("clusterInbox" to listOf(request))).apply { load(section) }
    private val reviewsVm = historyFor(AccountSection.Reviews)
    private val followingVm = historyFor(AccountSection.Following)
    private val rfqVm = historyFor(AccountSection.Quotes)
    private val dashboard = ProfileDashboardState(true, true, vendorShop = shop, myProducts = products,
        vendorOrderCount = 12, pendingShops = listOf(shop), activeShopCount = 12, openReportCount = 2)

    val keys = listOf(
        "account", "sellerProfile", "adminDashboard", "editProfile", "signOut", "productForm", "sellerSignup", "payoutReview", "offer", "reportChat", "neighborhoods", "saveSearch", "myReviews", "following", "rfq", "quoteForm",

        "login", "otp", "signup", "settings", "cart", "checkout", "receipt", "tracking", "wallet", "loyalty", "stories",

        "search", "productResults", "marketPicker", "filters", "directions", "concierge", "markets", "marketEdit", "reportDetail", "adCategory", "adMedia", "adPricing", "adPreview",

        "floorPlan", "nearby", "savedSearches", "sellerTrust", "productQA", "wholesale", "wholesaleReview", "quotes", "chatSafety", "meetup", "verificationQueue", "verificationDetail", "thread", "groupBuy", "flashSale",
        "seller", "chats", "orders", "inventory", "sellerOrders", "fulfillment", "sellerInbox", "analytics",
        "events", "parking", "escrow", "community", "live", "subscription", "notifications", "activity",
        "referral", "warranty", "giftCard", "appointment", "returns")
    @Composable
    fun Render(key: String, mode: com.kazemieh.common.AppThemeMode) {
        when (key) {
            "seller" -> DashboardTab(vendor.copy(analytics = VendorAnalytics(1, 25, 16, 14500000.0, 3, 5, 4.5,
                (17..23).map { com.kazemieh.domain.advanced.ShopDay("2026-10-$it", it % 5 * 420000L, it % 7 * 15L) }),
                orders = AppResult.Success(orders + (17..22).map { day ->
                    order.copy(id = day.toLong(), status = "COMPLETED", createdAt = "2026-10-${day}T09:00:00Z",
                        totalAmount = (day % 5 + 1) * 420000.0)
                })), {}, {}, {})
            "chats" -> ChatListScreen({}, { _, _ -> }, viewModel = inbox)
            "orders" -> MyOrdersScreen({}, {}, viewModel = purchases)
            "inventory" -> ProductsTab(vendor, {}, {}, { _, _ -> })
            "sellerOrders" -> OrdersTab(vendor, {}, { _, _ -> })
            "fulfillment" -> Fulfillment(order, false, {}, { _, _ -> })
            "sellerInbox" -> ShopInboxTab(vendor.copy(inbox = AppResult.Success(
                com.kazemieh.domain.interaction.ShopInbox(listOf(
                    com.kazemieh.domain.interaction.Conversation(1, 1, shop.name, null, 2, "مینا احمدی", date, "برای سفارش این کالا راهنمایی می‌خواهم."),
                ), false))), {}, { _, _ -> })
            "analytics" -> VendorSales(vendor.orders, {}, kotlin.time.Instant.parse("2026-10-24T00:00:00Z"))
            "events" -> EventsScreen({}, events)
            "parking" -> ParkingScreen({}, parking)
            "escrow" -> EscrowScreen({}, escrow)
            "community" -> CommunityScreen({}, community)
            "live" -> LiveScreen({}, {}, live)
            "subscription" -> VipSubScreen({}, subscription)
            "notifications" -> NotificationsScreen({}, notifications)
            "activity" -> ActivityScreen({}, history)
            "referral" -> ReferralScreen({}, referral)
            "warranty" -> WarrantyScreen({}, warranties)
            "giftCard" -> GiftCardsScreen({}, gifts)
            "appointment" -> AppointmentsScreen({}, appointments)
            "returns" -> ReturnsScreen({}, returns)
            "floorPlan" -> IndoorPassageDirectoryScreen(OfflineBuildingPack(1, "بازار بزرگ", 3,
                units = listOf(IndoorUnitLocation(1, 2, "راهروی شرقی", "۱۲", "ورودی شمالی", true))), {})
            "nearby" -> LocalDiscoveryFeedScreen(emptyList(), products.mapIndexed { i, p ->
                LocalFeedItem("offer$i", "item$i", p.name, "1", shop.name, "RETAIL", 23500000,
                    availableQuantity = 3, distanceMeters = 250 + i * 45)
            }, {}, {}, controls = { Text(stringResource(Resources.String.MarketLocationActive)) })
            "savedSearches" -> SavedQueries(SearchState(saved = AppResult.Success(listOf(
                SavedSearch("1", "هدفون زیر ۴ میلیون", "هدفون زیر ۴ میلیون", 40000000,
                    filters = com.kazemieh.common.discovery.SavedMarketFilters(maximum = 4000000, sort = "cheapest",
                        condition = "NEW", neighborhoodIds = listOf("fixture-1", "fixture-2")), filterVersion = 1),
                SavedSearch("2", "کیف چرمی عسلی", "کیف چرمی عسلی"),
            ))), search, {})
            "sellerTrust" -> SellerTrustCardScreen(PublicTrustCard(1, "GOLD", 0.98, 8, 0.02, 18), {})
            "productQA" -> VerifiedReviewsAndQaScreen(ShopReviewsOverview(1, ReviewSummary(12, 9, 3, 75, 4.5)),
                listOf(PublicQaThread(PublicQaQuestion(1, 1, "امکان تحویل حضوری دارید؟"))))
            "wholesale" -> WholesaleB2bScreen(listOf(WholesalePriceTier(1, 1, 5, 21000000),
                WholesalePriceTier(2, 1, 20, 18000000)), emptyList())
            "wholesaleReview" -> OrderQuoteReview(offers, offers.quotes.first())
            "quotes" -> RfqComparisonScreen(offers, {})
            "chatSafety" -> ChatSafetyPanelScreen(ChatSafetyScanResult(), emptyList(), false, {}, {})
            "meetup" -> SafeMeetupSpotsScreen(listOf(SafeMeetupSpot(1, 1, "ورودی اصلی", "کنار نگهبانی",
                hasCctv = true, hasSecurityDesk = true, activeHoursFa = "۹ تا ۱۸")), {})
            "verificationQueue" -> ShopReviewCard(shop, false, false, false, {}, {}, {}, {})
            "verificationDetail" -> ShopReviewCard(
                shop.copy(status = "REJECTED", rejectionReason = "تصویر سند محل فعالیت خوانا نیست.",
                    reviewedByUserId = 21, reviewedAt = date, reviewRevision = 1),
                true, true, false, {}, {}, {}, {},
            )
            "thread" -> ThreadContent(
                ChatThreadState(
                    messages = AppResult.Success(listOf(
                        Message(1, 1, 2, "سلام، این مدل هنوز موجوده؟", date),
                        Message(2, 1, 1, "سلام، بله. از ساعت ده برای تحویل در فروشگاه هستیم.", date),
                    )),
                    conversationId = 1, shopId = shop.id, myUserId = 2,
                ),
                products.first().copy(acceptsOffers = true, shopPhone = "test"), shop.name, false,
                androidx.compose.runtime.remember { androidx.compose.material3.SnackbarHostState() },
                {}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {},
                attach = {},
            )
            "groupBuy" -> GroupBuyCard(GroupBuy(1, 1, products.first().name, 1, 2100000.0, 10, 7, date, false), false, {})
            "flashSale" -> FlashCard(FlashSale(1, 1, products.first().name, 1, 2400000.0, 10, 2160000.0, date, date, 12, 3))
            "productResults" -> SearchScreen({}, {}, filtered, pricing)
            "search" -> SearchScreen({}, {}, search, pricing)
            "marketPicker" -> com.kazemieh.bazaar.component.LocationPickerContent(category.label,
                AppResult.Success(listOf(location, location.copy(id = 2, name = "مرکز خرید آزادی"))), {}, {})
            "filters" -> ProductFilterContent(ProductFilters(500000, 2500000, ProductSort.Cheapest), {})
            "directions" -> Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(Resources.String.WfTitle), style = MaterialTheme.typography.titleLarge)
                Text(location.name)
                MarketRouteCard(com.kazemieh.common.discovery.MarketRoute("PUBLISHED", listOf(
                    com.kazemieh.common.discovery.MarketRouteStep("ورودی شرقی", "از ورودی شرقی بازار وارد شوید.", 45),
                    com.kazemieh.common.discovery.MarketRouteStep("طبقهٔ اول", "واحد ۱۲، راهروی جنوبی", 30),
                )))
            }
            "concierge" -> ConciergeScreen({}, {}, filtered, {})
            "markets" -> ManageTab(adminData, adminVm)
            "marketEdit" -> ManageTab(adminData, adminVm, category)
            "reportDetail" -> Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Resources.String.AdminTabReports), style = MaterialTheme.typography.titleLarge)
                ReportDetails(
                    Report(1, 0, "PRODUCT", 23, "قیمت نادرست", "RESOLVED", date, 1, listOf(
                        ReportDecision(1, "OPEN", "RESOLVED", 21, "قیمت کالا پس از بررسی اصلاح شد.", date),
                    )),
                )
            }
            "adCategory" -> Draft(0)
            "adMedia" -> Draft(1)
            "adPricing" -> Draft(2)
            "adPreview" -> Draft(3)
            "login" -> LoginContent({}, {}, {}, AuthState(isOtpMode = true), emptyFlow(), {})
            "otp" -> LoginContent({}, {}, {}, AuthState(mobile = "۰۹۱۲۰۰۰۰۰۰۰", isOtpMode = true,
                otpSent = true, resendTimer = 47), emptyFlow(), {})
            "signup" -> RegisterContent({}, {}, AuthState(), emptyFlow(), {})
            "settings" -> SettingsContent({}, SettingsState(themeMode = mode), {},
                SettingsAccount(true, "مینا احمدی", "۰۹۱۲۰۰۰۰۰۰۰"), {}, {}, {}, {}, {})
            "cart" -> CartContent({}, CartState(AppResult.Success(cart)), emptyFlow(), {})
            "checkout" -> CheckoutContent(cart.total, {}, { _, _ -> }, CheckoutState(firstName = "مینا",
                lastName = "احمدی", walletBalance = 300000.0, addresses = listOf(address), selectedAddressId = address.id,
                quote = AppResult.Success(checkoutQuote), isFormValid = true), emptyFlow(), {})
            "receipt" -> PaymentCompletedContent(true, null, {}, {}, emptyFlow(), {}, outcome = "PAID",
                amount = 2460000, reference = "182753", openOrder = {},
                details = CheckoutReceipt("PAID", 2460000, "182753", 1,
                    listOf(ReceiptLine(products.first().name, 1, 2400000)), 2460000, 60000))
            "tracking" -> OrderTrackingContent(1, {}, OrderTrackingState(AppResult.Success(
                com.kazemieh.domain.order.OrderTracking(1, "SHIPPED", "TEST123", date, date))), {})
            "wallet" -> WalletContent({}, WalletState(AppResult.Success(WalletBalance(300000.0, 1)),
                AppResult.Success(transactions)), emptyFlow(), {})
            "loyalty" -> CustomerClubContent({}, CustomerClubState(isLoading = false, points = 340))
            "stories" -> com.kazemieh.catalog.StoryDetailContent(listOf(Story(1, "", StoryMediaType.IMAGE,
                1, title = shop.name, createdAt = date)), 0, {}, {}, {}, {}, {})
            "account" -> Column(Modifier.verticalScroll(rememberScrollState())) {
                UserHeader("مینا احمدی", "۰۹۱۲۰۰۰۰۰۰۰", {})
                CustomerContent({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, true, {}, {}, {}, {}, {}, {})
            }
            "sellerProfile" -> Column(Modifier.verticalScroll(rememberScrollState())) {
                VendorContent(dashboard, shop.name, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
            }
            "adminDashboard" -> Column(Modifier.verticalScroll(rememberScrollState())) {
                AdminContent(dashboard, {}, {}, {}, {}, { _, _ -> }, {}, {}, {})
            }
            "editProfile" -> com.kazemieh.designsystem.component.ProfileEditContent("مینا", "احمدی", "test@example.org",
                "۰۹۱۲۰۰۰۰۰۰۰", false, null, {}, { _, _, _ -> })
            "signOut" -> com.kazemieh.designsystem.SignOutContent({}, {})
            "productForm" -> AddProductScreen({}, productForm)
            "sellerSignup" -> BecomeVendorScreen({}, sellerSignup)
            "payoutReview" -> com.kazemieh.admin.wallet.WithdrawalQueue(listOf(AdminWithdrawal(1, 1, "مینا احمدی", null,
                250000.0, "IR••••۱۲۳۴", "PENDING", null, date, listOf(83, 94),
                com.kazemieh.domain.wallet.AdminPayoutChecks("VERIFIED", "ملت", date, 0.0, true, emptyList(), null)))) {}
            "offer" -> OfferFields("۲۱۰۰۰۰۰", {}, "امکان تحویل امروز هست؟", {})
            "reportChat" -> MessageSafetyContent(Message(1, 1, 1, "درخواست بیعانه", date), {}, {}, true)
            "neighborhoods" -> Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Resources.String.MarketNeighborhoods), style = MaterialTheme.typography.titleLarge)
                NeighborhoodChoices(listOf("تهران · بازار", "تهران · پامنار", "تهران · عودلاجان", "تهران · بهارستان"),
                    listOf("تهران · بازار", "تهران · پامنار"), {})
            }
            "saveSearch" -> SavedQueries(SearchState(query = "کفش چرمی", normalizedQuery = "کفش چرمی",
                filters = ProductFilters(500000, 1500000, ProductSort.Cheapest), saved = AppResult.Success(emptyList())), search, {})
            "myReviews" -> AccountHistoryContent(AccountSection.Reviews, reviewsVm, true)
            "following" -> AccountHistoryContent(AccountSection.Following, followingVm, true)
            "rfq" -> QuoteRequestForm(QuoteRequestDraft(products.first().name, "۲۰", "رنگ مشکی"), {}, {})
            "quoteForm" -> QuoteEditor(request, rfqVm, {})
            else -> error(key)
        }
    }
}
