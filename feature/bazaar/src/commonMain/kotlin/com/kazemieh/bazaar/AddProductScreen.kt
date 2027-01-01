package com.kazemieh.bazaar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * صفحهٔ «افزودن محصول جدید» (addProduct) — مطابقِ بستهٔ طراحیِ Unified App:
 * ردیفِ عکس‌ها، نام، قیمت/دسته، وضعیت (نو/کارکرده)، موجودی/تخفیف، توضیحات، ثبت.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(
    navigateBack: () -> Unit,
    viewModel: AddProductViewModel = koinViewModel(),
    preferredShop: Long? = null,
) {
    val state by viewModel.state.collectAsState()
    val colors = AppTheme.colors
    androidx.compose.runtime.LaunchedEffect(preferredShop) { preferredShop?.let(viewModel::preferShop) }
    var discard by rememberSaveable { mutableStateOf(false) }
    if (discard) androidx.compose.material3.AlertDialog(
        onDismissRequest = { discard = false },
        title = { Text(stringResource(Resources.String.VendorDiscardDraft)) },
        text = { Text(stringResource(Resources.String.VendorDiscardDraftConfirm)) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { viewModel.discard(); discard = false }) {
                Text(stringResource(Resources.String.VendorDiscardDraft))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { discard = false }) { Text(stringResource(Resources.String.Cancel)) }
        },
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Resources.String.ApTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) } },
            )
        },
        bottomBar = {
            if (!state.added) {
                Box(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 18.dp, vertical = 12.dp)) {
                    val enabled = viewModel.canSubmit
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (enabled) colors.palette.action else colors.onSurfaceVariant.copy(alpha = 0.4f))
                            .clickable(enabled = enabled) { viewModel.submit() }.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.submitting) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = colors.palette.onAction)
                        else Text(stringResource(Resources.String.ApSubmit), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = colors.palette.onAction)
                    }
                }
            }
        },
    ) { padding ->
        if (state.added) {
            SuccessView(modifier = Modifier.fillMaxSize().padding(padding), onList = { viewModel.reset(); navigateBack() })
            return@Scaffold
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.shops.isNotEmpty()) {
                com.kazemieh.bazaar.component.SelectField(
                    stringResource(Resources.String.ChooseOwnShop), state.shops.firstOrNull { it.id == state.shopId },
                    state.shops, { it.name }, { viewModel.selectShop(it.id) }, enabled = state.requestId == null,
                )
            }
            ListingPicker(state.photo, enabled = state.requestId == null, select = viewModel::photo)
            if (state.requestId != null && !state.submitting) {
                Text(stringResource(Resources.String.VendorDraftPending), color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.material3.TextButton(onClick = { discard = true }) {
                    Text(stringResource(Resources.String.VendorDiscardDraft))
                }
            }
            if (state.storageFailed) {
                Text(stringResource(Resources.String.VendorDraftStorageFailed), color = MaterialTheme.colorScheme.error)
            }

            FieldLabel(stringResource(Resources.String.VendorProductName))
            FormField(state.title, viewModel::onTitle, stringResource(Resources.String.ApNamePlaceholder))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldLabel(stringResource(Resources.String.VendorPriceInput))
                    FormField(state.price, viewModel::onPrice, stringResource(Resources.String.ApPriceSample), KeyboardType.Number)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldLabel(stringResource(Resources.String.ApCategory))
                    FormField(state.category, viewModel::onCategory, stringResource(Resources.String.ApCategorySample))
                }
            }

            FieldLabel(stringResource(Resources.String.ApConditionLabel))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConditionChip(stringResource(Resources.String.VendorConditionNew), state.condition == "NEW") { viewModel.onCondition("NEW") }
                ConditionChip(stringResource(Resources.String.VendorConditionUsed), state.condition == "USED") { viewModel.onCondition("USED") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldLabel(stringResource(Resources.String.ApStockQty))
                    FormField(state.stock, viewModel::onStock, stringResource(Resources.String.ApStockSample), KeyboardType.Number)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldLabel(stringResource(Resources.String.ApDiscountPct))
                    FormField(state.discount, viewModel::onDiscount, stringResource(Resources.String.ApZeroSample), KeyboardType.Number)
                }
            }

            FieldLabel(stringResource(Resources.String.ApDescription))
            FormField(state.description, viewModel::onDescription, stringResource(Resources.String.ApDescriptionHint), singleLine = false, minHeight = 74.dp)

            if (state.shopBuyable) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.accentSoft).padding(9.dp)) {
                    Text(stringResource(Resources.String.ApBuyableNotice), fontSize = FontSize.EXTRA_SMALL, color = colors.primary)
                }
            }
            state.error?.let { Text(it, fontSize = FontSize.SMALL, color = colors.sale) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = FontSize.SMALL, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.onSurface)
}

@Composable
private fun FormField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minHeight: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val colors = AppTheme.colors
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().then(if (minHeight > 0.dp) Modifier.height(minHeight) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .border(BorderStroke(1.5.dp, colors.line), RoundedCornerShape(10.dp)),
        placeholder = { Text(placeholder, fontSize = FontSize.SMALL, color = colors.onSurfaceVariant) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = FontSize.REGULAR),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ConditionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.accentSoft else colors.surface)
            .border(BorderStroke(1.5.dp, if (selected) colors.primary else colors.line), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = if (selected) colors.primary else colors.onSurfaceVariant)
    }
}

@Composable
private fun SuccessView(modifier: Modifier, onList: () -> Unit) {
    val colors = AppTheme.colors
    Column(modifier = modifier.padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(colors.ok.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Check, contentDescription = null, tint = colors.ok, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(stringResource(Resources.String.ApSuccessTitle), fontSize = FontSize.MEDIUM, fontWeight = FontWeight.ExtraBold, color = colors.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(Resources.String.ApSuccessBody), fontSize = FontSize.SMALL, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(colors.palette.action).clickable(onClick = onList).padding(horizontal = 22.dp, vertical = 11.dp),
        ) { Text(stringResource(Resources.String.ApViewList), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = colors.palette.onAction) }
    }
}
