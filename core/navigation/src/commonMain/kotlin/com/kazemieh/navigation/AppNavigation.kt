package com.kazemieh.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kazemieh.admin.products.AdminPanelScreen
import com.kazemieh.admin.options.ManageOptionsScreen
import com.kazemieh.admin.orders.AdminOrderScreen
import com.kazemieh.admin.products.ManageProductScreen
import com.kazemieh.admin.products.AdminDiscountsScreen
import com.kazemieh.admin.story.AdminStoryScreen
import com.kazemieh.admin.wallet.AdminWalletScreen
import com.kazemieh.admin.wallet.AdminWithdrawalsScreen
import com.kazemieh.admin.blog.AdminBlogListScreen
import com.kazemieh.admin.blog.ManageBlogScreen
import com.kazemieh.blog.BlogListScreen
import com.kazemieh.blog.BlogDetailScreen
import androidx.compose.runtime.collectAsState
import com.kazemieh.common.AuthState
import com.kazemieh.common.PaymentEventBus
import com.kazemieh.common.paymentReturnResolution
import com.kazemieh.common.Screen
import com.kazemieh.common.TokenExpiredEventBus
import com.kazemieh.bazaar.AdminManageScreen
import com.kazemieh.bazaar.AdminShopsScreen
import com.kazemieh.bazaar.BecomeVendorScreen
import com.kazemieh.bazaar.VendorPanelScreen
import com.kazemieh.bazaar.BookmarksScreen
import com.kazemieh.bazaar.ChatListScreen
import com.kazemieh.bazaar.ChatThreadScreen
import com.kazemieh.bazaar.CommunityScreen
import com.kazemieh.bazaar.DealsScreen
import com.kazemieh.bazaar.NotificationsScreen
import com.kazemieh.bazaar.GiftCardsScreen
import com.kazemieh.bazaar.FeaturesLauncherScreen
import com.kazemieh.bazaar.RastehCapabilitiesHubScreen
import com.kazemieh.bazaar.ExchangePage
import com.kazemieh.bazaar.ExchangeSheet
import com.kazemieh.bazaar.RfqComparisonRoute
import com.kazemieh.bazaar.ShopDirectoryRoute
import com.kazemieh.bazaar.BasketOptimizerRoute
import com.kazemieh.bazaar.VerifiedReviewsRoute
import com.kazemieh.bazaar.SafeMeetupSpotsRoute
import com.kazemieh.bazaar.SubstitutionProposalsRoute
import com.kazemieh.bazaar.SurplusBagsRoute
import com.kazemieh.bazaar.WholesaleB2bRoute
import com.kazemieh.bazaar.CommerceChatToolsRoute
import com.kazemieh.bazaar.DemandRadarRoute
import com.kazemieh.bazaar.IndoorDirectoryRoute
import com.kazemieh.bazaar.SellerTrustCardRoute
import com.kazemieh.bazaar.AppointmentsScreen
import com.kazemieh.bazaar.ReturnsScreen
import com.kazemieh.bazaar.VipSubScreen
import com.kazemieh.bazaar.WayfindScreen
import com.kazemieh.bazaar.EventsScreen
import com.kazemieh.bazaar.ReferralScreen
import com.kazemieh.bazaar.WarrantyScreen
import com.kazemieh.bazaar.ActivityScreen
import com.kazemieh.bazaar.ParkingScreen
import com.kazemieh.bazaar.ConciergeScreen
import com.kazemieh.bazaar.LiveScreen
import com.kazemieh.bazaar.EscrowScreen
import com.kazemieh.bazaar.VisualSearchScreen
import com.kazemieh.bazaar.CompareScreen
import com.kazemieh.bazaar.MyOrdersScreen
import com.kazemieh.bazaar.PriceAlertsScreen
import com.kazemieh.bazaar.ProductDetailScreen
import com.kazemieh.bazaar.RastehSearchScreen
import com.kazemieh.bazaar.ShopDetailScreen
import com.kazemieh.details.DetailsScreen
import com.kazemieh.main.MainGraphScreen
import com.kazemieh.support.ContactUsScreen
import com.kazemieh.catalog.CategorySearchScreen
import com.kazemieh.cart.checkout.CheckoutScreen
import com.kazemieh.cart.payment_completed.PaymentCompleted
import com.kazemieh.profile.WalletScreen
import com.kazemieh.settings.ConnectedDevicesScreen
import com.kazemieh.settings.SettingsScreen
import com.kazemieh.profile.ProfileScreen
import com.kazemieh.profile.FavoritesScreen
import com.kazemieh.profile.club.CustomerClubScreen
import com.kazemieh.orders.list.OrderListScreen
import com.kazemieh.orders.detail.OrderDetailScreen
import com.kazemieh.orders.tracking.OrderTrackingScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AppNavHost(
    startDestination: Any = getInitialDestination() ?: Screen.HomeGraph(),
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    BindBrowserHistory(navController)

    LaunchedEffect(true) {
        TokenExpiredEventBus.events.collect { authState ->
            if (authState is AuthState.Unauthenticated) {
                navController.navigate(Screen.AuthGraph)
            }
        }
    }

    LaunchedEffect(true) {
        PaymentEventBus.events.collect { result ->
            paymentReturnResolution(result.status)?.let { resolution ->
                PaymentEventBus.reset()
                // نتیجهٔ deep-link صرفاً بازگشت از درگاه است؛ تا وقتی endpoint وضعیت
                // تأییدشدهٔ سرور خوانده نشده، نباید موفقیت مالی به کاربر اعلام شود.
                navController.navigate(
                    Screen.PaymentCompleted(
                        success = resolution.success,
                        error = null,
                        receiptId = result.orderId?.takeIf { it.matches(Regex("(order|payment)-[0-9]+")) },
                    )
                ) {
                    launchSingleTop = true
                    popUpTo<Screen.Checkout> { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {


        authNavGraph(navController)

        composable<Screen.HomeGraph> {
            val args = it.toRoute<Screen.HomeGraph>()
            MainGraphScreen(
                showCart = args.showCart,
                navigateToAuth = {
                    navController.navigate(Screen.AuthGraph)
                },
                navigateToProfile = {
                    navController.navigate(Screen.Profile)
                },
                navigateToSettings = {
                    navController.navigate(Screen.Settings)
                },
                navigateToContactUs = {
                    navController.navigate(Screen.ContactUs)
                },
                navigateToAdminPanel = {
                    navController.navigate(Screen.AdminPanel)
                },
                navigateToBlog = {
                    navController.navigate(Screen.BlogList)
                },
                navigateToBlogDetail = { slug ->
                    navController.navigate(Screen.BlogDetail(slug))
                },
                navigateToDetails = { slug ->
                    navController.navigate(Screen.ProductDetail(slug = slug))
                },
                navigateToCategorySearch = { categoryId, categoryName ->
                    navController.navigate(Screen.CategorySearch(id = categoryId, name = categoryName))
                },
                navigateToCheckout = { totalAmount ->
                    navController.navigate(Screen.Checkout(totalAmount))
                },
                navigateToMyOrders = {
                    navController.navigate(Screen.MyOrders)
                },
                navigateToWallet = {
                    navController.navigate(Screen.Wallet)
                },
                navigateToFavorites = {
                    navController.navigate(Screen.Favorites)
                },
                navigateToCustomerClub = {
                    navController.navigate(Screen.CustomerClub)
                },
                navigateToRastehSearch = { rastehId, rastehLabel, locationId, locationName ->
                    navController.navigate(
                        Screen.RastehSearch(
                            rastehId = rastehId,
                            rastehLabel = rastehLabel,
                            locationId = locationId,
                            locationName = locationName,
                        )
                    )
                },
                navigateToBecomeVendor = {
                    navController.navigate(Screen.BecomeVendor)
                },
                navigateToAdminShops = {
                    navController.navigate(Screen.AdminShops)
                },
                navigateToChats = {
                    navController.navigate(Screen.ChatList)
                },
                navigateToChatThread = { conversationId, title ->
                    navController.navigate(Screen.ChatThread(conversationId = conversationId, title = title))
                },
                navigateToSafeMeetup = { convId ->
                    navController.navigate(Screen.SafeMeetupSpots(conversationId = convId))
                },
                navigateToChatTools = { shopId, convId ->
                    navController.navigate(Screen.CommerceChatTools(shopLocationId = shopId, conversationId = convId))
                },
                navigateToSubstitutions = { orderId ->
                    navController.navigate(Screen.SubstitutionProposals(orderId = orderId))
                },
                navigateToTrustCard = { shopId ->
                    navController.navigate(Screen.SellerTrustCard(shopLocationId = shopId))
                },
                navigateToBookmarks = {
                    navController.navigate(Screen.Bookmarks)
                },
                navigateToShopDetail = { shopId ->
                    navController.navigate(Screen.ShopDetail(shopId))
                },
                navigateToProduct = { productId ->
                    navController.navigate(Screen.MarketProductDetail(productId))
                },
                navigateToMarketOrders = {
                    navController.navigate(Screen.MarketOrders)
                },
                navigateToDeals = {
                    navController.navigate(Screen.Deals)
                },
                navigateToActivity = {
                    navController.navigate(Screen.Activity)
                },
                navigateToReferral = {
                    navController.navigate(Screen.Referral)
                },
                navigateToPriceAlerts = {
                    navController.navigate(Screen.PriceAlerts)
                },
                navigateToGiftCards = {
                    navController.navigate(Screen.GiftCards)
                },
                navigateToCommunity = {
                    navController.navigate(Screen.Community)
                },
                navigateToNotifications = {
                    navController.navigate(Screen.Notifications)
                },
                navigateToFeatures = {
                    navController.navigate(Screen.CapabilitiesHub)
                },
                navigateToVendorPanel = { tab ->
                    navController.navigate(Screen.VendorSection(tab))
                },
                navigateToAddProduct = {
                    navController.navigate(Screen.AddProduct)
                },
                navigateToAdminManage = {
                    navController.navigate(Screen.AdminManage)
                },
            )
        }

        composable<Screen.GiftCards> {
            GiftCardsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Community> {
            CommunityScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Notifications> {
            NotificationsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.CapabilitiesHub> {
            RastehCapabilitiesHubScreen(
                navigateBack = { navController.navigateBack() },
                onOpenLegacyShortcuts = { navController.navigate(Screen.FeaturesLauncher) },
                onOpenCapability = { key ->
                    val target: Screen? = when (key) {
                        "13A" -> Screen.PriceAlerts
                        "13B" -> Screen.RfqComparison()
                        "13C" -> Screen.Concierge
                        "13D" -> Screen.ShopDirectory()
                        "13E" -> Screen.Search
                        "13F" -> Screen.ChatList
                        "13G" -> Screen.VendorPanel
                        "13H" -> Screen.Activity
                        "13I" -> Screen.MarketOrders
                        "13J" -> Screen.Deals
                        "13K" -> Screen.BasketOptimizer()
                        "13L" -> Screen.VerifiedReviews()
                        "13M" -> Screen.SafeMeetupSpots()
                        "13N" -> Screen.Appointments
                        "13O" -> Screen.SubstitutionProposals()
                        "13P" -> Screen.Community
                        "13Q" -> Screen.SurplusBags
                        "13R" -> Screen.WholesaleB2b()
                        "13S" -> Screen.Referral
                        "13T" -> Screen.CommerceChatTools()
                        "13U" -> Screen.DemandRadar()
                        "13V" -> Screen.IndoorDirectory()
                        else -> null
                    }
                    if (target != null) {
                        navController.navigate(target)
                        true
                    } else {
                        false
                    }
                },
            )
        }

        composable<Screen.RfqComparison> {
            val args = it.toRoute<Screen.RfqComparison>()
            RfqComparisonRoute(rfqId = args.rfqId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.ShopDirectory> {
            val args = it.toRoute<Screen.ShopDirectory>()
            ShopDirectoryRoute(
                shopId = args.shopId,
                navigateToShop = { id -> navController.navigate(Screen.ShopDetail(id)) },
                navigateBack = { navController.navigateBack() },
            )
        }

        composable<Screen.BasketOptimizer> {
            val args = it.toRoute<Screen.BasketOptimizer>()
            BasketOptimizerRoute(categoryId = args.categoryId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.VerifiedReviews> {
            val args = it.toRoute<Screen.VerifiedReviews>()
            VerifiedReviewsRoute(shopLocationId = args.shopLocationId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.SafeMeetupSpots> {
            val args = it.toRoute<Screen.SafeMeetupSpots>()
            SafeMeetupSpotsRoute(
                clusterId = args.clusterId,
                conversationId = args.conversationId,
                sellerUserId = args.sellerUserId,
                navigateBack = { navController.navigateBack() },
            )
        }

        composable<Screen.SubstitutionProposals> {
            val args = it.toRoute<Screen.SubstitutionProposals>()
            SubstitutionProposalsRoute(orderId = args.orderId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.SurplusBags> {
            SurplusBagsRoute(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.WholesaleB2b> {
            val args = it.toRoute<Screen.WholesaleB2b>()
            WholesaleB2bRoute(offerId = args.offerId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.CommerceChatTools> {
            val args = it.toRoute<Screen.CommerceChatTools>()
            CommerceChatToolsRoute(
                shopLocationId = args.shopLocationId,
                conversationId = args.conversationId,
                navigateBack = { navController.navigateBack() },
            )
        }

        composable<Screen.DemandRadar> {
            val args = it.toRoute<Screen.DemandRadar>()
            DemandRadarRoute(clusterId = args.clusterId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.IndoorDirectory> {
            val args = it.toRoute<Screen.IndoorDirectory>()
            IndoorDirectoryRoute(clusterId = args.clusterId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.SellerTrustCard> {
            val args = it.toRoute<Screen.SellerTrustCard>()
            SellerTrustCardRoute(shopLocationId = args.shopLocationId, navigateBack = { navController.navigateBack() })
        }

        composable<Screen.FeaturesLauncher> {
            FeaturesLauncherScreen(
                navigateBack = { navController.navigateBack() },
                onOpen = { key ->
                    when (key) {
                        "deals", "loyalty" -> navController.navigate(Screen.Deals)
                        "pricealert" -> navController.navigate(Screen.PriceAlerts)
                        "giftcard" -> navController.navigate(Screen.GiftCards)
                        "appointment" -> navController.navigate(Screen.Appointments)
                        "returns" -> navController.navigate(Screen.Returns)
                        "vipsub" -> navController.navigate(Screen.VipSub)
                        "community" -> navController.navigate(Screen.Community)
                        "events" -> navController.navigate(Screen.Events)
                        "referral" -> navController.navigate(Screen.Referral)
                        "warranty" -> navController.navigate(Screen.Warranty)
                        "activity" -> navController.navigate(Screen.Activity)
                        "parking" -> navController.navigate(Screen.Parking)
                        "concierge" -> navController.navigate(Screen.Concierge)
                        "tracking" -> navController.navigate(Screen.MarketOrders)
                        "live" -> navController.navigate(Screen.Live)
                        "escrow" -> navController.navigate(Screen.Escrow)
                        "visualsearch" -> navController.navigate(Screen.VisualSearch)
                    }
                },
            )
        }

        composable<Screen.Appointments> {
            AppointmentsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Returns> {
            ReturnsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.VipSub> {
            VipSubScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Wayfind> {
            val args = it.toRoute<Screen.Wayfind>()
            WayfindScreen(
                locationId = args.locationId,
                locationName = args.locationName,
                navigateBack = { navController.navigateBack() },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
            )
        }

        composable<Screen.Events> {
            EventsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Referral> {
            ReferralScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Warranty> {
            WarrantyScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Activity> {
            ActivityScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Parking> {
            ParkingScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.Concierge> {
            ConciergeScreen(
                navigateToProduct = { navController.navigate(Screen.MarketProductDetail(it)) },
                navigateBack = { navController.navigateBack() },
                navigateToSearch = { navController.navigate(Screen.Search) },
            )
        }

        composable<Screen.Live> {
            LiveScreen(
                navigateBack = { navController.navigateBack() },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
            )
        }

        composable<Screen.Escrow> {
            EscrowScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.VisualSearch> {
            VisualSearchScreen(
                navigateToProduct = { navController.navigate(Screen.MarketProductDetail(it)) },
                navigateBack = { navController.navigateBack() },
                navigateToSearch = { navController.navigate(Screen.Search) },
            )
        }

        composable<Screen.MarketOrders> {
            MyOrdersScreen(
                navigateBack = { navController.navigateBack() },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
                navigateToSubstitutions = { orderId -> navController.navigate(Screen.SubstitutionProposals(orderId = orderId)) },
                navigateToTrustCard = { shopId -> navController.navigate(Screen.SellerTrustCard(shopLocationId = shopId)) },
            )
        }

        composable<Screen.Deals> {
            DealsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.PriceAlerts> {
            PriceAlertsScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.BecomeVendor> {
            BecomeVendorScreen(
                navigateBack = { navController.navigateBack() },
                openVendor = { navController.navigate(Screen.VendorPanel) },
            )
        }

        composable<Screen.AdminShops> {
            AdminShopsScreen(
                navigateBack = { navController.navigateBack() },
            )
        }

        composable<Screen.RastehSearch> {
            val args = it.toRoute<Screen.RastehSearch>()
            RastehSearchScreen(
                rastehId = args.rastehId,
                rastehLabel = args.rastehLabel,
                locationId = args.locationId,
                locationName = args.locationName,
                navigateBack = { navController.navigateBack() },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
                navigateToProduct = { productId -> navController.navigate(Screen.MarketProductDetail(productId)) },
                navigateToWayfind = { locId, locName -> navController.navigate(Screen.Wayfind(locId, locName)) },
            )
        }

        composable<Screen.ShopDetail> {
            val args = it.toRoute<Screen.ShopDetail>()
            ShopDetailScreen(
                initialTab = if (args.reviews) 3 else 0,
                shopId = args.shopId,
                navigateBack = { navController.navigateBack() },
                navigateToProduct = { productId -> navController.navigate(Screen.MarketProductDetail(productId)) },
                navigateToDirectory = { id -> navController.navigate(Screen.ShopDirectory(shopId = id)) },
                navigateToTrustCard = { id -> navController.navigate(Screen.SellerTrustCard(shopLocationId = id)) },
                navigateToVerifiedReviews = { id -> navController.navigate(Screen.VerifiedReviews(shopLocationId = id)) },
                navigateToChat = { conversationId, title ->
                    navController.navigate(Screen.ChatThread(conversationId = conversationId, title = title))
                },
            )
        }

        composable<Screen.MarketProductDetail> {
            val args = it.toRoute<Screen.MarketProductDetail>()
            ProductDetailScreen(
                productId = args.productId,
                navigateBack = { navController.navigateBack() },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
                navigateToReviews = { navController.navigate(Screen.ShopDetail(it, reviews = true)) },
                navigateToCompare = { productId -> navController.navigate(Screen.Compare(productId)) },
                navigateToChat = { conversationId, title ->
                    navController.navigate(Screen.ChatThread(conversationId = conversationId, title = title, productId = args.productId))
                },
                navigateToWholesale = { offerId -> navController.navigate(Screen.WholesaleB2b(offerId = offerId)) },
                navigateToTrustCard = { shopId -> navController.navigate(Screen.SellerTrustCard(shopLocationId = shopId)) },
            )
        }

        composable<Screen.Compare> {
            val args = it.toRoute<Screen.Compare>()
            CompareScreen(
                productId = args.productId,
                navigateBack = { navController.navigateBack() },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
            )
        }

        composable<Screen.VendorSection> {
            VendorPanelScreen(
                navigateBack = { navController.navigateBack() },
                navigateToBecomeVendor = { navController.navigate(Screen.BecomeVendor) },
                navigateToAddProduct = { navController.navigate(Screen.VendorProductForm(it)) },
                openConversation = { id, title -> navController.navigate(Screen.ChatThread(conversationId = id, title = title)) },
                initialTab = it.toRoute<Screen.VendorSection>().tab,
            )
        }

        composable<Screen.VendorPanel> {
            VendorPanelScreen(
                navigateBack = { navController.navigateBack() },
                navigateToBecomeVendor = { navController.navigate(Screen.BecomeVendor) },
                navigateToAddProduct = { navController.navigate(Screen.VendorProductForm(it)) },
                openConversation = { id, title -> navController.navigate(Screen.ChatThread(conversationId = id, title = title)) },
            )
        }

        composable<Screen.VendorProductForm> {
            val shop = it.toRoute<Screen.VendorProductForm>().shopId
            com.kazemieh.bazaar.AddProductScreen(navigateBack = { navController.navigateBack() }, preferredShop = shop)
        }

        composable<Screen.AddProduct> {
            com.kazemieh.bazaar.AddProductScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.AdminManage> {
            AdminManageScreen(navigateBack = { navController.navigateBack() })
        }

        composable<Screen.ChatThread> {
            val args = it.toRoute<Screen.ChatThread>()
            ChatThreadScreen(
                conversationId = args.conversationId,
                shopId = args.shopId,
                title = args.title,
                productId = args.productId,
                openProduct = { navController.navigate(Screen.MarketProductDetail(it)) },
                navigateBack = { navController.navigateBack() },
                navigateToSafeMeetup = { convId ->
                    navController.navigate(Screen.SafeMeetupSpots(conversationId = convId))
                },
                navigateToChatTools = { shopId, convId ->
                    navController.navigate(Screen.CommerceChatTools(shopLocationId = shopId, conversationId = convId))
                },
            )
        }

        composable<Screen.ChatList> {
            ChatListScreen(
                navigateBack = { navController.navigateBack() },
                navigateToChat = { conversationId, title ->
                    navController.navigate(Screen.ChatThread(conversationId = conversationId, title = title))
                },
                navigateToSafeMeetup = { convId ->
                    navController.navigate(Screen.SafeMeetupSpots(conversationId = convId))
                },
                navigateToChatTools = { shopId, convId ->
                    navController.navigate(Screen.CommerceChatTools(shopLocationId = shopId, conversationId = convId))
                },
            )
        }

        composable<Screen.Bookmarks> {
            BookmarksScreen(
                navigateToPriceAlerts = { navController.navigate(Screen.PriceAlerts) },
                navigateBack = { navController.navigateBack() },
                navigateToProduct = { navController.navigate(Screen.MarketProductDetail(it)) },
                navigateToShop = { shopId -> navController.navigate(Screen.ShopDetail(shopId)) },
            )
        }

        composable<Screen.Profile> {
            ProfileScreen(
                navigateBack = {
                    navController.navigateBack()
                },
                navigateToDetail = { slug ->
                    navController.navigate(Screen.ProductDetail(slug = slug))
                },
                navigateToOrderDetail = { id ->
                    navController.navigate(Screen.OrderDetail(id))
                },
                onSignedOut = {
                    navController.navigate(Screen.HomeGraph()) {
                        popUpTo<Screen.HomeGraph> { inclusive = true }
                    }
                }
            )
        }

        composable<Screen.CustomerClub> {
            CustomerClubScreen(
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.Favorites> {
            FavoritesScreen(
                navigateBack = {
                    navController.navigateBack()
                },
                navigateToDetail = { slug ->
                    navController.navigate(Screen.ProductDetail(slug))
                }
            )
        }

        composable<Screen.Wallet> {
            WalletScreen(
                onBackClick = { navController.navigateBack() }
            )
        }

        composable<Screen.MyOrders> {
            OrderListScreen(
                navigateBack = { navController.navigateBack() },
                navigateToDetail = { id: Long ->
                    navController.navigate(Screen.OrderDetail(id))
                }
            )
        }

        composable<Screen.OrderDetail> {
            val args = it.toRoute<Screen.OrderDetail>()
            OrderDetailScreen(
                orderId = args.id,
                navigateBack = { navController.navigateBack() },
                navigateToTracking = { id: Long ->
                    navController.navigate(Screen.OrderTracking(id))
                },
                navigateToPaymentStatus = { id ->
                    navController.navigate(Screen.PaymentCompleted(false, receiptId = "order-$id"))
                },
            )
        }

        composable<Screen.OrderTracking> {
            val args = it.toRoute<Screen.OrderTracking>()
            OrderTrackingScreen(
                orderId = args.id,
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.Settings> {
            val auth = org.koin.compose.koinInject<com.kazemieh.domain.auth.ObserveAuthStateUseCase>()
            val loggedIn = auth().collectAsState().value is AuthState.Authenticated
            SettingsScreen(
                loggedIn = loggedIn,
                openAccount = { if (loggedIn) navController.navigate(Screen.Profile) else navController.navigate(Screen.AuthGraph) },
                notifications = { navController.navigate(Screen.Notifications) },
                support = { navController.navigate(Screen.ContactUs) },
                connectedDevices = { navController.navigate(Screen.ConnectedDevices) },
                signedOut = {
                    navController.navigate(Screen.HomeGraph()) { popUpTo<Screen.HomeGraph> { inclusive = true } }
                },
            ) {
                navController.navigateBack()
            }
        }

        composable<Screen.ConnectedDevices> {
            val auth = org.koin.compose.koinInject<com.kazemieh.domain.auth.ObserveAuthStateUseCase>()
            val loggedIn = auth().collectAsState().value is AuthState.Authenticated
            if (loggedIn) {
                ConnectedDevicesScreen(navigateBack = { navController.navigateBack() })
            } else {
                LaunchedEffect(Unit) { navController.navigate(Screen.AuthGraph) { popUpTo<Screen.ConnectedDevices> { inclusive = true } } }
            }
        }

        composable<Screen.ContactUs> {
            val auth = org.koin.compose.koinInject<com.kazemieh.domain.auth.ObserveAuthStateUseCase>()
            val loggedIn = auth().collectAsState().value is AuthState.Authenticated
            ContactUsScreen(
                onTracking = {
                    if (auth().value is AuthState.Authenticated) navController.navigate(Screen.MarketOrders)
                    else navController.navigate(Screen.AuthGraph)
                },
                onReturns = {
                    if (auth().value is AuthState.Authenticated) navController.navigate(Screen.Returns)
                    else navController.navigate(Screen.AuthGraph)
                },
                onGuide = { navController.navigate(Screen.Concierge) },
                onBackClick = { navController.navigateBack() },
                tickets = {
                    com.kazemieh.support.SupportTickets(loggedIn) { navController.navigate(Screen.AuthGraph) }
                },
            )
        }

        composable<Screen.AdminPanel> {
            AdminPanelScreen(
                navigateBack = { navController.navigateBack() },
                navigateToManageProduct = { id ->
                    navController.navigate(Screen.ManageProduct(id))
                },
                navigateToManageBlog = { id: Long?, slug: String? ->
                    navController.navigate(Screen.ManageBlog(id, slug))
                },
                navigateToManageCategory = { _: Long? ->
                    // مدیریت دسته‌بندی مجله (در صورت نیاز)
                }
            )
        }

        composable<Screen.ManageWallets> {
            AdminWalletScreen(
                onBackClick = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageWithdrawals> {
            AdminWithdrawalsScreen(
                onBackClick = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageOrders> {
            AdminOrderScreen(
                onBackClick = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageOptions> {
            ManageOptionsScreen(
                onBackClick = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageProduct> {
            val args = it.toRoute<Screen.ManageProduct>()
            ManageProductScreen(
                id = args.id,
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageDiscounts> {
            AdminDiscountsScreen(
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageStories> {
            AdminStoryScreen(
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.BlogList> {
            BlogListScreen(
                navigateToDetail = { slug: String ->
                    navController.navigate(Screen.BlogDetail(slug))
                },
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.BlogDetail> {
            val args = it.toRoute<Screen.BlogDetail>()
            BlogDetailScreen(
                slug = args.slug,
                navigateBack = { navController.navigateBack() },
                navigateToDetail = { newSlug: String ->
                    navController.navigate(Screen.BlogDetail(newSlug))
                }
            )
        }

        composable<Screen.AdminBlogList> {
            AdminBlogListScreen(
                navigateToManageBlog = { id: Long?, slug: String? ->
                    navController.navigate(Screen.ManageBlog(id, slug))
                },
                navigateToManageCategory = { id: Long? ->
                    // Logic for categories if needed
                },
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.ManageBlog> {
            val args = it.toRoute<Screen.ManageBlog>()
            ManageBlogScreen(
                id = args.id,
                slug = args.slug,
                navigateBack = { navController.navigateBack() }
            )
        }

        composable<Screen.ProductDetail> {
            val args = it.toRoute<Screen.ProductDetail>()
            DetailsScreen(
                slug = args.slug,
                navigateBack = { navController.navigateBack() },
                navigateToCart = {
                    navController.navigate(Screen.HomeGraph(showCart = true)) {
                        popUpTo<Screen.HomeGraph> { inclusive = true }
                    }
                },
                navigateToAuth = {
                    navController.navigate(Screen.AuthGraph)
                },
                navigateToDetails = { slug ->
                    navController.navigate(Screen.ProductDetail(slug = slug))
                }
            )
        }

        composable<Screen.CategorySearch> {
            val args = it.toRoute<Screen.CategorySearch>()
            CategorySearchScreen(
                categoryId = args.id,
                categoryName = args.name,
                navigateToDetails = { slug ->
                    navController.navigate(Screen.ProductDetail(slug = slug))
                },
                navigateBack = { navController.navigateBack() },
                navigateToAuth = {
                    navController.navigate(Screen.AuthGraph)
                }
            )
        }

        composable<Screen.Checkout> {
            val args = it.toRoute<Screen.Checkout>()
            CheckoutScreen(
                totalAmount = args.totalAmount,
                navigateBack = { navController.navigateBack() },
                navigateToPaymentCompleted = { _, error -> navController.navigate(Screen.PaymentCompleted(false, error)) },
                navigateToReceipt = { id ->
                    navController.navigate(Screen.PaymentCompleted(false, receiptId = id)) { launchSingleTop = true }
                },
            )
        }

        composable<Screen.PaymentCompleted> {
            val args = it.toRoute<Screen.PaymentCompleted>()
            var installments by rememberSaveable { mutableStateOf(false) }
            if (installments) ExchangeSheet(ExchangePage.Plans) { installments = false }
            PaymentCompleted(
                navigateToOrders = { navController.navigate(Screen.MyOrders) { launchSingleTop = true } },
                success = args.success,
                error = args.error,
                receiptId = args.receiptId,
                navigateToOrder = { id -> navController.navigate(Screen.OrderTracking(id)) },
                navigateToWholesale = { id -> navController.navigate(Screen.RfqComparison(id)) },
                showInstallments = { installments = true },
                navigateBack = {
                    navController.navigate(Screen.HomeGraph()) {
                        popUpTo<Screen.HomeGraph> { inclusive = true }
                    }
                }
            )
        }


    }
}


fun NavController.navigateBack() {
    if (previousBackStackEntry != null) {
        popBackStack()
    } else {
        navigate(Screen.HomeGraph()) {
            popUpTo<Screen.HomeGraph> { inclusive = true }
        }
    }
}


@Composable
inline fun <reified VM : ViewModel, reified T : Any> sharedViewModel(
    navController: NavController,
    backStackEntry: NavBackStackEntry,
    navGraph: T
): VM {
    val parentEntry = remember(backStackEntry) {
        navController.getBackStackEntry(navGraph)
    }
    return koinViewModel(viewModelStoreOwner = parentEntry)
}
