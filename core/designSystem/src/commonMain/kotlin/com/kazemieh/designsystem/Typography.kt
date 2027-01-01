package com.kazemieh.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// =====================================================================================
//  Rasteh Design System · Typography
//  خانواده: Vazirmatn · مقیاس بر اساس DesignSystem-Rasteh
//  ۸۰۰/۳۴ عنوان بزرگ · ۷۰۰/۲۴ سرصفحه · ۶۰۰/۱۷ عنوان کارت · ۴۰۰/۱۵ بدنه (lh 1.9)
//  ۵۰۰/۱۴ دکمه · ۵۰۰/۱۱ کپشن (letterSpacing 1.5)
// =====================================================================================

@Composable
fun AppTypography(family: FontFamily = AppFont()): Typography {
    val defaults = Typography()
    return Typography(
        displayMedium = defaults.displayMedium.copy(fontFamily = family),
        displaySmall = defaults.displaySmall.copy(fontFamily = family),
        headlineLarge = defaults.headlineLarge.copy(fontFamily = family),
        headlineSmall = defaults.headlineSmall.copy(fontFamily = family),
        // کالکشن پاییز و زمستان · بزرگ‌ترین تیتر
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold, // 800
            fontSize = 34.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.6).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold, // 800
            fontSize = 28.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.4).sp
        ),
        // عنوان بخش و سرصفحه
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            lineHeight = 32.sp
        ),
        // نام محصول و عنوان کارت
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            lineHeight = 24.sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        // متن بدنه · line-height بلند برای خوانایی فارسی
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 28.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 24.sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 18.sp
        ),
        // متن دکمه
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        // کپشن/برچسب کوچک
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.sp
        )
    )
}
