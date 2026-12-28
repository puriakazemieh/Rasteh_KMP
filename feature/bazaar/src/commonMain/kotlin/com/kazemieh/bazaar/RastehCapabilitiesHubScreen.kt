package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.component.RastehFilterChip
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class RastehJourneyGroup(val labelRes: StringResource) {
    ALL(Resources.String.CapHubGroupAll),
    BUY_PRICE(Resources.String.CapHubGroupBuyPrice),
    BAZAAR_VISIT(Resources.String.CapHubGroupBazaarVisit),
    TRUST_CHAT(Resources.String.CapHubGroupTrustChat),
    MERCHANT_LOCAL(Resources.String.CapHubGroupMerchantLocal),
}

data class RastehCapabilityEntry(
    val phaseKey: String,
    val titleRes: StringResource,
    val subtitleRes: StringResource,
    val group: RastehJourneyGroup,
    val gatedByPartner: Boolean = false,
)

val RASTEH_CAPABILITIES_CATALOG: List<RastehCapabilityEntry> = listOf(
    RastehCapabilityEntry("13A", Resources.String.CapHub13ATitle, Resources.String.CapHub13ASubtitle, RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13B", Resources.String.CapHub13BTitle, Resources.String.CapHub13BSubtitle, RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13K", Resources.String.CapHub13KTitle, Resources.String.CapHub13KSubtitle, RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13Q", Resources.String.CapHub13QTitle, Resources.String.CapHub13QSubtitle, RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13R", Resources.String.CapHub13RTitle, Resources.String.CapHub13RSubtitle, RastehJourneyGroup.BUY_PRICE),
    RastehCapabilityEntry("13C", Resources.String.CapHub13CTitle, Resources.String.CapHub13CSubtitle, RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13D", Resources.String.CapHub13DTitle, Resources.String.CapHub13DSubtitle, RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13M", Resources.String.CapHub13MTitle, Resources.String.CapHub13MSubtitle, RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13N", Resources.String.CapHub13NTitle, Resources.String.CapHub13NSubtitle, RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13V", Resources.String.CapHub13VTitle, Resources.String.CapHub13VSubtitle, RastehJourneyGroup.BAZAAR_VISIT),
    RastehCapabilityEntry("13F", Resources.String.CapHub13FTitle, Resources.String.CapHub13FSubtitle, RastehJourneyGroup.TRUST_CHAT, gatedByPartner = true),
    RastehCapabilityEntry("13H", Resources.String.CapHub13HTitle, Resources.String.CapHub13HSubtitle, RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13I", Resources.String.CapHub13ITitle, Resources.String.CapHub13ISubtitle, RastehJourneyGroup.TRUST_CHAT, gatedByPartner = true),
    RastehCapabilityEntry("13L", Resources.String.CapHub13LTitle, Resources.String.CapHub13LSubtitle, RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13O", Resources.String.CapHub13OTitle, Resources.String.CapHub13OSubtitle, RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13T", Resources.String.CapHub13TTitle, Resources.String.CapHub13TSubtitle, RastehJourneyGroup.TRUST_CHAT),
    RastehCapabilityEntry("13E", Resources.String.CapHub13ETitle, Resources.String.CapHub13ESubtitle, RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13G", Resources.String.CapHub13GTitle, Resources.String.CapHub13GSubtitle, RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13J", Resources.String.CapHub13JTitle, Resources.String.CapHub13JSubtitle, RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13P", Resources.String.CapHub13PTitle, Resources.String.CapHub13PSubtitle, RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13S", Resources.String.CapHub13STitle, Resources.String.CapHub13SSubtitle, RastehJourneyGroup.MERCHANT_LOCAL),
    RastehCapabilityEntry("13U", Resources.String.CapHub13UTitle, Resources.String.CapHub13USubtitle, RastehJourneyGroup.MERCHANT_LOCAL),
)

/**
 * Journey-grouped, responsive MasterDetailLayout hub replacing flat ungrouped feature tiles (Phase 11).
 * All user-facing copy is loaded from Compose Resources (fa/en).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RastehCapabilitiesHubScreen(
    onOpenCapability: (String) -> Boolean,
    navigateBack: () -> Unit = {},
    onOpenLegacyShortcuts: (() -> Unit)? = null,
) {
    var selectedGroup by remember { mutableStateOf(RastehJourneyGroup.ALL) }
    var selectedEntry by remember { mutableStateOf<RastehCapabilityEntry?>(RASTEH_CAPABILITIES_CATALOG.first()) }
    var showDetailOnCompact by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val pendingMessage = stringResource(Resources.String.CapHubRoutePending)

    val filtered = remember(selectedGroup) {
        if (selectedGroup == RastehJourneyGroup.ALL) {
            RASTEH_CAPABILITIES_CATALOG
        } else {
            RASTEH_CAPABILITIES_CATALOG.filter { it.group == selectedGroup }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(Resources.String.CapHubTitle),
                        fontSize = FontSize.EXTRA_REGULAR,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.rastehHeading(),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack, modifier = Modifier.minTouchTarget()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Resources.String.CapHubBack),
                        )
                    }
                },
            )
        },
    ) { padding ->
        MasterDetailLayout(
            modifier = Modifier.fillMaxSize().padding(padding),
            showDetailOnCompact = showDetailOnCompact,
            listPane = {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RastehJourneyGroup.entries, key = { it.name }) { group ->
                            RastehFilterChip(
                                text = stringResource(group.labelRes),
                                selected = selectedGroup == group,
                                onClick = { selectedGroup = group },
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filtered, key = { it.phaseKey }) { entry ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                onClick = {
                                    selectedEntry = entry
                                    showDetailOnCompact = true
                                },
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(entry.titleRes),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = FontSize.REGULAR,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        RastehBadge(
                                            text = if (entry.gatedByPartner) {
                                                stringResource(Resources.String.CapHubBadgePartner)
                                            } else {
                                                entry.phaseKey
                                            },
                                            style = if (entry.gatedByPartner) BadgeStyle.LastStock else BadgeStyle.InStock,
                                        )
                                    }
                                    Text(
                                        text = stringResource(entry.subtitleRes),
                                        fontSize = FontSize.SMALL,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        if (onOpenLegacyShortcuts != null) {
                            item(key = "legacy-link") {
                                TextButton(
                                    onClick = onOpenLegacyShortcuts,
                                    modifier = Modifier.fillMaxWidth().minTouchTarget(),
                                ) {
                                    Text(
                                        text = stringResource(Resources.String.CapHubLegacyListCta),
                                        fontSize = FontSize.SMALL,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            detailPane = {
                val current = selectedEntry ?: filtered.firstOrNull()
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showDetailOnCompact) {
                        TextButton(
                            onClick = { showDetailOnCompact = false },
                            modifier = Modifier.minTouchTarget(),
                        ) {
                            Text(stringResource(Resources.String.CapHubBackToList), fontSize = FontSize.SMALL)
                        }
                    }
                    if (current != null) {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(current.titleRes),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f).rastehHeading(),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    RastehBadge(stringResource(current.group.labelRes), BadgeStyle.Rating)
                                }
                                Text(stringResource(current.subtitleRes), fontSize = FontSize.REGULAR)
                                if (current.gatedByPartner) {
                                    RastehBadge(
                                        text = stringResource(Resources.String.CapHubPartnerGatedNotice),
                                        style = BadgeStyle.LastStock,
                                    )
                                }
                                Button(
                                    onClick = {
                                        val navigated = onOpenCapability(current.phaseKey)
                                        if (!navigated) {
                                            scope.launch { snackbarHostState.showSnackbar(pendingMessage) }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().minTouchTarget(),
                                ) {
                                    Text(
                                        text = stringResource(Resources.String.CapHubOpenCta, current.phaseKey),
                                        fontSize = FontSize.SMALL,
                                    )
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}
