package com.kazemieh.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.auth.AccountSession
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.Resources.String as Labels
import com.kazemieh.designsystem.Resources.Icon as Icons
import com.kazemieh.designsystem.StatusMessage
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ConnectedDevicesScreen(navigateBack: () -> Unit) {
    val model = koinViewModel<ConnectedDevicesViewModel>()
    val state by model.state.collectAsState()
    ConnectedDevicesContent(state, navigateBack, model::refresh, model::revoke)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectedDevicesContent(
    state: ConnectedDevicesState,
    navigateBack: () -> Unit,
    refresh: () -> Unit,
    revoke: (AccountSession) -> Unit,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var selected by remember { mutableStateOf<AccountSession?>(null) }
    selected?.let { session ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(stringResource(Labels.SessionRevoke)) },
            text = { Text(stringResource(if (session.current) Labels.SessionConfirmCurrent else Labels.SessionConfirmOther)) },
            confirmButton = {
                TextButton(onClick = { selected = null; revoke(session) }) {
                    Text(stringResource(Labels.SessionRevoke))
                }
            },
            dismissButton = { TextButton({ selected = null }) { Text(stringResource(Labels.Cancel)) } },
        )
    }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(Labels.ConnectedDevices)) },
            navigationIcon = {
                IconButton(navigateBack) {
                    Icon(painterResource(Icons.BackArrow), stringResource(Labels.BackDesc),
                        Modifier.graphicsLayer { rotationY = if (rtl) 180f else 0f })
                }
            },
            actions = {
                TextButton(refresh, enabled = !state.revoking && state.devices != AppResult.Loading) {
                    Text(stringResource(Labels.SessionRefresh))
                }
            },
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.revoking) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (state.revokeFailed) item { StatusMessage(stringResource(Labels.SessionRevokeFailed)) }
            when (val result = state.devices) {
                AppResult.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                is AppResult.Error -> item { StatusMessage(stringResource(Labels.SessionLoadFailed), refresh) }
                is AppResult.Success -> {
                    if (result.data.isEmpty()) item { StatusMessage(stringResource(Labels.SessionEmpty)) }
                    items(result.data, key = { it.id }) { session ->
                        SessionCard(session, !state.revoking) { selected = session }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: AccountSession, enabled: Boolean, revoke: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val title = when (session.client) {
                "ANDROID" -> "Android"
                "IOS" -> "iOS"
                "WEB" -> stringResource(Labels.SessionWeb)
                "DESKTOP" -> stringResource(Labels.SessionDesktop)
                else -> stringResource(Labels.SessionOther)
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (session.current) {
                Text(stringResource(Labels.SessionCurrent), color = MaterialTheme.colorScheme.primary)
            }
            Text(stringResource(Labels.SessionSignedInAt, sessionTimestamp(session.signedInAt)))
            Text(stringResource(Labels.SessionLastRefreshed, sessionTimestamp(session.lastRefreshedAt)))
            TextButton(revoke, enabled = enabled) { Text(stringResource(Labels.SessionRevoke)) }
        }
    }
}

private fun sessionTimestamp(utc: String): String =
    "\u2066" + utc.take(16).replace('T', ' ').toFaDigits() + " UTC\u2069"
