package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.kazemieh.designsystem.ActionButton
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** پرداختِ امانی (escrow): بازکردنِ امانت + آزادسازی پس از دریافت. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscrowScreen(
    navigateBack: () -> Unit,
    viewModel: EscrowViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var amount by rememberSaveable(state.openedCount) { mutableStateOf("") }
    var releaseId by remember { mutableStateOf<Long?>(null) }
    var confirmingHold by remember { mutableStateOf(false) }
    val held = (state.items as? AppResult.Success)?.data?.firstOrNull { it.id == releaseId && it.status == "HELD" }
    val pendingAmount = if (confirmingHold) wholeAmount(amount) else held?.amount
    if (pendingAmount != null) {
        val dismiss = { confirmingHold = false; releaseId = null }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(if (confirmingHold) Resources.String.EscrowHoldCta else Resources.String.EscrowReleaseCta)) },
            text = {
                Column {
                    Text(stringResource(Resources.String.VendorPriceTomanFormat, pendingAmount.toLong().toFaPrice()))
                    held?.orderId?.let { Text(stringResource(Resources.String.VendorOrderIdFormat, it.toFaDigits())) }
                }
            },
            confirmButton = {
                TextButton(enabled = !state.busy, onClick = {
                    if (confirmingHold) viewModel.open(pendingAmount, null) else held?.let { viewModel.release(it.id) }
                    dismiss()
                }) { Text(stringResource(Resources.String.Confirm)) }
            },
            dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(Resources.String.Cancel)) } },
        )
    }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.EscrowTitle), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(Resources.String.EscrowIntro), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = amount,
                        onValueChange = { v -> if (v.all { it.isDigit() }) amount = v },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(Resources.String.EscrowAmountPlaceholder)) },
                        singleLine = true,
                    )
                    ActionButton(
                        onClick = { confirmingHold = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy && wholeAmount(amount) != null,
                    ) { Text(stringResource(Resources.String.EscrowHoldCta)) }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(Resources.String.EscrowMineTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            when (val e = state.items) {
                is AppResult.Loading -> item { Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { CircularProgressIndicator() } }
                is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.EscrowLoadError)) { viewModel.load() } }
                is AppResult.Success -> {
                    if (e.data.isEmpty()) item { Text(stringResource(Resources.String.EscrowEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
                    else items(e.data, key = { it.id }) { es ->
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(Resources.String.VendorPriceTomanFormat, es.amount.toLong().toFaPrice()), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                Text(statusLabelEscrowRes(es.status)?.let { stringResource(it) } ?: es.status, fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = if (es.status == "RELEASED") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                            es.orderId?.let {
                                Spacer(Modifier.height(2.dp))
                                Text(stringResource(Resources.String.VendorOrderIdFormat, it.toFaDigits()), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (es.status == "HELD") {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { releaseId = es.id }, enabled = !state.busy, shape = RoundedCornerShape(10.dp)) { Text(stringResource(Resources.String.EscrowReleaseCta)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun statusLabelEscrowRes(status: String) = when (status.uppercase()) {
    "HELD" -> Resources.String.EscrowStatusHeld
    "RELEASED" -> Resources.String.EscrowStatusReleased
    "REFUNDED" -> Resources.String.EscrowStatusRefunded
    else -> null
}
