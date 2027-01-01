package com.kazemieh.designsystem

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object RastehTouchTarget {
    val Min: Dp = 48.dp
}

fun Modifier.minTouchTarget(minSize: Dp = RastehTouchTarget.Min): Modifier =
    sizeIn(minWidth = minSize, minHeight = minSize)

fun Modifier.rastehHeading(): Modifier = semantics { heading() }

fun Modifier.rastehStateDescription(label: String): Modifier = semantics { stateDescription = label }

object RastehNumberFormatter {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toLocalizedDigits(input: String, persian: Boolean = true): String {
        if (!persian) return input
        val out = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') out.append(persianDigits[ch - '0'])
            else out.append(ch)
        }
        return out.toString()
    }
}

/** Exact integer money formatter (no Double rounding). */
object RastehPriceFormatter {
    fun checkoutIrr(amount: Long): String =
        if (amount % 10L == 0L) format(amount / 10L, "تومان") else format(amount)

    fun format(minorUnits: Long, currency: String = "IRR", persian: Boolean = true): String {
        val sign = if (minorUnits < 0) "-" else ""
        val raw = (if (minorUnits < 0) -minorUnits else minorUnits).toString()
        val grouped = raw.reversed().chunked(3).joinToString(",").reversed()
        val localized = RastehNumberFormatter.toLocalizedDigits(sign + grouped, persian)
        val unit = if (persian && currency.equals("IRR", ignoreCase = true)) "ریال" else currency
        return "$localized $unit"
    }
}
