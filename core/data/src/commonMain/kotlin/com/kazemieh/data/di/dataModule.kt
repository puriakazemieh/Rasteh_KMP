package com.kazemieh.data.di

import com.kazemieh.network.common.*
import com.kazemieh.common.*
import com.kazemieh.domain.admin.AdminRepository
import com.kazemieh.domain.auth.AuthRepository
import com.kazemieh.domain.cart.CartRepository
import com.kazemieh.domain.catalog.CatalogRepository
import com.kazemieh.domain.catalog.InteractionRepository as CatalogInteractionRepository
import com.kazemieh.domain.favorite.FavoriteRepository
import com.kazemieh.domain.order.OrderRepository
import com.kazemieh.domain.payment.PaymentRepository
import com.kazemieh.domain.address.AddressRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.RecentlyViewedMarketRepository
import com.kazemieh.data.marketplace.RecentlyViewedMarketRepositoryImpl
import com.kazemieh.data.marketplace.repository.MarketplaceRepositoryImpl
import com.kazemieh.data.marketplace.source.MarketplaceDataSource
import com.kazemieh.data.marketplace.source.MarketplaceDataSourceImpl
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.data.interaction.repository.InteractionRepositoryImpl
import com.kazemieh.data.interaction.source.InteractionDataSource
import com.kazemieh.data.interaction.source.InteractionDataSourceImpl
import com.kazemieh.domain.features.FeaturesRepository
import com.kazemieh.data.features.repository.FeaturesRepositoryImpl
import com.kazemieh.data.features.source.FeaturesDataSource
import com.kazemieh.domain.profile.ProfileRepository
import com.kazemieh.domain.settings.SettingsRepository
import com.kazemieh.network.common.TokenProvider
import com.kazemieh.data.admin.repository.AdminRepositoryImpl
import com.kazemieh.data.admin.source.AdminDataSource
import com.kazemieh.data.admin.source.AdminDataSourceImpl
import com.kazemieh.data.auth.source.AuthDataSource
import com.kazemieh.data.auth.source.AuthDataSourceImpl
import com.kazemieh.data.auth.repository.AuthRepositoryImpl
import com.kazemieh.data.cart.repository.CartRepositoryImpl
import com.kazemieh.data.cart.source.CartDataSource
import com.kazemieh.data.cart.source.CartDataSourceImpl
import com.kazemieh.data.catalog.repository.CatalogRepositoryImpl
import com.kazemieh.data.catalog.repository.InteractionRepositoryImpl as CatalogInteractionRepositoryImpl
import com.kazemieh.data.catalog.source.CatalogDataSource
import com.kazemieh.data.catalog.source.CatalogDataSourceImpl
import com.kazemieh.data.canonical.repository.CanonicalMarketplaceRepositoryImpl
import com.kazemieh.domain.canonical.CanonicalMarketplaceRepository
import com.kazemieh.data.search.CanonicalSearchRepositoryImpl
import com.kazemieh.domain.search.CanonicalSearchRepository
import com.kazemieh.data.trust.TrustRepositoryImpl
import com.kazemieh.domain.trust.TrustRepository
import com.kazemieh.data.workspace.WorkspaceRepositoryImpl
import com.kazemieh.data.workspace.AgentOfflineDraftQueue
import com.kazemieh.domain.workspace.WorkspaceRepository
import com.kazemieh.data.commerce.CommerceRepositoryImpl
import com.kazemieh.domain.commerce.CommerceRepository
import com.kazemieh.data.pricing.PriceIntelligenceRepositoryImpl
import com.kazemieh.domain.pricing.PriceIntelligenceRepository
import com.kazemieh.data.rfq.RfqRepositoryImpl
import com.kazemieh.domain.rfq.RfqRepository
import com.kazemieh.data.localservice.LocalServicesRepositoryImpl
import com.kazemieh.domain.localservice.LocalServicesRepository
import com.kazemieh.data.discovery.DiscoveryFeedRepositoryImpl
import com.kazemieh.domain.discovery.DiscoveryFeedRepository
import com.kazemieh.data.safety.ChatSafetyRepositoryImpl
import com.kazemieh.domain.safety.ChatSafetyRepository
import com.kazemieh.data.storefront.StorefrontFeedRepositoryImpl
import com.kazemieh.domain.storefront.StorefrontFeedRepository
import com.kazemieh.data.scorecard.SellerScorecardRepositoryImpl
import com.kazemieh.domain.scorecard.SellerScorecardRepository
import com.kazemieh.data.logistics.LocalLogisticsRepositoryImpl
import com.kazemieh.domain.logistics.LocalLogisticsRepository
import com.kazemieh.data.ecosystem.EcosystemPromotionRepositoryImpl
import com.kazemieh.domain.ecosystem.EcosystemPromotionRepository
import com.kazemieh.data.basket.BasketOptimizerRepositoryImpl
import com.kazemieh.domain.basket.BasketOptimizerRepository
import com.kazemieh.data.reviews.VerifiedReviewRepositoryImpl
import com.kazemieh.domain.reviews.VerifiedReviewRepository
import com.kazemieh.data.meetup.SafeMeetupRepositoryImpl
import com.kazemieh.domain.meetup.SafeMeetupRepository
import com.kazemieh.data.waitlist.WaitlistRepositoryImpl
import com.kazemieh.domain.waitlist.WaitlistRepository
import com.kazemieh.data.substitution.SubstitutionRepositoryImpl
import com.kazemieh.domain.substitution.SubstitutionRepository
import com.kazemieh.data.neighborhood.NeighborhoodRepositoryImpl
import com.kazemieh.domain.neighborhood.NeighborhoodRepository
import com.kazemieh.data.surplus.SurplusBagRepositoryImpl
import com.kazemieh.domain.surplus.SurplusBagRepository
import com.kazemieh.data.wholesale.WholesaleRepositoryImpl
import com.kazemieh.domain.wholesale.WholesaleRepository
import com.kazemieh.data.loyalty.LoyaltyRepositoryImpl
import com.kazemieh.domain.loyalty.LoyaltyRepository
import com.kazemieh.data.chattools.ChatToolsRepositoryImpl
import com.kazemieh.domain.chattools.ChatToolsRepository
import com.kazemieh.data.insights.DemandRadarRepositoryImpl
import com.kazemieh.domain.insights.DemandRadarRepository
import com.kazemieh.data.indoor.IndoorDirectoryRepositoryImpl
import com.kazemieh.domain.indoor.IndoorDirectoryRepository
import com.kazemieh.data.favorite.repository.FavoriteRepositoryImpl
import com.kazemieh.data.favorite.source.FavoriteDataSource
import com.kazemieh.data.favorite.source.FavoriteDataSourceImpl
import com.kazemieh.data.local.ProfileLocalDataSource
import com.kazemieh.data.local.TokenManager
import com.kazemieh.data.order.repository.OrderRepositoryImpl
import com.kazemieh.data.order.source.OrderDataSource
import com.kazemieh.data.order.source.OrderDataSourceImpl
import com.kazemieh.data.payment.source.PaymentDataSource
import com.kazemieh.data.payment.source.PaymentDataSourceImpl
import com.kazemieh.data.payment.repository.PaymentRepositoryImpl
import com.kazemieh.data.profile.repository.AddressRepositoryImpl
import com.kazemieh.data.profile.repository.ProfileRepositoryImpl
import com.kazemieh.data.profile.source.AddressDataSource
import com.kazemieh.data.profile.source.AddressDataSourceImpl
import com.kazemieh.data.profile.source.ProfileDataSource
import com.kazemieh.data.profile.source.ProfileDataSourceImpl
import com.kazemieh.data.settings.SettingsRepositoryImpl
import com.kazemieh.data.wallet.repository.WalletRepositoryImpl
import com.kazemieh.domain.wallet.WalletRepository
import com.kazemieh.domain.story.StoryRepository
import com.kazemieh.domain.blog.BlogRepository
import com.kazemieh.data.story.repository.StoryRepositoryImpl
import com.kazemieh.data.story.source.StoryDataSource
import com.kazemieh.data.story.source.StoryDataSourceImpl
import com.kazemieh.data.blog.repository.BlogRepositoryImpl
import com.kazemieh.data.blog.source.BlogDataSource
import com.kazemieh.data.blog.source.BlogDataSourceImpl
import com.kazemieh.domain.recentlyviewed.RecentlyViewedRepository
import com.kazemieh.data.recentlyviewed.RecentlyViewedRepositoryImpl
import com.kazemieh.data.recentlyviewed.source.RecentlyViewedDataSource
import com.kazemieh.data.recentlyviewed.source.RecentlyViewedDataSourceImpl
import org.koin.dsl.module


