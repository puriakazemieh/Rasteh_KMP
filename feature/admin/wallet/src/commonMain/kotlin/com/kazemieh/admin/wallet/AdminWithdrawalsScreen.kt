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
import com.kazemieh.domain.wallet.AdminPayoutChecks
import com.kazemieh.domain.wallet.AdminWithdrawal
import com.kazemieh.domain.wallet.AdminWithdrawalAction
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

    var selectedId by remember { mutableStateOf<Long?>(null) }
    val selectedWithdrawal = (state.withdrawalsState as? AppResult.Success)?.data?.find { it.id == selectedId }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is AdminWithdrawalsEffect.ShowError -> messageBarState.addError(effect.message)
                is AdminWithdrawalsEffect.ProcessSuccess -> {
                    messageBarState.addSuccess(getString(Resources.String.AdmWdProcessed))
                    if (effect.closeReview) selectedId = null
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
                    selectedId = it.id
                }
            }
        }
    }

    if (selectedWithdrawal?.reviewable == true) {
        ProcessWithdrawalDialog(
            withdrawal = selectedWithdrawal,
            isLoading = state.isProcessing,
            onDismiss = { selectedId = null },
            onAction = { viewModel.handleIntent(AdminWithdrawalsIntent.ProcessWithdrawal(selectedWithdrawal.id, it)) },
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

private fun Double.amountLabel(): String {
    val whole = toLong()
    return if (whole.toDouble() == this) whole.toFaPrice() else toString().toFaDigits()
}

@Composable
private fun WithdrawalAmount(withdrawal: AdminWithdrawal) {
    val palette = AppTheme.colors.palette
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(palette.action).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Resources.String.Amount),
            fontSize = FontSize.SMALL, color = palette.onAction, fontFamily = AppFont())
        Text(stringResource(Resources.String.PriceFormat, withdrawal.amount.amountLabel()),
            fontWeight = FontWeight.ExtraBold, fontSize = FontSize.LARGE,
            color = palette.onAction, fontFamily = AppFont())
    }
}

@Composable
fun WithdrawalItem(withdrawal: AdminWithdrawal, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val statusUpper = withdrawal.status.uppercase()
    val palette = colors.palette
    val (statusBackground, statusColor) = when (statusUpper) {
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
                    .background(statusBackground)
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                fontSize = FontSize.EXTRA_SMALL,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                fontFamily = AppFont()
            )
        }
        WithdrawalAmount(withdrawal)
        Column(Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(14.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val masked = maskedIban(withdrawal.iban)
            val checks = withdrawal.payoutChecks
            if (checks == null) {
                Text(stringResource(Resources.String.Iban), color = colors.onSurfaceVariant)
                Text(masked, fontWeight = FontWeight.Bold)
            } else SettlementChecks(checks, masked)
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
        if (withdrawal.reviewable) {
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

private val AdminWithdrawal.reviewable: Boolean get() =
    status in setOf("PENDING", "APPROVED") || payoutChecks?.openCases?.isNotEmpty() == true

private fun maskedIban(iban: String) = "\u2066•••• ${iban.takeLast(4).toFaDigits()}\u2069"

@Composable
private fun SettlementChecks(checks: AdminPayoutChecks, maskedIban: String) {
    val strings = Resources.String
    val bank = checks.bankName?.let { "$it  ·  $maskedIban" } ?: maskedIban
    CheckRow(stringResource(strings.PayoutOwnerMatch), stringResource(strings.payoutOwnership(checks.ownership)),
        checks.ownership != "VERIFIED")
    CheckRow(stringResource(strings.PayoutBankDestination), bank)
    val shortfall = when {
        checks.ledgerShortfall > 0 -> stringResource(strings.PriceFormat, checks.ledgerShortfall.amountLabel())
        !checks.ledgerConsistent -> stringResource(strings.PayoutLedgerMismatch)
        else -> stringResource(strings.PayoutNone)
    }
    CheckRow(stringResource(strings.PayoutLedgerShortfall), shortfall, !checks.ledgerConsistent || checks.ledgerShortfall > 0)
    CheckRow(stringResource(strings.PayoutOpenCases),
        if (checks.openCases.isEmpty()) stringResource(strings.PayoutNone) else checks.openCases.size.toFaDigits(),
        checks.openCases.isNotEmpty())
    checks.receiptReference?.let { CheckRow(stringResource(strings.PayoutReceipt), "\u2066$it\u2069") }
}

@Composable
private fun CheckRow(label: String, value: String, blocked: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), color = AppTheme.colors.onSurfaceVariant)
        Text(value, Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold,
            color = if (blocked) AppTheme.colors.palette.danger else AppTheme.colors.onSurface)
    }
}

