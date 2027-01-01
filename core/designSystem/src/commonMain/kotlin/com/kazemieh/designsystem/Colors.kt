package com.kazemieh.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

// design_handoff_rasteh/tokens.json • Compose uses ARGB.
data class RastehPalette(
    val brand: Color,
    val ink: Color,
    val muted: Color,
    val light: Color,
    val line: Color,
    val green: Color,
    val danger: Color,
    val canvas: Color,
    val surface: Color,
    val action: Color,
    val onAction: Color,
    val search: Color,
    val track: Color,
    val bubble: Color,
    val metric: Color,
    val bar: Color,
    val map: Color,
    val mint: Color,
    val successBg: Color,
    val gold: Color,
    val goldInk: Color,
    val rating: Color,
    val blue: Color,
    val blueInk: Color,
    val peach: Color,
    val peachInk: Color,
    val errorBg: Color,
    val scrim: Color,
    val handle: Color,
    val skeleton: Color,
)

val LightPalette = RastehPalette(
    brand = Color(0xFF7029C8),
    ink = Color(0xFF211B2C),
    muted = Color(0xFF716C7E),
    light = Color(0xFFF3ECFF),
    line = Color(0xFFEAE7EF),
    green = Color(0xFF08775B),
    danger = Color(0xFFBA3347),
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    action = Color(0xFF7029C8),
    onAction = Color(0xFFFFFFFF),
    search = Color(0xFFF5F4F8),
    track = Color(0xFFF6F5F9),
    bubble = Color(0xFFF4F3F7),
    metric = Color(0xFFF7F5FA),
    bar = Color(0xFFD9C1FF),
    map = Color(0xFFF4F2F8),
    mint = Color(0xFFDCF4EB),
    successBg = Color(0xFFDCF6EC),
    gold = Color(0xFFFFF2D4),
    goldInk = Color(0xFF926112),
    rating = Color(0xFF976417),
    blue = Color(0xFFDFF1FF),
    blueInk = Color(0xFF206693),
    peach = Color(0xFFFCE8D9),
    peachInk = Color(0xFFA94B20),
    errorBg = Color(0xFFFFF1F2),
    scrim = Color(0x8020152F),
    handle = Color(0xFFD8D4E1),
    skeleton = Color(0xFFF1EFF5),
)

val AccentLight = LightPalette.brand
val Accent2Light = LightPalette.action
val AccentSoftLight = LightPalette.light
val GoldLight = LightPalette.goldInk
val GoldSoftLight = LightPalette.gold
val BgLight = LightPalette.canvas
val SurfaceLight = LightPalette.surface
val SurfaceVariantLight = LightPalette.search
val LineLight = LightPalette.line
val OutlineVariantLight = LightPalette.handle
val InkLight = LightPalette.ink
val InkSoftLight = LightPalette.muted
val SaleLight = LightPalette.danger
val StarLight = LightPalette.rating
val OkLight = LightPalette.green
val AmberLight = LightPalette.peachInk
val MapBlueLight = LightPalette.blueInk

val DarkPalette = RastehPalette(
    brand = Color(0xFFCCA6FF),
    ink = Color(0xFFF6F1FB),
    muted = Color(0xFFBDB5CC),
    light = Color(0xFF392653),
    line = Color(0xFF3B3547),
    green = Color(0xFF64DDB5),
    danger = Color(0xFFFF94A5),
    canvas = Color(0xFF131118),
    surface = Color(0xFF211E2A),
    action = Color(0xFF7434C3),
    onAction = Color(0xFFFFFFFF),
    search = Color(0xFF25212F),
    track = Color(0xFF1D1925),
    bubble = Color(0xFF27232F),
    metric = Color(0xFF221E2C),
    bar = Color(0xFF594078),
    map = Color(0xFF211D2B),
    mint = Color(0xFF163A32),
    successBg = Color(0xFF163A32),
    gold = Color(0xFF402F16),
    goldInk = Color(0xFFFFCC76),
    rating = Color(0xFFFFCC76),
    blue = Color(0xFF16354C),
    blueInk = Color(0xFF86CEFF),
    peach = Color(0xFF492A20),
    peachInk = Color(0xFFFFAF86),
    errorBg = Color(0xFF421F2A),
    scrim = Color(0xB806030D),
    handle = Color(0xFF61596B),
    skeleton = Color(0xFF2B2734),
)

