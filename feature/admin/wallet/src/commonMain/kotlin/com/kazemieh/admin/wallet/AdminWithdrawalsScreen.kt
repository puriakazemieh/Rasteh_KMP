package com.kazemieh.admin.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.LoadingCard
import com.kazemieh.designsystem.messagebar.ContentWithMessageBar
import com.kazemieh.designsystem.messagebar.rememberMessageBarState
import com.kazemieh.designsystem.util.anyToString
import com.kazemieh.domain.wallet.AdminWithdrawal
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminWithdrawalsScreen(
    onBackClick: () -> Unit,
    embedded: Boolean = false
) {
    val viewModel = koinViewModel<AdminWithdrawalsViewModel>()
    val state by viewModel.state.collectAsState()
    val messageBarState = rememberMessageBarState()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var selectedWithdrawal by remember { mutableStateOf<AdminWithdrawal?>(null) }
    var showProcessDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AdminWithdrawalsEffect.ShowError -> messageBarState.addError(effect.message)
                is AdminWithdrawalsEffect.ProcessSuccess -> {
                    messageBarState.addSuccess(getString(Resources.String.AdmWdProcessed))
                    showProcessDialog = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            if (!embedded) TopAppBar(
                title = { Text(stringResource(Resources.String.ExchangeWithdrawals), fontFamily = AppFont()) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            modifier = Modifier.graphicsLayer { rotationY = if (isRtl) 180f else 0f },
                            painter = painterResource(Resources.Icon.BackArrow),
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { padding ->
        ContentWithMessageBar(
            modifier = Modifier.padding(padding),
            messageBarState = messageBarState
        ) {
            when (val result = state.withdrawalsState) {
                is AppResult.Loading -> LoadingCard(Modifier.fillMaxSize())
                is AppResult.Error -> com.kazemieh.designsystem.StatusMessage(anyToString(result.message)) {
                    viewModel.handleIntent(AdminWithdrawalsIntent.LoadWithdrawals)
                }
                is AppResult.Success -> WithdrawalQueue(result.data) {
                    selectedWithdrawal = it
                    showProcessDialog = true
                }
            }
        }
    }

    if (showProcessDialog && selectedWithdrawal != null) {
        ProcessWithdrawalDialog(
            withdrawal = selectedWithdrawal!!,
            isLoading = state.isProcessing,
            onDismiss = { showProcessDialog = false },
            onConfirm = { status, note ->
                viewModel.handleIntent(AdminWithdrawalsIntent.ProcessWithdrawal(selectedWithdrawal!!.id, status, note))
            }
        )
    }
}

@Composable
fun WithdrawalQueue(all: List<AdminWithdrawal>, review: (AdminWithdrawal) -> Unit) {
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>("PENDING") }
    val filtered = all.filter { selected == null || it.status.uppercase() == selected ||
        (selected == "PENDING" && it.status.equals("APPROVED", true)) }
    val chips = listOf(
        "PENDING" to stringResource(Resources.String.AdminShopsPending),
        "PAID" to stringResource(Resources.String.AdmWdPaid),
        "REJECTED" to stringResource(Resources.String.AdminShopsRejected),
        null to stringResource(Resources.String.AdmIntAll),
    )
    val scroll = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(selected) { scroll.scrollToItem(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        val count = all.count { it.status.uppercase() in setOf("PENDING", "APPROVED") }
        com.kazemieh.designsystem.SegmentedControl(
            options = chips.map { it.first },
            selected = selected,
            label = { status ->
                val label = chips.first { it.first == status }.second
                if (status == "PENDING" && count > 0) "$label (${count.toString().toFaDigits()})" else label
            },
            onSelect = { selected = it },
        )
        LazyColumn(Modifier.weight(1f), state = scroll, contentPadding = PaddingValues(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)) {
            if (filtered.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(Resources.String.NothingHere), color = AppTheme.colors.palette.muted)
                }
            }
            items(filtered, key = { it.id }) { withdrawal ->
                WithdrawalItem(withdrawal) { review(withdrawal) }
            }
        }
    }
}

private fun AdminWithdrawal.amountLabel(): String {
    val whole = amount.toLong()
    return if (whole.toDouble() == amount) whole.toFaPrice() else amount.toString().toFaDigits()
}

@Composable
private fun WithdrawalAmount(withdrawal: AdminWithdrawal) {
    val palette = AppTheme.colors.palette
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(palette.action).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Resources.String.Amount),
            fontSize = FontSize.EXTRA_SMALL, color = palette.onAction, fontFamily = AppFont())
        Text(stringResource(Resources.String.PriceFormat, withdrawal.amountLabel()),
            fontWeight = FontWeight.ExtraBold, fontSize = FontSize.LARGE,
            color = palette.onAction, fontFamily = AppFont())
    }
}

