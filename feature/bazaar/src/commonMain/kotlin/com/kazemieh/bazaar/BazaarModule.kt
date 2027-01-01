package com.kazemieh.bazaar

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val bazaarModule = module {
    viewModel { VisualSearchViewModel(get(), get()) }
    viewModel { ExchangeViewModel(get()) }
    viewModel { AccountBenefitsViewModel(get(), get(), get(), get(), get()) }
    viewModel { StorefrontQrViewModel(get()) }
    viewModel { CityCatalogViewModel(get()) }
    viewModel { AccountHistoryViewModel(get(), get(), get()) }
    viewModel { ListingOptionsViewModel(get()) }
    viewModel { PriceHistoryViewModel(get(), get()) }
    viewModel { RastehHomeViewModel(repository = get(), interaction = get(), recentlyViewed = get()) }
    viewModel { BecomeVendorViewModel(repository = get(), management = get(), tracking = get()) }
    viewModel { StoreAccessViewModel(get(), get(), get()) }
    viewModel { AdminShopsViewModel(repository = get()) }
    viewModel { RastehSearchViewModel(repository = get()) }
    viewModel { ShopDetailViewModel(repository = get(), interaction = get()) }
    viewModel { ChatThreadViewModel(market = get(), interaction = get(), profileRepository = get(), safety = get(), trust = get()) }
    viewModel { ChatListViewModel(interaction = get(), profile = get()) }
    viewModel { BookmarksViewModel(interaction = get()) }
    viewModel { SearchViewModel(repository = get(), canonicalSearchRepository = get(), discovery = get()) }
    viewModel { TrustActivityViewModel(trustRepository = get()) }
    viewModel { VendorWorkspaceViewModel(workspaceRepository = get()) }
    viewModel { MyOrdersViewModel(repository = get()) }
    viewModel { DealsViewModel(repository = get()) }
    viewModel { PriceAlertsViewModel(repository = get()) }
    viewModel { GiftCardsViewModel(repository = get(), saved = get()) }
    viewModel { CommunityViewModel(repository = get()) }
    viewModel { NotificationsViewModel(repository = get()) }
    viewModel { AppointmentsViewModel(repository = get()) }
    viewModel { ReturnsViewModel(repository = get()) }
    viewModel { VipSubViewModel(repository = get()) }
    viewModel { WayfindViewModel(repository = get(), discovery = get()) }
    viewModel { EventsViewModel(repository = get()) }
    viewModel { ReferralViewModel(repository = get()) }
    viewModel { WarrantyViewModel(repository = get()) }
    viewModel { ActivityViewModel(repository = get()) }
    viewModel { ParkingViewModel(repository = get()) }
    viewModel { LiveViewModel(repository = get()) }
    viewModel { EscrowViewModel(repository = get()) }
    viewModel { ProductDetailViewModel(cart = get(), repository = get(), interaction = get(), recentlyViewed = get()) }
    viewModel { CompareViewModel(repository = get(), features = get()) }
    viewModel { VendorPanelViewModel(repository = get(), interaction = get(), advanced = get()) }
    viewModel { AdminManageViewModel(repository = get()) }
    viewModel { AddProductViewModel(repository = get(), store = get()) }
    viewModel { ProfileDashboardViewModel(repository = get()) }
    viewModel { RfqComparisonViewModel(repository = get()) }
    viewModel { ShopDirectoryViewModel(repository = get()) }
    viewModel { BasketOptimizerViewModel(repository = get(), marketplace = get()) }
    viewModel { VerifiedReviewsViewModel(repository = get(), marketplace = get()) }
    viewModel { SafeMeetupSpotsViewModel(repository = get(), marketplace = get(), interaction = get()) }
    viewModel { SubstitutionProposalsViewModel(repository = get(), marketplace = get()) }
    viewModel { SurplusBagsViewModel(repository = get()) }
    viewModel { WholesaleB2bViewModel(repository = get(), marketplace = get()) }
    viewModel { CommerceChatToolsViewModel(repository = get(), interaction = get()) }
    viewModel { DemandRadarViewModel(repository = get(), marketplace = get()) }
    viewModel { IndoorDirectoryViewModel(repository = get(), marketplace = get()) }
    viewModel { SellerTrustCardViewModel(repository = get(), marketplace = get()) }
}
