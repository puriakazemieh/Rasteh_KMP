package com.kazemieh.designsystem

import kotlin.test.Test
import kotlin.test.assertEquals

class RastehFormattingTest {
    @Test
    fun formatsPersianAndEnglishDigits() {
        assertEquals("۱۲۳۴۵", RastehNumberFormatter.toLocalizedDigits("12345", persian = true))
        assertEquals("12345", RastehNumberFormatter.toLocalizedDigits("12345", persian = false))
    }

    @Test
    fun formatsExactIrrMoneyWithoutFloatingPoint() {
        assertEquals("۱,۲۵۰,۰۰۰ ریال", RastehPriceFormatter.format(1_250_000L, currency = "IRR", persian = true))
        assertEquals("1,250,000 IRR", RastehPriceFormatter.format(1_250_000L, currency = "IRR", persian = false))
        assertEquals("-۵۰۰ ریال", RastehPriceFormatter.format(-500L, currency = "IRR", persian = true))
    }
}
