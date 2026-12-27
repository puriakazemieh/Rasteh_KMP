package com.kazemieh.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Deprecated(
    message = "Use RastehFilterChip instead. CarmillaFilterChip is kept only as a short-term migration alias.",
    replaceWith = ReplaceWith("RastehFilterChip(text, selected, onClick, modifier)"),
)
@Composable
fun CarmillaFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = RastehFilterChip(text = text, selected = selected, onClick = onClick, modifier = modifier)
