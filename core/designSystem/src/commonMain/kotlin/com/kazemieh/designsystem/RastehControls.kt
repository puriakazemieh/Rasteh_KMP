package com.kazemieh.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val palette = AppTheme.colors.palette
    BoxWithConstraints(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.track)) {
        val scroll = maxWidth < 68.dp * options.size * LocalDensity.current.fontScale
        Row(
            Modifier.fillMaxWidth().selectableGroup()
                .then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val active = option == selected
                val background = when {
                    !active -> Color.Transparent
                    filled -> palette.action
                    else -> palette.surface
                }
                Box(
                    (if (scroll) Modifier.widthIn(min = 88.dp) else Modifier.weight(1f)).heightIn(min = 48.dp).clip(RoundedCornerShape(11.dp))
                        .background(background)
                        .selectable(active, role = Role.Tab) { onSelect(option) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(option), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            !active -> palette.ink
                            filled -> palette.onAction
                            else -> palette.brand
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun StatusMessage(message: String, onRetry: (() -> Unit)? = null) {
    val palette = AppTheme.colors.palette
    Column(
        Modifier.fillMaxWidth().padding(Spacing.gutter)
            .background(if (onRetry == null) palette.track else palette.errorBg, MaterialTheme.shapes.medium)
            .padding(Spacing.panel),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, color = if (onRetry == null) palette.ink else palette.danger, textAlign = TextAlign.Center)
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text(stringResource(Resources.String.CapCommonRetry)) }
        }
    }
}

@Composable
fun SignOutConfirmation(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        SignOutContent(onDismiss, onConfirm)
    }
}

@Composable
fun SignOutContent(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(stringResource(Resources.String.SignOut), style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { onDismiss(); onConfirm() }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Resources.String.Confirm), color = MaterialTheme.colorScheme.error)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Resources.String.Cancel)) }
        }
    }
}

@Composable
fun ActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = AppTheme.colors.palette
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Spacing.actionHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Radius.button),
        colors = ButtonDefaults.buttonColors(containerColor = palette.action, contentColor = palette.onAction),
        content = content,
    )
}
