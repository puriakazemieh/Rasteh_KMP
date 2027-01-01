package com.kazemieh.rasteh

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.kazemieh.admin.options.adminOptionsModule
import com.kazemieh.admin.orders.adminOrdersModule
import com.kazemieh.admin.products.adminProductsModule
import com.kazemieh.admin.wallet.adminWalletModule
import com.kazemieh.admin.blog.adminBlogModule
import com.kazemieh.auth.authModule
import com.kazemieh.bazaar.bazaarModule
import com.kazemieh.blog.blogModule
import com.kazemieh.cart.cartModule
import com.kazemieh.catalog.catalogModule
import com.kazemieh.common.AppLanguage
import com.kazemieh.common.AppThemeMode
import com.kazemieh.data.di.dataModule
import com.kazemieh.data.di.platformModule
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.ProvideWindowSizeClass
import com.kazemieh.designsystem.brand.ProvideBrand
import com.kazemieh.details.di.detailsModule
import com.kazemieh.domain.settings.ObserveLanguageUseCase
import com.kazemieh.domain.settings.ObserveThemeModeUseCase
import com.kazemieh.domain.auth.AuthRepository
import com.kazemieh.main.mainModule
import com.kazemieh.navigation.AppNavHost
import com.kazemieh.network.di.networkModule
import com.kazemieh.orders.di.ordersModule
import com.kazemieh.profile.profileModule
import com.kazemieh.settings.settingsModule
import org.jetbrains.compose.resources.InternalResourceApi
import org.koin.compose.koinInject
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

@OptIn(InternalResourceApi::class)
@Composable
fun App(onSystemBarAppearance: (lightBackground: Boolean) -> Unit = {}) {
    val observeLanguageUseCase = koinInject<ObserveLanguageUseCase>()
    val observeThemeModeUseCase = koinInject<ObserveThemeModeUseCase>()
    val authRepository = koinInject<AuthRepository>()

    LaunchedEffect(authRepository) {
        // On Web this asks the BFF to rehydrate a valid HttpOnly-cookie session.
        // Native targets intentionally keep the current memory-only local behavior.
        authRepository.restoreSession()
    }

    val language by observeLanguageUseCase().collectAsState(AppLanguage.PERSIAN)
    val themeMode by observeThemeModeUseCase().collectAsState(AppThemeMode.LIGHT)

    AppTheme(
        themeMode = themeMode,
        language = language
    ) {
        val lightBackground = AppTheme.colors.palette == com.kazemieh.designsystem.LightPalette
        androidx.compose.runtime.SideEffect { onSystemBarAppearance(lightBackground) }
        ProvideBrand {
            ProvideWindowSizeClass {
                AppNavHost()
            }
        }
    }
}

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        printLogger()
        config?.invoke(this)
        modules(
            platformModule(),
            networkModule,
            dataModule,
            mainModule,
            bazaarModule,
            authModule,
            profileModule,
            cartModule,
            catalogModule,
            settingsModule,
            adminProductsModule,
            adminOrdersModule,
            adminOptionsModule,
            adminWalletModule,
            adminBlogModule,
            blogModule,
            detailsModule,
            ordersModule
        )
    }
}
