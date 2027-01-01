package com.kazemieh.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

internal val LocalAppFont = staticCompositionLocalOf<FontFamily?> { null }

@Composable
fun AppFont(): FontFamily = appFontFamily()

@Composable
fun appFontFamily(): FontFamily = LocalAppFont.current ?: platformAppFontFamily() ?: FontFamily.Default

@Composable
internal expect fun platformAppFontFamily(): FontFamily?

internal data class AppFontFace(val resource: FontResource, val file: String, val weight: FontWeight)

internal val appFontFaces = listOf(
    AppFontFace(Res.font.vazirmatn_regular, "vazirmatn_regular.ttf", FontWeight.Normal),
    AppFontFace(Res.font.vazirmatn_medium, "vazirmatn_medium.ttf", FontWeight.Medium),
    AppFontFace(Res.font.vazirmatn_bold, "vazirmatn_bold.ttf", FontWeight.Bold),
    AppFontFace(Res.font.vazirmatn_extrabold, "vazirmatn_extrabold.ttf", FontWeight.ExtraBold),
)

@Composable
internal fun resourceAppFontFamily(): FontFamily {
    val fonts = appFontFaces.map { face -> Font(face.resource, face.weight) }
    return remember(fonts) { FontFamily(fonts) }
}

object FontSize {
    val EXTRA_SMALL = 10.sp
    val SMALL = 12.sp
    val REGULAR = 14.sp
    val EXTRA_REGULAR = 16.sp
    val MEDIUM = 18.sp
    val EXTRA_MEDIUM = 20.sp
    val LARGE = 24.sp
    val EXTRA_LARGE = 40.sp
}