val AccentDark = DarkPalette.brand
val Accent2Dark = DarkPalette.action
val AccentSoftDark = DarkPalette.light
val GoldDark = DarkPalette.goldInk
val GoldSoftDark = DarkPalette.gold
val BgDark = DarkPalette.canvas
val SurfaceDark = DarkPalette.surface
val SurfaceVariantDark = DarkPalette.search
val LineDark = DarkPalette.line
val OutlineVariantDark = DarkPalette.handle
val InkDark = DarkPalette.ink
val InkSoftDark = DarkPalette.muted
val SaleDark = DarkPalette.danger
val StarDark = DarkPalette.rating
val OkDark = DarkPalette.green
val AmberDark = DarkPalette.peachInk
val MapBlueDark = DarkPalette.blueInk

val CategoryYellow = Color(0xFFC26300)
val CategoryBlue = Color(0xFF006AA5)
val CategoryGreen = Color(0xFF137738)
val CategoryPurple = Color(0xFF8B46DF)
val CategoryRed = Color(0xFFDF202E)

// =====================================================================================
//  Material3 ColorScheme · مصرف‌کننده‌های فعلی از طریق MaterialTheme.colorScheme
// =====================================================================================

val LightAppColorScheme = with(LightPalette) {
    lightColorScheme(
        primary = brand,
        onPrimary = canvas,
        primaryContainer = light,
        onPrimaryContainer = brand,
        secondary = goldInk,
        onSecondary = canvas,
        secondaryContainer = gold,
        onSecondaryContainer = goldInk,
        tertiary = blueInk,
        onTertiary = canvas,
        tertiaryContainer = blue,
        onTertiaryContainer = blueInk,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = search,
        onSurfaceVariant = muted,
        outline = handle,
        outlineVariant = line,
        error = danger,
        onError = canvas,
        errorContainer = errorBg,
        onErrorContainer = danger,
        scrim = scrim,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = metric,
        surfaceContainerHighest = search,
        surfaceTint = brand,
    )
}

val DarkAppColorScheme = with(DarkPalette) {
    darkColorScheme(
        primary = brand,
        onPrimary = canvas,
        primaryContainer = light,
        onPrimaryContainer = brand,
        secondary = goldInk,
        onSecondary = canvas,
        secondaryContainer = gold,
        onSecondaryContainer = goldInk,
        tertiary = blueInk,
        onTertiary = canvas,
        tertiaryContainer = blue,
        onTertiaryContainer = blueInk,
        background = canvas,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = search,
        onSurfaceVariant = muted,
        outline = handle,
        outlineVariant = line,
        error = danger,
        onError = canvas,
        errorContainer = errorBg,
        onErrorContainer = danger,
        scrim = scrim,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = metric,
        surfaceContainerHighest = search,
        surfaceTint = brand,
    )
}

data class AppColors(
    val palette: RastehPalette,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val error: Color,
    val onError: Color,

    // توکن‌های برند کارمیلا
    val accent2: Color,
    val accentSoft: Color,
    val gold: Color,
    val line: Color,

    // معنایی
    val sale: Color,
    val star: Color,
    val ok: Color,

    // رنگ‌های دسته‌بندی
    val categoryYellow: Color,
    val categoryBlue: Color,
    val categoryGreen: Color,
    val categoryPurple: Color,
    val categoryRed: Color
)

val LocalAppColors = compositionLocalOf<AppColors> {
    error("No AppColors provided")
}

@Composable
fun provideAppColors(darkTheme: Boolean): AppColors {
    val colors = if (darkTheme) DarkAppColorScheme else LightAppColorScheme
    return remember(darkTheme) {
        AppColors(
            palette = if (darkTheme) DarkPalette else LightPalette,
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = colors.onPrimaryContainer,
            secondary = colors.secondary,
            onSecondary = colors.onSecondary,
            secondaryContainer = colors.secondaryContainer,
            onSecondaryContainer = colors.onSecondaryContainer,
            background = colors.background,
            onBackground = colors.onBackground,
            surface = colors.surface,
            onSurface = colors.onSurface,
            surfaceVariant = colors.surfaceVariant,
            onSurfaceVariant = colors.onSurfaceVariant,
            outline = colors.outline,
            error = colors.error,
            onError = colors.onError,
            // توکن‌های برند کارمیلا
            accent2 = if (darkTheme) Accent2Dark else Accent2Light,
            accentSoft = if (darkTheme) AccentSoftDark else AccentSoftLight,
            gold = if (darkTheme) GoldDark else GoldLight,
            line = if (darkTheme) LineDark else LineLight,
            // معنایی
            sale = if (darkTheme) SaleDark else SaleLight,
            star = if (darkTheme) StarDark else StarLight,
            ok = if (darkTheme) OkDark else OkLight,
            // دسته‌بندی‌ها
            categoryYellow = CategoryYellow,
            categoryBlue = CategoryBlue,
            categoryGreen = CategoryGreen,
            categoryPurple = CategoryPurple,
            categoryRed = CategoryRed
        )
    }
}
