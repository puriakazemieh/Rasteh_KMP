package com.kazemieh.common

import kotlin.test.Test
import kotlin.test.assertEquals

class PersianNormalizerTest {
    @Test
    fun normalizesArabicVariantsDigitsZwnjAndDiacritics() {
        assertEquals(
            expected = "کابل برق مسی 123 456 led",
            actual = PersianNormalizer.normalize("  كابلِ بَرقِ مسي\u200C ۱۲۳ ٤٥٦ LED  "),
        )
    }

    @Test
    fun handlesNullAndBlankInput() {
        assertEquals("", PersianNormalizer.normalize(null))
        assertEquals("", PersianNormalizer.normalize("   \u200C  "))
    }
}
