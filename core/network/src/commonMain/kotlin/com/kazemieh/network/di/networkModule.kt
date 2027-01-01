package com.kazemieh.network.di

import com.kazemieh.network.address.AddressApi
import com.kazemieh.network.address.AddressApiImpl
import com.kazemieh.network.admin.AdminApi
import com.kazemieh.network.admin.AdminApiImpl
import com.kazemieh.network.blog.BlogApi
import com.kazemieh.network.blog.BlogApiImpl
import com.kazemieh.network.auth.AuthApi
import com.kazemieh.network.auth.AuthApiImpl
import com.kazemieh.network.cart.CartApi
import com.kazemieh.network.cart.CartApiImpl
import com.kazemieh.network.catalog.CatalogApi
import com.kazemieh.network.catalog.CatalogApiImpl
import com.kazemieh.network.catalog.InteractionApi as CatalogInteractionApi
import com.kazemieh.network.catalog.InteractionApiImpl as CatalogInteractionApiImpl
import com.kazemieh.network.canonical.CanonicalMarketplaceApi
import com.kazemieh.network.canonical.CanonicalMarketplaceApiImpl
import com.kazemieh.network.search.CanonicalSearchApi
import com.kazemieh.network.search.CanonicalSearchApiImpl
import com.kazemieh.network.trust.TrustApi
import com.kazemieh.network.trust.TrustApiImpl
import com.kazemieh.network.workspace.WorkspaceApi
import com.kazemieh.network.workspace.WorkspaceApiImpl
import com.kazemieh.network.commerce.CommerceApi
import com.kazemieh.network.commerce.CommerceApiImpl
import com.kazemieh.network.pricing.PriceIntelligenceApi
import com.kazemieh.network.pricing.PriceIntelligenceApiImpl
import com.kazemieh.network.rfq.RfqApi
import com.kazemieh.network.rfq.RfqApiImpl
import com.kazemieh.network.localservice.LocalServicesApi
import com.kazemieh.network.localservice.LocalServicesApiImpl
import com.kazemieh.network.discovery.DiscoveryFeedApi
import com.kazemieh.network.discovery.DiscoveryFeedApiImpl
import com.kazemieh.network.safety.ChatSafetyApi
import com.kazemieh.network.safety.ChatSafetyApiImpl
import com.kazemieh.network.storefront.StorefrontFeedApi
import com.kazemieh.network.storefront.StorefrontFeedApiImpl
import com.kazemieh.network.scorecard.SellerScorecardApi
import com.kazemieh.network.scorecard.SellerScorecardApiImpl
import com.kazemieh.network.logistics.LocalLogisticsApi
import com.kazemieh.network.logistics.LocalLogisticsApiImpl
import com.kazemieh.network.ecosystem.EcosystemPromotionApi
import com.kazemieh.network.ecosystem.EcosystemPromotionApiImpl
import com.kazemieh.network.basket.BasketOptimizerApi
import com.kazemieh.network.basket.BasketOptimizerApiImpl
import com.kazemieh.network.reviews.VerifiedReviewApi
import com.kazemieh.network.reviews.VerifiedReviewApiImpl
import com.kazemieh.network.meetup.SafeMeetupApi
import com.kazemieh.network.meetup.SafeMeetupApiImpl
import com.kazemieh.network.waitlist.WaitlistApi
import com.kazemieh.network.waitlist.WaitlistApiImpl
import com.kazemieh.network.substitution.SubstitutionApi
import com.kazemieh.network.substitution.SubstitutionApiImpl
import com.kazemieh.network.neighborhood.NeighborhoodApi
import com.kazemieh.network.neighborhood.NeighborhoodApiImpl
import com.kazemieh.network.surplus.SurplusBagApi
import com.kazemieh.network.surplus.SurplusBagApiImpl
import com.kazemieh.network.wholesale.WholesaleApi
import com.kazemieh.network.wholesale.WholesaleApiImpl
import com.kazemieh.network.loyalty.LoyaltyApi
import com.kazemieh.network.loyalty.LoyaltyApiImpl
import com.kazemieh.network.chattools.ChatToolsApi
import com.kazemieh.network.chattools.ChatToolsApiImpl
import com.kazemieh.network.insights.DemandRadarApi
import com.kazemieh.network.insights.DemandRadarApiImpl
import com.kazemieh.network.indoor.IndoorDirectoryApi
import com.kazemieh.network.indoor.IndoorDirectoryApiImpl
import com.kazemieh.network.common.HttpClientFactory
import com.kazemieh.network.features.FeaturesApi
import com.kazemieh.network.features.FeaturesApiImpl
import com.kazemieh.network.interaction.InteractionApi
import com.kazemieh.network.interaction.InteractionApiImpl
import com.kazemieh.network.marketplace.MarketplaceApi
import com.kazemieh.network.marketplace.MarketplaceApiImpl
import com.kazemieh.network.favorite.FavoriteApi
import com.kazemieh.network.favorite.FavoriteApiImpl
import com.kazemieh.network.recentlyviewed.RecentlyViewedApi
import com.kazemieh.network.recentlyviewed.RecentlyViewedApiImpl
import com.kazemieh.network.order.OrderApi
import com.kazemieh.network.order.OrderApiImpl
import com.kazemieh.network.payment.PaymentApi
import com.kazemieh.network.payment.PaymentApiImpl
import com.kazemieh.network.profile.ProfileApi
import com.kazemieh.network.profile.ProfileApiImpl
import com.kazemieh.network.story.StoryApi
import com.kazemieh.network.story.StoryApiImpl
import com.kazemieh.network.wallet.WalletApi
import com.kazemieh.network.wallet.WalletApiImpl
import org.koin.dsl.module

