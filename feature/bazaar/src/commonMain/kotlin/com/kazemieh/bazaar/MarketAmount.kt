package com.kazemieh.bazaar

import com.kazemieh.domain.marketplace.Product

// Legacy APIs accept Double. Only submit whole amounts that it can represent exactly.
internal fun wholeAmount(input: String, allowZero: Boolean = false): Double? {
    if (input.isEmpty() || input.any { !it.isDigit() }) return null
    val value = input.map { it.digitToInt() }.joinToString("").toLongOrNull() ?: return null
    if ((!allowZero && value == 0L) || value > 9_007_199_254_740_991L) return null
    return value.toDouble()
}

internal val Product.availableForOrder: Boolean
    get() = active && purchasable && stock > 0 && shopId != null