val dataModule = module {
    single<com.kazemieh.domain.marketplace.MarketPhotos> {
        val photos = get<com.kazemieh.network.marketplace.MarketPhotoClient>()
        com.kazemieh.domain.marketplace.MarketPhotos { url -> photos.photo(url) }
    }

    single<WalletRepository> { WalletRepositoryImpl(get(), get()) }

    single<StoryRepository> { StoryRepositoryImpl(get(), get()) }

    single<StoryDataSource> { StoryDataSourceImpl(get()) }

    single<BlogRepository> { BlogRepositoryImpl(get()) }
    single<BlogDataSource> { BlogDataSourceImpl(get()) }

    single<SettingsRepository> { SettingsRepositoryImpl(get()) }

    single<RecentlyViewedDataSource> { RecentlyViewedDataSourceImpl(get()) }
    single<RecentlyViewedRepository> { RecentlyViewedRepositoryImpl(get()) }

    single<com.kazemieh.domain.auth.AccountSessionsRepository> {
        com.kazemieh.data.auth.repository.AccountSessionsRepositoryImpl(get())
    }

    single<AuthRepository> {
        AuthRepositoryImpl(
            authDataSource = get(),
            tokenManager = get(),
            profileLocalDataSource = get()
        )
    }

    single<AuthDataSource> {
        AuthDataSourceImpl(get())
    }

    single<ProfileRepository> {
        ProfileRepositoryImpl(
            profileDataSource = get(),
            profileLocalDataSource = get()
        )
    }

    single<ProfileDataSource> {
        ProfileDataSourceImpl(get())
    }

    single<AddressRepository> {
        AddressRepositoryImpl(get())
    }

    single<AddressDataSource> {
        AddressDataSourceImpl(get())
    }

    single<AdminRepository> {
        AdminRepositoryImpl(get())
    }

    single<AdminDataSource> {
        AdminDataSourceImpl(get())
    }

    single<CatalogRepository> {
        CatalogRepositoryImpl(get(), get())
    }

    single<CatalogInteractionRepository> {
        CatalogInteractionRepositoryImpl(get())
    }

    single<CatalogDataSource> {
        CatalogDataSourceImpl(get())
    }

    single<CanonicalMarketplaceRepository> {
        CanonicalMarketplaceRepositoryImpl(get())
    }

    single<CanonicalSearchRepository> {
        CanonicalSearchRepositoryImpl(get())
    }

    single<TrustRepository> {
        TrustRepositoryImpl(get())
    }

    single<WorkspaceRepository> {
        WorkspaceRepositoryImpl(get())
    }

    single { AgentOfflineDraftQueue(settings = get()) }

    single<CommerceRepository> {
        CommerceRepositoryImpl(get())
    }

    single<PriceIntelligenceRepository> {
        PriceIntelligenceRepositoryImpl(get())
    }

    single<RfqRepository> {
        RfqRepositoryImpl(get())
    }

    single<LocalServicesRepository> {
        LocalServicesRepositoryImpl(get())
    }

    single<DiscoveryFeedRepository> {
        DiscoveryFeedRepositoryImpl(get())
    }

    single<ChatSafetyRepository> {
        ChatSafetyRepositoryImpl(get())
    }

    single<StorefrontFeedRepository> {
        StorefrontFeedRepositoryImpl(get())
    }

    single<SellerScorecardRepository> {
        SellerScorecardRepositoryImpl(get())
    }

    single<LocalLogisticsRepository> {
        LocalLogisticsRepositoryImpl(get())
    }

    single<EcosystemPromotionRepository> {
        EcosystemPromotionRepositoryImpl(get())
    }

    single<BasketOptimizerRepository> {
        BasketOptimizerRepositoryImpl(get())
    }

    single<VerifiedReviewRepository> {
        VerifiedReviewRepositoryImpl(get())
    }

    single<SafeMeetupRepository> {
        SafeMeetupRepositoryImpl(get())
    }

    single<WaitlistRepository> {
        WaitlistRepositoryImpl(get())
    }

    single<SubstitutionRepository> {
        SubstitutionRepositoryImpl(get())
    }

    single<NeighborhoodRepository> {
        NeighborhoodRepositoryImpl(get())
    }

    single<SurplusBagRepository> {
        SurplusBagRepositoryImpl(get())
    }

    single<WholesaleRepository> {
        WholesaleRepositoryImpl(get())
    }

    single<LoyaltyRepository> {
        LoyaltyRepositoryImpl(get())
    }

    single<ChatToolsRepository> {
        ChatToolsRepositoryImpl(get())
    }

    single<DemandRadarRepository> {
        DemandRadarRepositoryImpl(get())
    }

    single<IndoorDirectoryRepository> {
        IndoorDirectoryRepositoryImpl(get())
    }

    single<FavoriteRepository> {
        FavoriteRepositoryImpl(get())
    }

    single<FavoriteDataSource> {
        FavoriteDataSourceImpl(get())
    }

    single<CartRepository> {
        CartRepositoryImpl(get())
    }

    single<CartDataSource> {
        CartDataSourceImpl(get())
    }

    single<OrderRepository> {
        OrderRepositoryImpl(get())
    }

    single<OrderDataSource> {
        OrderDataSourceImpl(get())
    }

    single<PaymentRepository> {
        PaymentRepositoryImpl(get())
    }

    single<PaymentDataSource> {
        PaymentDataSourceImpl(get())
    }

    single<com.kazemieh.domain.order.CheckoutRepository> {
        com.kazemieh.data.order.repository.CheckoutRepositoryImpl(get())
    }
    single<com.kazemieh.domain.exchange.ExchangeRepository> {
        com.kazemieh.data.exchange.ExchangeRepositoryImpl(get())
    }
    single<com.kazemieh.domain.authorization.StoreManagementRepository> {
        com.kazemieh.data.marketplace.repository.StoreManagementRepositoryImpl(get(), get())
    }
    single<MarketplaceRepository> {
        MarketplaceRepositoryImpl(get())
    }

    single<MarketplaceDataSource> {
        MarketplaceDataSourceImpl(get())
    }

    single<RecentlyViewedMarketRepository> {
        RecentlyViewedMarketRepositoryImpl(get())
    }

    single<InteractionRepository> {
        InteractionRepositoryImpl(get())
    }

    single<InteractionDataSource> {
        InteractionDataSourceImpl(get())
    }

    single<FeaturesRepository> {
        FeaturesRepositoryImpl(get())
    }

    single { FeaturesDataSource(get()) }

    single<com.kazemieh.domain.services.ServicesRepository> {
        com.kazemieh.data.services.ServicesRepositoryImpl(get())
    }

    single<com.kazemieh.domain.advanced.AdvancedRepository> {
        com.kazemieh.data.advanced.AdvancedRepositoryImpl(get())
    }

    single<com.kazemieh.domain.authorization.SellerApplicationRepository> {
        com.kazemieh.data.marketplace.repository.SellerApplicationRepositoryImpl(get(), get())
    }
    single { ProfileLocalDataSource(get()) }
    single<com.kazemieh.domain.marketplace.ProductDraftStore> {
        com.kazemieh.data.marketplace.repository.ProductDraftStoreImpl(get(), get<ProfileLocalDataSource>()::currentUserId)
    }

    single { TokenManager(settings = get()) }
    single<TokenProvider> { get<TokenManager>() }

}
