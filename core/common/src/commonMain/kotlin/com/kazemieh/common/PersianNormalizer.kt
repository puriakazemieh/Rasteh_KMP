package com.kazemieh.common

/**
 * Multiplatform Persian/Arabic/Latin normalization matching the server search normalizer.
 * Display text is never mutated; use this only for matching, caching and query keys.
 */
object PersianNormalizer {
    private val diacritics = Regex("[\\u064B-\\u065F\\u0670\\u0640]")
    private val whitespace = Regex("[\\s\\u200C\\u200D\\u00A0]+")

    fun normalize(input: String?): String {
        if (input.isNullOrBlank()) return ""
        val out = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                '\u064A', '\u0649', '\u06CC' -> '\u06CC'
                '\u0643', '\u06AA', '\u06A9' -> '\u06A9'
                '\u0623', '\u0625', '\u0622' -> '\u0627'
                '\u0629' -> '\u0647'
                in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0'))
                in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660'))
                else -> ch.lowercaseChar()
            }
            out.append(mapped)
        }
        return out.toString()
            .replace(diacritics, "")
            .replace(whitespace, " ")
            .trim()
    }
}
