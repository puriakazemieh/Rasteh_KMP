package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.SelectField
import com.kazemieh.common.AppResult
import com.kazemieh.common.PersianNormalizer
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.authorization.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreAccessSheet(admin: Boolean, dismiss: () -> Unit) {
    val vm = koinViewModel<StoreAccessViewModel>()
    var ready by remember(admin) { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var managerQuery by rememberSaveable { mutableStateOf("") }
    var member by remember { mutableStateOf<StoreMember?>(null) }
    var review by remember { mutableStateOf<StoreApplication?>(null) }
    var documents by remember { mutableStateOf<StoreApplication?>(null) }
    var invite by remember { mutableStateOf(false) }
    LaunchedEffect(admin) { vm.start(admin); ready = true }
    LaunchedEffect(vm.revision) {
        member = null
        invite = false
        review = null
        documents = null
    }
    ModalBottomSheet(
        onDismissRequest = { if (!vm.busy) dismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !vm.busy }),
    ) {
        if (!ready) return@ModalBottomSheet
        val shop = vm.selected
        val showAccess = admin || shop != null
        LazyColumn(Modifier.fillMaxWidth().imePadding(), contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(if (admin) Resources.String.ShopAccess else Resources.String.ShopMembers),
                    style = MaterialTheme.typography.titleLarge)
            }
            if (admin && shop != null) item {
                TextButton(onClick = { vm.start(true) }, enabled = !vm.busy) { Text(stringResource(Resources.String.LegacyBack)) }
            }
            if (!admin || vm.allowed(Capability.SHOP_MEMBERSHIP_MANAGE)) {
                when (val shops = vm.shops) {
                    AppResult.Loading -> item { LinearProgressIndicator() }
                    is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.UnknownError)) { vm.start(admin) } }
                    is AppResult.Success -> item {
                        if (shops.data.isEmpty()) StatusMessage(stringResource(Resources.String.MyShopsEmpty))
                        else SelectField(
                            label = stringResource(Resources.String.ChooseOwnShop),
                            selected = shop, options = shops.data, optionLabel = { it.name },
                            enabled = !vm.busy, onSelect = { query = ""; vm.select(it) },
                        )
                    }
                }
            }
            if (!showAccess) return@LazyColumn
            when (val access = vm.access) {
                AppResult.Loading -> item { CircularProgressIndicator() }
                is AppResult.Error -> item {
                    StatusMessage(stringResource(Resources.String.UnknownError)) {
                        if (shop == null) vm.start(admin) else vm.select(shop)
                    }
                }
                is AppResult.Success -> {
                    if (access.data.capabilities.isEmpty()) item { StatusMessage(stringResource(Resources.String.AuthAdminDenied)) }
                    else item {
                        Text(stringResource(Resources.String.RoleGranted), style = MaterialTheme.typography.titleMedium)
                        Text(access.data.capabilities.joinToString(" · ") { it.name }, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (shop == null && vm.allowed(Capability.PLATFORM_ROLE_READ)) {
                item { Text(stringResource(Resources.String.PlatformManagers), style = MaterialTheme.typography.titleMedium) }
                when (val result = vm.platformManagers) {
                    AppResult.Loading -> item { CircularProgressIndicator() }
                    is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.UnknownError)) { vm.start(admin) } }
                    is AppResult.Success -> {
                        item {
                            OutlinedTextField(managerQuery, { managerQuery = it.take(80) }, Modifier.fillMaxWidth(),
                                singleLine = true, label = { Text(stringResource(Resources.String.PlatformManagerSearch)) })
                        }
                        val term = PersianNormalizer.normalize(managerQuery.trim())
                        val matching = result.data.filter {
                            PersianNormalizer.normalize(it.displayName).contains(term) ||
                                it.userId.toString().contains(term) || it.userId.toFaDigits().contains(term)
                        }
                        if (matching.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
                        items(matching, key = { it.id }) { PlatformManagerCard(it) }
                    }
                }
            }
            if (shop != null && vm.allowed(Capability.SHOP_MEMBERSHIP_MANAGE)) {
                when (val result = vm.members) {
                    AppResult.Loading -> item { CircularProgressIndicator() }
                    is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.UnknownError)) { vm.select(shop) } }
                    is AppResult.Success -> {
                        item {
                            ActionButton({ invite = true }, Modifier.fillMaxWidth(), !vm.busy) { Text(stringResource(Resources.String.InviteMember)) }
                            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                                label = { Text(stringResource(Resources.String.MemberSearch)) })
                        }
                        val list = result.data.filter {
                            it.userId.toString().contains(query.trim()) || it.userId.toFaDigits().contains(query.trim()) ||
                                it.role.contains(query.trim(), true)
                        }.sortedBy { it.status == "REVOKED" }
                        if (list.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
                        items(list, key = { it.id }) { row ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    MemberLabel(row)
                                    if (row.role != "OWNER" && row.status in listOf("ACTIVE", "INVITED")) {
                                        TextButton(onClick = { member = row }, enabled = !vm.busy) {
                                            Text(stringResource(Resources.String.AuthAdminRevoke), color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (shop == null && vm.allowed(Capability.SHOP_APPLICATION_REVIEW)) {
                item { Text(stringResource(Resources.String.ShopReviewTitle), style = MaterialTheme.typography.titleMedium) }
                when (val result = vm.applications) {
                    AppResult.Loading -> item { CircularProgressIndicator() }
                    is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.UnknownError)) { vm.start(admin) } }
                    is AppResult.Success -> {
                        if (result.data.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
                        items(result.data, key = { it.id }) { row ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(row.name, style = MaterialTheme.typography.titleMedium)
                                    row.address?.let { Text(it) }
                                    TextButton(onClick = { documents = row }) { Text(stringResource(Resources.String.VendorDocuments)) }
                                    if (row.status == "CLAIM_PENDING") {
                                        TextButton(onClick = { documents = row }) { Text(stringResource(Resources.String.VendorApplicationClaim)) }
                                    } else TextButton(onClick = { review = row }) { Text(stringResource(Resources.String.MoreAdminReview)) }
                                }
                            }
                        }
                    }
                }
            }
        }
        documents?.let { record -> ReviewSellerDocuments(vm, record) { documents = null } }
        if (invite || member != null || review != null) {
            StoreDecision(vm, member, review) { invite = false; member = null; review = null }
        }
    }
}

