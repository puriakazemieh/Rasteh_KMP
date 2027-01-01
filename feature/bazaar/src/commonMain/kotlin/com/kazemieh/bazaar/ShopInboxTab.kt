package com.kazemieh.bazaar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.StatusMessage
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShopInboxTab(
    state: VendorPanelState,
    load: (Boolean) -> Unit,
    open: (Long, String) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (val result = state.inbox) {
            AppResult.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.VendorLoadError)) { load(false) } }
            is AppResult.Success -> {
                item {
                    TextButton({ load(false) }, enabled = !state.loadingInbox) {
                        Text(stringResource(Resources.String.SessionRefresh))
                    }
                }
                if (result.data.items.isEmpty()) item { StatusMessage(stringResource(Resources.String.VendorInboxEmpty)) }
                items(result.data.items, key = { it.id }) { conversation ->
                    val customer = conversation.customerName?.takeIf { it.isNotBlank() }
                        ?: stringResource(Resources.String.LegacyUser)
                    Card(onClick = { open(conversation.id, customer) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(customer, style = MaterialTheme.typography.titleMedium)
                            conversation.lastMessagePreview?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (state.loadingInbox) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                else if (state.inboxPageFailed) item { StatusMessage(stringResource(Resources.String.VendorLoadError)) { load(true) } }
                else if (result.data.hasMore) item {
                    TextButton({ load(true) }) { Text(stringResource(Resources.String.VendorInboxMore)) }
                }
            }
        }
    }
}
