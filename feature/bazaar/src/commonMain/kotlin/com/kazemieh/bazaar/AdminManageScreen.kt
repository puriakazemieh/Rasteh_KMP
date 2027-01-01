package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.SegmentedControl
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
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.RastehNumberFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.windowSizeClass
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** پنلِ مدیریتِ ادمین: مدیریتِ راسته/محل + رسیدگی به گزارش‌ها. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminManageScreen(
    navigateBack: () -> Unit,
    viewModel: AdminManageViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val isExpanded = windowSizeClass().isExpanded
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    val tabs = listOf(Resources.String.AdminTabRastehLoc, Resources.String.AdminTabReports)
    val rastehCount = (state.rastehs as? AppResult.Success)?.data?.size
    val openReportCount = (state.reports as? AppResult.Success)?.data?.count { it.status == "OPEN" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.AdminManageTitle), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) } },
            )
        },
    ) { padding ->
        if (isExpanded) {
            MasterDetailLayout(
                modifier = Modifier.fillMaxSize().padding(padding),
                showDetailOnCompact = true,
                listPane = {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(Resources.String.AdminManageSectionsTitle),
                            fontSize = FontSize.REGULAR,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        tabs.forEachIndexed { i, titleRes ->
                            val sel = i == state.tab
                            val count = if (i == 0) rastehCount else openReportCount
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                    .clickable { viewModel.onTab(i) }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(titleRes),
                                    fontSize = FontSize.REGULAR,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                )
                                if (count != null) {
                                    RastehBadge(
                                        text = RastehNumberFormatter.toLocalizedDigits(count.toString()),
                                        style = if (i == 0) BadgeStyle.New else BadgeStyle.LastStock,
                                    )
                                }
                            }
                        }
                    }
                },
                detailPane = {
                    if (state.tab == 0) ManageTab(state, viewModel) else ReportsTab(state, viewModel)
                },
            )
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                AdminSections(state.tab, rastehCount, openReportCount, viewModel::onTab)
                if (state.tab == 0) ManageTab(state, viewModel) else ReportsTab(state, viewModel)
            }
        }
    }
}