@Composable
fun WithdrawalItem(withdrawal: AdminWithdrawal, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val statusUpper = withdrawal.status.uppercase()
    val palette = colors.palette
    val (statusColor, statusText) = when (statusUpper) {
        "PAID" -> palette.successBg to palette.green
        "REJECTED" -> palette.errorBg to palette.danger
        else -> palette.gold to palette.goldInk
    }
    val statusLabel = stringResource(
        when (statusUpper) {
            "APPROVED" -> Resources.String.AdminShopsApproved
            "PAID" -> Resources.String.AdmWdPaid
            "REJECTED" -> Resources.String.AdminShopsRejected
            else -> Resources.String.AdminShopsPending
        }
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = withdrawal.userFullName ?: withdrawal.userEmail ?: stringResource(Resources.String.UserIdLabelFormat, withdrawal.userId),
                    fontWeight = FontWeight.Bold,
                    fontFamily = AppFont(),
                    color = colors.onSurface
                )
                Text("#${withdrawal.id}  ·  ${withdrawal.createdAt.take(16).replace('T', ' ')}".toFaDigits(),
                    color = colors.onSurfaceVariant, fontSize = FontSize.SMALL)
                if (withdrawal.userFullName != null && withdrawal.userEmail != null) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = withdrawal.userEmail!!,
                        fontSize = FontSize.EXTRA_SMALL,
                        color = colors.onSurfaceVariant,
                        fontFamily = AppFont()
                    )
                }
            }
            Text(
                text = statusLabel,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor)
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                fontSize = FontSize.EXTRA_SMALL,
                fontWeight = FontWeight.Bold,
                color = statusText,
                fontFamily = AppFont()
            )
        }
        WithdrawalAmount(withdrawal)
        Column(Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(14.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Resources.String.Iban), color = colors.onSurfaceVariant)
            Text("\u2066${withdrawal.iban}\u2069", fontWeight = FontWeight.Bold)
            if (withdrawal.settlementOrderIds.isNotEmpty()) {
                var expanded by remember(withdrawal.id) { mutableStateOf(false) }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(stringResource(Resources.String.AdminSettlementOrders, withdrawal.settlementOrderIds.size.toString().toFaDigits()))
                }
                if (expanded) Text(withdrawal.settlementOrderIds.joinToString("، ") { it.toString().toFaDigits() })
            }
            withdrawal.adminNote?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(Resources.String.AdmWdAdminNote), color = colors.onSurfaceVariant)
                Text(it)
            }
        }
        if (statusUpper in setOf("PENDING", "APPROVED")) {
            Text(
                text = stringResource(Resources.String.AdmWdReviewBtn),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.palette.action)
                    .clickable { onClick() }
                    .padding(vertical = 16.dp),
                textAlign = TextAlign.Center,
                fontSize = FontSize.SMALL,
                fontWeight = FontWeight.Bold,
                color = colors.palette.onAction,
                fontFamily = AppFont()
            )
        }
    }
}

@Composable
fun ProcessWithdrawalDialog(
    withdrawal: AdminWithdrawal,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    var adminNote by remember(withdrawal.id) { mutableStateOf("") }
    var checked by remember(withdrawal.id) { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text(stringResource(Resources.String.AdmWdDialogTitle), fontFamily = AppFont()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Resources.String.AdmWdUserFormat, withdrawal.userFullName ?: withdrawal.userId), fontFamily = AppFont())
                Text(stringResource(Resources.String.AdmWdEmailFormat, withdrawal.userEmail ?: "-"), fontFamily = AppFont())
                WithdrawalAmount(withdrawal)
                Text(stringResource(Resources.String.AdmWdIbanFormat, withdrawal.iban), fontFamily = AppFont())
                Text(stringResource(Resources.String.AdminPayoutManual))
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked, { checked = it }, enabled = !isLoading)
                    Text(stringResource(Resources.String.AdminPayoutVerified))
                }
                OutlinedTextField(
                    enabled = !isLoading,
                    value = adminNote,
                    onValueChange = { adminNote = it },
                    label = { Text(stringResource(Resources.String.AdmWdAdminNote), fontFamily = AppFont()) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onConfirm("REJECTED", adminNote.ifEmpty { null }) },
                    enabled = !isLoading && adminNote.isNotBlank(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(Resources.String.AdmWdReject), fontFamily = AppFont())
                }
                Button(
                    onClick = { onConfirm("PAID", adminNote.ifBlank { null }) },
                    enabled = !isLoading && checked
                ) {
                    Text(stringResource(Resources.String.AdmWdApprovePay), fontFamily = AppFont())
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(stringResource(Resources.String.Cancel), fontFamily = AppFont())
            }
        }
    )
}
