package com.kazemieh.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Adaptive layout contract:
 * - Compact / Medium: single-pane (detail when requested, otherwise list).
 * - Expanded (>= 840dp): side-by-side master-detail.
 */
@Composable
fun MasterDetailLayout(
    showDetailOnCompact: Boolean,
    listPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sizeClass = windowSizeClass()
    if (sizeClass.isExpanded) {
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.weight(0.4f).fillMaxHeight()) { listPane() }
            Box(modifier = Modifier.weight(0.6f).fillMaxHeight()) { detailPane() }
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            if (showDetailOnCompact) detailPane() else listPane()
        }
    }
}