@Composable
internal fun ManageTab(state: AdminManageState, viewModel: AdminManageViewModel, initial: com.kazemieh.domain.marketplace.Rasteh? = null) {
    var editing by rememberSaveable(state.marketSaved) { mutableStateOf(initial?.id) }
    var rastehLabel by rememberSaveable(state.marketSaved) { mutableStateOf(initial?.label.orEmpty()) }
    var locName by rememberSaveable(state.locationSaved) { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (editing != null) TextButton(enabled = !state.busy, onClick = { editing = null; rastehLabel = "" }) { Text(stringResource(Resources.String.Cancel)) }
        Text(stringResource(if (editing == null) Resources.String.AdminAddRasteh else Resources.String.Edit), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(enabled = !state.busy, value = rastehLabel, onValueChange = { rastehLabel = it }, modifier = Modifier.weight(1f), placeholder = { Text(stringResource(Resources.String.AdminRastehName)) }, singleLine = true)
            ActionButton(onClick = { viewModel.saveMarket(editing, rastehLabel) }, enabled = !state.busy && rastehLabel.isNotBlank()) { Text(stringResource(if (editing == null) Resources.String.VendorAdd else Resources.String.AdmSave)) }
        }

        Text(stringResource(Resources.String.AdminAddLocation), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        var selectedCity by rememberSaveable { mutableStateOf<Long?>(null) }
        val cityId = state.cities.firstOrNull { it.id == selectedCity }?.id ?: state.cities.singleOrNull()?.id
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.cities, key = { it.id }) { city ->
                FilterChip(selected = cityId == city.id, onClick = { selectedCity = city.id }, label = { Text(city.name) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(enabled = !state.busy, value = locName, onValueChange = { locName = it }, modifier = Modifier.weight(1f), placeholder = { Text(stringResource(Resources.String.AdminLocationName)) }, singleLine = true)
            ActionButton(onClick = { cityId?.let { viewModel.createLocation(it, locName, "PASSAGE") } }, enabled = !state.busy && cityId != null && locName.isNotBlank()) { Text(stringResource(Resources.String.VendorAdd)) }
        }

        Spacer(Modifier.height(4.dp))
        Text(stringResource(Resources.String.AdminExistingRastehs), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        when (val r = state.rastehs) {
            is AppResult.Loading -> Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { CircularProgressIndicator() }
            is AppResult.Error -> StatusMessage(stringResource(Resources.String.VendorError), viewModel::loadRefs)
            is AppResult.Success -> r.data.forEach { rasteh ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
                    TextButton(enabled = !state.busy, onClick = { editing = rasteh.id; rastehLabel = rasteh.label }) {
                        Text(stringResource(Resources.String.Edit))
                    }
                    Text(rasteh.label, fontSize = FontSize.REGULAR, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun ReportsTab(state: AdminManageState, viewModel: AdminManageViewModel) {
    ReportList(state, viewModel::loadReports, viewModel::resolveReport)
}

@Composable
internal fun ReportList(state: AdminManageState, onRetry: () -> Unit, onDecision: (Long, String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    val report = (state.reports as? AppResult.Success)?.data?.firstOrNull { it.id == selected }
    if (report != null) {
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(stringResource(Resources.String.AdminTabReports) + " " + RastehNumberFormatter.toLocalizedDigits(report.id.toString())) },
            text = {
                ReportDetails(report)
            },
            confirmButton = {
                if (report.status == "OPEN") {
                    TextButton(enabled = !state.busy, onClick = { selected = null; onDecision(report.id, "RESOLVED") }) {
                        Text(stringResource(Resources.String.AdminResolved))
                    }
                }
            },
            dismissButton = {
                if (report.status == "OPEN") {
                    TextButton(enabled = !state.busy, onClick = { selected = null; onDecision(report.id, "DISMISSED") }) {
                        Text(stringResource(Resources.String.AdminDismiss))
                    }
                } else TextButton(onClick = { selected = null }) { Text(stringResource(Resources.String.LegacyBack)) }
            },
        )
    }
    when (val r = state.reports) {
        is AppResult.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is AppResult.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { StatusMessage(stringResource(Resources.String.VendorError), onRetry) }
        is AppResult.Success -> {
            if (r.data.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text(stringResource(Resources.String.AdminNoReports), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
            else LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppTheme.colors.palette.action).padding(18.dp)) {
                        Text(stringResource(Resources.String.MoreAdminOpenReports), color = AppTheme.colors.palette.onAction)
                        Text(
                            RastehNumberFormatter.toLocalizedDigits(r.data.count { it.status == "OPEN" }.toString()),
                            style = MaterialTheme.typography.titleLarge,
                            color = AppTheme.colors.palette.onAction,
                        )
                    }
                }
                items(r.data, key = { it.id }) { entry ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AppTheme.colors.palette.metric)
                        .clickable { selected = entry.id }.padding(14.dp)) {
                        val target = when (entry.targetType) {
                            "SHOP" -> stringResource(Resources.String.AdminTargetShop)
                            "PRODUCT" -> stringResource(Resources.String.AdminTargetProduct)
                            else -> entry.targetType
                        }
                        Text(stringResource(Resources.String.AdminReportRowFormat, target,
                            RastehNumberFormatter.toLocalizedDigits(entry.targetId.toString()), reportLabel(entry.status)),
                            style = MaterialTheme.typography.titleSmall)
                        entry.reason?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.palette.muted) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminSections(tab: Int, markets: Int?, reports: Int?, onTab: (Int) -> Unit) {
    val labels = listOf(Resources.String.AdminTabRastehLoc, Resources.String.AdminTabReports)
    SegmentedControl(
        options = labels.indices.toList(),
        selected = tab,
        label = { index ->
            val count = if (index == 0) markets else reports
            stringResource(labels[index]) + (count?.let { "  " + RastehNumberFormatter.toLocalizedDigits(it.toString()) } ?: "")
        },
        onSelect = onTab,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
    )
}

@Composable
private fun reportLabel(status: String) = when (status) {
    "OPEN" -> stringResource(Resources.String.ReportOpen)
    "RESOLVED" -> stringResource(Resources.String.ReportResolved)
    "DISMISSED" -> stringResource(Resources.String.ReportDismissed)
    else -> status
}

@Composable
internal fun ReportDetails(report: com.kazemieh.domain.marketplace.Report) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Resources.String.AdminReportRowFormat, report.targetType, RastehNumberFormatter.toLocalizedDigits(report.targetId.toString()), reportLabel(report.status)))
        report.reason?.let { Text(it) }
        report.createdAt?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
