package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.SelectField
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.component.CustomTextField
import com.kazemieh.designsystem.component.PrimaryButton
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.designsystem.Resources
import androidx.compose.foundation.layout.size
import com.kazemieh.designsystem.AppTheme

/**
 * فرمِ «درخواستِ فروشندگی» · نام، راسته، محل، دسته، طبقه، نوع (خرید آنلاین/فقط حضوری)،
 * تلفن، دربارهٔ فروشگاه، چت و پیشنهادِ قیمت. ثبت → PENDING تا تأییدِ ادمین.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BecomeVendorScreen(
    navigateBack: () -> Unit,
    viewModel: BecomeVendorViewModel = koinViewModel(),
    openVendor: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(text = stringResource(Resources.String.BvTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack))
                    }
                },
            )
        },
    ) { padding ->
        if (state.progress != null || state.loadingProgress) {
            SellerApplicationPanel(state, viewModel, Modifier.fillMaxSize().padding(padding), openVendor)
            return@Scaffold
        }

        if (state.submitted) {
            SubmittedContent(modifier = Modifier.fillMaxSize().padding(padding), onDone = navigateBack)
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            SellerApplicationSelector(state, viewModel)
            Text(
                text = stringResource(Resources.String.BvIntro),
                fontSize = FontSize.SMALL,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            if (state.correctionId == null) {
                CustomTextField(
                    value = state.name,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnName(it)) },
                    placeholder = stringResource(Resources.String.BvShopNameReq),
                )
                Spacer(Modifier.height(12.dp))

                CustomTextField(
                    value = state.address,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnAddress(it)) },
                    placeholder = stringResource(Resources.String.StoreApplicationAddress),
                )
                Spacer(Modifier.height(12.dp))
                SelectField(
                    label = stringResource(Resources.String.BvRastehReq).removeSuffix("*").trim(),
                    selected = state.selectedRasteh,
                    options = state.rastehs,
                    optionLabel = { it.label },
                    onSelect = { viewModel.handleIntent(BecomeVendorIntent.OnRasteh(it)) },
                )
                Spacer(Modifier.height(12.dp))

                SelectField(
                    label = stringResource(if (state.isLocationsLoading) Resources.String.BvLocationsLoading else Resources.String.BvLocationReq).removeSuffix("*").trim(),
                    selected = state.selectedLocation,
                    options = state.locations,
                    optionLabel = { it.name },
                    enabled = state.selectedRasteh != null && !state.isLocationsLoading,
                    onSelect = { viewModel.handleIntent(BecomeVendorIntent.OnLocation(it)) },
                )
                Spacer(Modifier.height(12.dp))

                CustomTextField(
                    value = state.category,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnCategory(it)) },
                    placeholder = stringResource(Resources.String.BvCategoryOpt),
                )
                Spacer(Modifier.height(12.dp))

                CustomTextField(
                    value = state.floor,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnFloor(it)) },
                    placeholder = stringResource(Resources.String.BvFloorOpt),
                )
                Spacer(Modifier.height(16.dp))

                Text(text = stringResource(Resources.String.BvShopType), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = state.type == "BUYABLE",
                        onClick = { viewModel.handleIntent(BecomeVendorIntent.OnType("BUYABLE")) },
                        label = { Text(stringResource(Resources.String.BvBuyable)) },
                    )
                    FilterChip(
                        selected = state.type == "VISIT_ONLY",
                        onClick = { viewModel.handleIntent(BecomeVendorIntent.OnType("VISIT_ONLY")) },
                        label = { Text(stringResource(Resources.String.BvVisitOnly)) },
                    )
                }
                Spacer(Modifier.height(16.dp))

                CustomTextField(
                    value = state.phone,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnPhone(it)) },
                    placeholder = stringResource(Resources.String.BvPhoneOpt),
                )
                Spacer(Modifier.height(12.dp))

                CustomTextField(
                    value = state.about,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnAbout(it)) },
                    placeholder = stringResource(Resources.String.BvAboutOpt),
                    expanded = true,
                )
                Spacer(Modifier.height(16.dp))

                ToggleRow(
                    title = stringResource(Resources.String.BvInAppChat),
                    checked = state.hasChat,
                    onCheckedChange = { viewModel.handleIntent(BecomeVendorIntent.OnHasChat(it)) },
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = stringResource(Resources.String.BvAcceptsOffers),
                    checked = state.acceptsOffers,
                    onCheckedChange = { viewModel.handleIntent(BecomeVendorIntent.OnAcceptsOffers(it)) },
                )

                Spacer(Modifier.height(16.dp))
                Text(stringResource(Resources.String.ApplicationFields), style = MaterialTheme.typography.bodySmall)
            } else {
                Text(state.name, style = MaterialTheme.typography.titleMedium)
                Text(state.address)
            }
            if (state.correctionId == null) {
                Text(stringResource(Resources.String.VendorDocuments), style = MaterialTheme.typography.titleMedium)
                ListingPicker(state.documentPhoto, enabled = !state.isSubmitting, select = viewModel::selectDocument)
                if (state.documentPhoto != null) {
                    if (state.name.isBlank() || state.address.isBlank()) {
                        Text(stringResource(Resources.String.VendorDocumentReady))
                    }
                    androidx.compose.material3.TextButton(onClick = viewModel::uploadDocument,
                        enabled = state.name.isNotBlank() && state.address.isNotBlank() && !state.isSubmitting) {
                        Text(stringResource(Resources.String.VendorDocumentUpload))
                    }
                }
                ToggleRow(stringResource(Resources.String.StoreApplicationConsent), state.consent) {
                    viewModel.handleIntent(BecomeVendorIntent.OnConsent(it))
                }
            } else {
                CustomTextField(
                    value = state.explanation,
                    onValueChange = { viewModel.handleIntent(BecomeVendorIntent.OnExplanation(it)) },
                    placeholder = stringResource(Resources.String.AppealBody), expanded = true,
                )
            }

            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                Text(text = state.error!!, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = stringResource(when { state.isSubmitting -> Resources.String.BvSubmitting; state.correctionId != null -> Resources.String.RequestReview; else -> Resources.String.BvSubmit }),
                enabled = state.canSubmit,
                onClick = { if (state.documentPhoto != null) viewModel.submitWithDocument() else viewModel.handleIntent(BecomeVendorIntent.Submit) },
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, modifier = Modifier.weight(1f), fontSize = FontSize.REGULAR, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SubmittedContent(modifier: Modifier, onDone: () -> Unit) {
    Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(painterResource(Resources.Icon.Checkmark), contentDescription = null, tint = AppTheme.colors.ok, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Resources.String.BvSubmittedTitle),
                fontSize = FontSize.MEDIUM,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Resources.String.BvSubmittedBody),
                fontSize = FontSize.REGULAR,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            PrimaryButton(text = stringResource(Resources.String.LegacyBack), onClick = onDone)
        }
    }
}
