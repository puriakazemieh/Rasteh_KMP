package com.kazemieh.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.domain.workspace.WorkspaceCapability
import com.kazemieh.domain.workspace.WorkspaceContext
import com.kazemieh.domain.workspace.WorkspaceRouteGuard
import org.jetbrains.compose.resources.stringResource

/**
 * Centralized UI route guard for privileged workspaces (Vendor, Agent, Admin).
 * Server-side authorization remains the authoritative security boundary.
 */
@Composable
fun PrivilegedRouteGuard(
    context: WorkspaceContext,
    requiredCapability: WorkspaceCapability,
    onUnauthorized: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (WorkspaceRouteGuard.canAccess(context, requiredCapability)) {
        content()
    } else {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(Resources.String.MainGuardDenied),
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(
                    onClick = onUnauthorized,
                    modifier = Modifier.minTouchTarget(),
                ) {
                    Text(stringResource(Resources.String.LegacyBack))
                }
            }
        }
    }
}