val networkModule = module {
    single { com.kazemieh.network.marketplace.MarketPhotoClient() }

    // HttpClient
    single {
        HttpClientFactory.create(get())
    }

    single { com.kazemieh.network.auth.AccountSessionsApi(get()) }

    single<AuthApi> {
        AuthApiImpl(get())
    }

    single<ProfileApi> {
        ProfileApiImpl(get())
    }

    single<AdminApi> {
        AdminApiImpl(get())
    }

    single<BlogApi> {
        BlogApiImpl(get())
    }

    single<CatalogApi> {
        CatalogApiImpl(get())
    }

    single<CatalogInteractionApi> {
        CatalogInteractionApiImpl(get())
    }

    single<CanonicalMarketplaceApi> {
        CanonicalMarketplaceApiImpl(get())
    }

    single<CanonicalSearchApi> {
        CanonicalSearchApiImpl(get())
    }

    single<com.kazemieh.network.onboarding.OnboardingApi> { com.kazemieh.network.onboarding.OnboardingApiImpl(get()) }
    single { com.kazemieh.network.exchange.ExchangeApi(get()) }
    single { com.kazemieh.network.authorization.StoreAccessApi(get()) }
    single<TrustApi> {
        TrustApiImpl(get())
    }

    single<WorkspaceApi> {
        WorkspaceApiImpl(get())
    }

    single<CommerceApi> {
        CommerceApiImpl(get())
    }

    single<PriceIntelligenceApi> {
        PriceIntelligenceApiImpl(get())
    }

    single<RfqApi> {
        RfqApiImpl(get())
    }

    single<LocalServicesApi> {
        LocalServicesApiImpl(get())
    }

    single<DiscoveryFeedApi> {
        DiscoveryFeedApiImpl(get())
    }

    single<ChatSafetyApi> {
        ChatSafetyApiImpl(get())
    }

    single<StorefrontFeedApi> {
        StorefrontFeedApiImpl(get())
    }

    single<SellerScorecardApi> {
        SellerScorecardApiImpl(get())
    }

    single<LocalLogisticsApi> {
        LocalLogisticsApiImpl(get())
    }

    single<EcosystemPromotionApi> {
        EcosystemPromotionApiImpl(get())
    }

    single<BasketOptimizerApi> {
        BasketOptimizerApiImpl(get())
    }

    single<VerifiedReviewApi> {
        VerifiedReviewApiImpl(get())
    }

    single<SafeMeetupApi> {
        SafeMeetupApiImpl(get())
    }

    single<WaitlistApi> {
        WaitlistApiImpl(get())
    }

    single<SubstitutionApi> {
        SubstitutionApiImpl(get())
    }

    single<NeighborhoodApi> {
        NeighborhoodApiImpl(get())
    }

    single<SurplusBagApi> {
        SurplusBagApiImpl(get())
    }

    single<WholesaleApi> {
        WholesaleApiImpl(get())
    }

    single<LoyaltyApi> {
        LoyaltyApiImpl(get())
    }

    single<ChatToolsApi> {
        ChatToolsApiImpl(get())
    }

    single<DemandRadarApi> {
        DemandRadarApiImpl(get())
    }

    single<IndoorDirectoryApi> {
        IndoorDirectoryApiImpl(get())
    }

    single<FavoriteApi> {
        FavoriteApiImpl(get())
    }

    single<RecentlyViewedApi> {
        RecentlyViewedApiImpl(get())
    }

    single<CartApi> {
        CartApiImpl(get())
    }

    single { com.kazemieh.network.onboarding.ApplicationProgressApi(get()) }
    single { com.kazemieh.network.order.CheckoutApi(get()) }
    single<OrderApi> {
        OrderApiImpl(get())
    }

    single<AddressApi> {
        AddressApiImpl(get())
    }

    single<PaymentApi> {
        PaymentApiImpl(get())
    }

    single<WalletApi> {
        WalletApiImpl(get())
    }

    single<StoryApi> {
        StoryApiImpl(get())
    }

    single<MarketplaceApi> {
        MarketplaceApiImpl(get())
    }

    single<InteractionApi> {
        InteractionApiImpl(get())
    }

    single<FeaturesApi> {
        FeaturesApiImpl(get())
    }

    single<com.kazemieh.network.services.ServicesApi> {
        com.kazemieh.network.services.ServicesApiImpl(get())
    }

    single<com.kazemieh.network.advanced.AdvancedApi> {
        com.kazemieh.network.advanced.AdvancedApiImpl(get())
    }
}