@Composable
private fun ProcessWithdrawalDialog(
    withdrawal: AdminWithdrawal,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onAction: (AdminWithdrawalAction) -> Unit,
) {
    val strings = Resources.String
    val checks = withdrawal.payoutChecks
    val financed = checks != null || withdrawal.settlementOrderIds.isNotEmpty()
    val pending = withdrawal.status == "PENDING"
    val active = pending || withdrawal.status == "APPROVED"
    var adminNote by remember(withdrawal.id) { mutableStateOf("") }
    var receipt by remember(withdrawal.id) { mutableStateOf("") }
    var checked by remember(withdrawal.id) { mutableStateOf(false) }
    val receiptValid = receipt.trim().matches(Regex("[A-Za-z0-9][A-Za-z0-9/._-]{0,79}"))

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text(stringResource(strings.AdmWdDialogTitle), fontFamily = AppFont()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(strings.AdmWdUserFormat, withdrawal.userFullName ?: withdrawal.userId), fontFamily = AppFont())
                WithdrawalAmount(withdrawal)
                Text(stringResource(strings.AdmWdIbanFormat, "\u2066${withdrawal.iban}\u2069"), fontFamily = AppFont())
                checks?.let {
                    SettlementChecks(it, maskedIban(withdrawal.iban))
                    if (active && !it.sellerVerification) {
                        TextButton(onClick = { onAction(AdminWithdrawalAction.VerifyOwnership) }, enabled = !isLoading) {
                            Text(stringResource(strings.PayoutVerify))
                        }
                    } else if (active && it.ownership != "VERIFIED") {
                        Text(stringResource(strings.PayoutSellerMustVerify), style = MaterialTheme.typography.bodySmall)
                    }
                    PayoutCaseControls(withdrawal.settlementOrderIds.takeIf { active }.orEmpty(), it, isLoading, onAction)
                }
                if (active && financed && !pending) {
                    Text(stringResource(strings.PayoutVerifiedReceiptHelp), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(receipt, { input ->
                        receipt = input.map { character -> character.digitToIntOrNull()?.digitToChar() ?: character }
                            .joinToString("")
                    }, Modifier.fillMaxWidth(), enabled = !isLoading && checks?.clear == true, singleLine = true,
                        isError = receipt.isNotBlank() && !receiptValid, label = { Text(stringResource(strings.PayoutReceipt)) })
                }
                if (active && !financed) {
                    Text(stringResource(strings.AdminPayoutManual))
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, { checked = it }, enabled = !isLoading)
                        Text(stringResource(strings.AdminPayoutVerified))
                    }
                }
                if (active) OutlinedTextField(adminNote, { adminNote = it }, Modifier.fillMaxWidth(), enabled = !isLoading,
                    label = { Text(stringResource(strings.AdmWdAdminNote), fontFamily = AppFont()) })
            }
        },
        confirmButton = {
            if (active) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onAction(AdminWithdrawalAction.Decide("REJECTED", adminNote.trim())) },
                    enabled = !isLoading && adminNote.isNotBlank(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(strings.AdmWdReject), fontFamily = AppFont())
                }
                val status = if (financed && pending) "APPROVED" else "PAID"
                val label = when {
                    !financed -> strings.AdmWdApprovePay
                    pending -> strings.PayoutApprove
                    else -> strings.PayoutRecordReceipt
                }
                Button(
                    onClick = {
                        onAction(AdminWithdrawalAction.Decide(status, adminNote.trim().ifEmpty { null },
                            receipt.trim().takeIf { financed && !pending }))
                    },
                    enabled = !isLoading && if (financed) checks?.clear == true && (pending || receiptValid) else checked,
                ) {
                    Text(stringResource(label), fontFamily = AppFont())
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text(stringResource(strings.Cancel), fontFamily = AppFont())
            }
        },
    )
}

@Composable
private fun PayoutCaseControls(
    orders: List<Long>,
    checks: AdminPayoutChecks,
    busy: Boolean,
    onAction: (AdminWithdrawalAction) -> Unit,
) {
    val strings = Resources.String
    var showNew by remember(checks.openCases) { mutableStateOf(false) }
    var closing by remember(checks.openCases) { mutableStateOf<Long?>(null) }
    var note by remember(showNew, closing, checks.openCases) { mutableStateOf("") }
    var order by remember(showNew, orders) { mutableStateOf(orders.firstOrNull()) }
    var chooseOrder by remember { mutableStateOf(false) }
    checks.openCases.forEach { case ->
        Text(stringResource(strings.PayoutCaseOrder, case.orderId.toFaDigits()), fontWeight = FontWeight.Bold)
        Text(case.reason)
        TextButton(onClick = { showNew = false; closing = case.id }, enabled = !busy) {
            Text(stringResource(strings.PayoutCloseCase))
        }
    }
    if (orders.isNotEmpty()) TextButton(onClick = { closing = null; showNew = true }, enabled = !busy) {
        Text(stringResource(strings.PayoutOpenCase))
    }
    if (showNew) Box {
        TextButton(onClick = { chooseOrder = true }, enabled = !busy && orders.size > 1) {
            order?.let { Text(stringResource(strings.PayoutCaseOrder, it.toFaDigits())) }
        }
        DropdownMenu(expanded = chooseOrder, onDismissRequest = { chooseOrder = false }) {
            orders.forEach { id ->
                DropdownMenuItem(text = { Text(stringResource(strings.PayoutCaseOrder, id.toFaDigits())) },
                    onClick = { order = id; chooseOrder = false })
            }
        }
    }
    if (showNew || closing != null) {
        val label = if (showNew) strings.PayoutCaseReason else strings.PayoutCaseResolution
        OutlinedTextField(note, { note = it.take(500) }, Modifier.fillMaxWidth(), enabled = !busy,
            label = { Text(stringResource(label)) })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showNew = false; closing = null }, enabled = !busy) {
                Text(stringResource(strings.Cancel))
            }
            TextButton(onClick = {
                val action = if (showNew) AdminWithdrawalAction.OpenCase(requireNotNull(order), note.trim())
                else AdminWithdrawalAction.CloseCase(requireNotNull(closing), note.trim())
                onAction(action)
            }, enabled = !busy && note.isNotBlank() && (!showNew || order != null)) {
                Text(stringResource(strings.Confirm))
            }
        }
    }
}
