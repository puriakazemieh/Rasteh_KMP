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

/** کارت‌های هدیه (giftcard): ساخت، دریافت با کد، فهرست. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftCardsScreen(
    navigateBack: () -> Unit,
    viewModel: GiftCardsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var amount by remember { mutableStateOf("") }
    var issue by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    var code by remember { mutableStateOf("") }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.GcTitle), style = MaterialTheme.typography.titleLarge) },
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
                Text(stringResource(Resources.String.GcIssueTitle), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            item {
                val value = wholeAmount(amount)?.toLong()
                TextField(amount, { if (it.all(Char::isDigit) && it.length <= 10) amount = it },
                    Modifier.fillMaxWidth(), singleLine = true, enabled = !state.busy,
                    label = { Text(stringResource(Resources.String.MarketIssueAmount)) })
                ActionButton(onClick = { issue = true }, enabled = value != null && !state.busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Resources.String.GcIssueTitle))
                }
                if (issue && value != null) ExchangeConfirm(stringResource(Resources.String.GcIssueTitle) + "\n" + money(value),
                    state.busy, { issue = false }) { issue = false; viewModel.issue(value.toDouble()) }
            }
            item {
                Text(stringResource(Resources.String.GcRedeemTitle), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = code, onValueChange = { code = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text(stringResource(Resources.String.GcCodePlaceholder)) }, singleLine = true)
                    ActionButton(onClick = { viewModel.redeem(code) }, enabled = !state.busy && code.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(stringResource(Resources.String.GcRedeemCta)) }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(Resources.String.GcMineTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            when (val c = state.cards) {
                is AppResult.Loading -> item { Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { CircularProgressIndicator() } }
                is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.EscrowLoadError)) { viewModel.load() } }
                is AppResult.Success -> {
                    if (c.data.isEmpty()) item { Text(stringResource(Resources.String.GcEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
                    else items(c.data, key = { it.id }) { card ->
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp)) {
                            Text(stringResource(Resources.String.GcCodeFormat, card.code.toFaDigits()), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.height(6.dp))
                            Text(stringResource(Resources.String.GcBalanceFormat, card.balance.toLong().toFaPrice()), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}
