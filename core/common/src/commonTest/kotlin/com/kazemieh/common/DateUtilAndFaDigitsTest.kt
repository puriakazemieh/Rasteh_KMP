package com.kazemieh.common

import com.kazemieh.common.util.formatDateTime
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import kotlin.test.Test
import kotlin.test.assertEquals

class DateUtilAndFaDigitsTest {

    @Test
    fun formatDateTime_handlesNullAndIsoStrings() {
        assertEquals("", formatDateTime(null))
        assertEquals("2026/12/28 10:30", formatDateTime("2026-12-28T10:30:00Z"))
        assertEquals("2025/01/05 09:05", formatDateTime("2025-01-05T09:05:42+03:30"))
    }

    @Test
    fun formatDateTime_preservesInvalidOrShortInputs() {
        assertEquals("2026-12-28", formatDateTime("2026-12-28"))
        assertEquals("invalid", formatDateTime("invalid"))
        assertEquals("2026/12 10:30", formatDateTime("2026/12T10:30:00Z"))
    }

    @Test
    fun toFaDigits_convertsLatinDigitsAndPreservesOtherCharacters() {
        assertEquals("۰۱۲۳۴۵۶۷۸۹", "0123456789".toFaDigits())
        assertEquals("کد: ۱۲۳-ABC٬۴۵۶", "کد: 123-ABC٬456".toFaDigits())
        assertEquals("۴۲", 42.toFaDigits())
        assertEquals("۹۸۷۶۵۴۳۲۱۰", 9876543210L.toFaDigits())
    }

    @Test
    fun toFaPrice_formatsGroupsAndSigns() {
        assertEquals("۰", 0L.toFaPrice())
        assertEquals("۹۵۰", 950L.toFaPrice())
        assertEquals("۴۸۵٬۰۰۰", 485_000L.toFaPrice())
        assertEquals("۱٬۲۳۴٬۵۶۷٬۸۹۰", 1_234_567_890L.toFaPrice())
        assertEquals("-۱۲۵٬۰۰۰", (-125_000L).toFaPrice())
        assertEquals("۱۲٬۳۴۵", 12_345L.toFaPrice(groupSeparator = '٬'))
        assertEquals("۱۲,۳۴۵", 12_345L.toFaPrice(groupSeparator = ','))
    }
}
