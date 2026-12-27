package com.kazemieh.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Deprecated(
    message = "Use RastehBadge instead. CarmillaBadge is kept only as a short-term migration alias.",
    replaceWith = ReplaceWith("RastehBadge(text, style, modifier)"),
)
@Composable
fun CarmillaBadge(
    text: String,
    style: BadgeStyle,
    modifier: Modifier = Modifier,
) = RastehBadge(text = text, style = style, modifier = modifier)