@Composable
private fun roleLabel(role: String): String = when (role) {
    "OWNER" -> stringResource(Resources.String.MemberAccessOwner)
    "MANAGER" -> stringResource(Resources.String.MemberAccessManager)
    "ORDER_OPERATOR" -> stringResource(Resources.String.MemberAccessOrders)
    "SUPPORT" -> stringResource(Resources.String.MemberAccessSupport)
    "CATALOG_EDITOR" -> stringResource(Resources.String.MemberAccessEditor)
    else -> role
}

@Composable
internal fun MemberLabel(member: StoreMember) {
    Text(stringResource(Resources.String.MemberIdentifier) + " " + member.userId.toFaDigits())
    Text(roleLabel(member.role) + " · " + when (member.status) {
        "ACTIVE" -> stringResource(Resources.String.MemberActive)
        "REVOKED" -> stringResource(Resources.String.MemberRevoked)
        "INVITED" -> stringResource(Resources.String.MemberInvited)
        else -> member.status
    })
}

@Composable
private fun StoreDecision(vm: StoreAccessViewModel, member: StoreMember?, record: StoreApplication?, close: () -> Unit) {
    var value by rememberSaveable { mutableStateOf("") }
    var role by remember { mutableStateOf(InviteRole.SUPPORT) }
    var decision by remember { mutableStateOf<ApplicationDecision?>(null) }
    val roles = InviteRole.entries.associateWith { roleLabel(it.name) }
    val actions = mapOf(
        ApplicationDecision.NEEDS_CHANGES to stringResource(Resources.String.ShopNeedsCorrection),
        ApplicationDecision.REJECTED to stringResource(Resources.String.AuthAdminReject),
        ApplicationDecision.APPROVED to stringResource(Resources.String.AdminShopsApprove),
    )
    val canSubmit = when {
        member != null -> true
        record != null -> decision != null && (value.isNotBlank() || decision == ApplicationDecision.APPROVED)
        else -> value.positiveNumber() != null
    }
    AlertDialog(
        onDismissRequest = { if (!vm.busy) close() },
        title = { Text(record?.name ?: vm.selected?.name.orEmpty()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    member != null -> MemberLabel(member)
                    record != null -> {
                        record.address?.let { Text(it) }
                        record.appeal?.let { Text(it) }
                        SelectField(stringResource(Resources.String.MoreAdminReview), decision,
                            ApplicationDecision.entries, { actions.getValue(it) }, { decision = it }, enabled = !vm.busy)
                        if (decision == ApplicationDecision.APPROVED) Text(stringResource(Resources.String.ClaimPending))
                        OutlinedTextField(value, { value = it }, enabled = !vm.busy,
                            label = { Text(stringResource(Resources.String.ShopReviewReason)) })
                    }
                    else -> {
                        OutlinedTextField(value, { value = it }, enabled = !vm.busy, singleLine = true,
                            label = { Text(stringResource(Resources.String.MemberIdentifier)) })
                        SelectField(stringResource(Resources.String.InviteMember), role,
                            InviteRole.entries, { roles.getValue(it) }, { role = it }, enabled = !vm.busy)
                    }
                }
                if (vm.failed) Text(stringResource(Resources.String.VmActionFailed), color = MaterialTheme.colorScheme.error)
                if (vm.busy) LinearProgressIndicator()
            }
        },
        confirmButton = {
            TextButton(enabled = canSubmit && !vm.busy, onClick = {
                when {
                    member != null -> vm.revoke(member)
                    record != null -> decision?.let { vm.review(record, it, value) }
                    else -> value.positiveNumber()?.let { vm.invite(it, role) }
                }
            }) {
                Text(stringResource(when {
                    member != null -> Resources.String.AuthAdminRevoke
                    record != null -> Resources.String.Confirm
                    else -> Resources.String.InviteMember
                }))
            }
        },
        dismissButton = { TextButton(onClick = close, enabled = !vm.busy) { Text(stringResource(Resources.String.Cancel)) } }
    )
}


@Composable
internal fun PlatformManagerCard(manager: PlatformManager) {
    val user = stringResource(Resources.String.UserIdLabelFormat, manager.userId.toFaDigits())
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(manager.displayName.ifBlank { user }, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(if (manager.role == "SUPERADMIN") Resources.String.PlatformSuperAdministrator
                else Resources.String.PlatformAdministrator), style = MaterialTheme.typography.bodyMedium)
            Text(listOfNotNull(user.takeIf { manager.displayName.isNotBlank() },
                numericRun(manager.grantedAt.take(10))).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }
}
