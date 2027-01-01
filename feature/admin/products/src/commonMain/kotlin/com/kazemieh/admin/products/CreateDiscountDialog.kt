package com.kazemieh.admin.products

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.CustomTextField
import com.kazemieh.domain.admin.DiscountType
import com.kazemieh.domain.admin.CreateDiscountParam
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateDiscountDialog(
    discount: com.kazemieh.domain.admin.Discount? = null,
    onDismiss: () -> Unit,
    onConfirm: (CreateDiscountParam) -> Unit
) {
    var code by remember { mutableStateOf(discount?.code ?: "") }
    var type by remember { mutableStateOf(discount?.type ?: DiscountType.PERCENTAGE) }
    var value by remember { mutableStateOf(discount?.value?.toString() ?: "") }
    var maxDiscountAmount by remember { mutableStateOf(discount?.maxDiscountAmount?.toString() ?: "") }
    var minOrderAmount by remember { mutableStateOf(discount?.minOrderAmount?.toString() ?: "") }
    var usageLimit by remember { mutableStateOf(discount?.usageLimit?.toString() ?: "") }
    var isActive by remember { mutableStateOf(discount?.isActive ?: true) }
    var discoverable by remember { mutableStateOf(discount?.discoverable ?: false) }
    var start by remember { mutableStateOf(discount?.startDate?.take(10).orEmpty()) }
    var end by remember { mutableStateOf(discount?.endDate?.take(10).orEmpty()) }
    val originalStart = discount?.startDate
    val originalEnd = discount?.endDate
    val startsAt = originalStart?.takeIf { it.take(10) == start } ?: discountDate(start, false)
    val endsAt = originalEnd?.takeIf { it.take(10) == end } ?: discountDate(end, true)
    val datesValid = (start.isBlank() || startsAt != null) && (end.isBlank() || endsAt != null) &&
        (startsAt == null || endsAt == null || orderedDiscountDates(startsAt, endsAt))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(if (discount == null) Resources.String.CreateDiscount else Resources.String.AdmDiscEditTitle),
                    fontSize = FontSize.LARGE,
                    fontWeight = FontWeight.Bold
                )

                CustomTextField(
                    value = code,
                    onValueChange = { code = it },
                    placeholder = Resources.String.DiscountCodeLabel
                )

                Column {
                    Text(
                        text = stringResource(Resources.String.DiscountTypeLabel),
                        fontSize = FontSize.SMALL,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = type == DiscountType.PERCENTAGE,
                            onClick = { type = DiscountType.PERCENTAGE }
                        )
                        Text(stringResource(Resources.String.Percentage))
                        Spacer(modifier = Modifier.width(16.dp))
                        RadioButton(
                            selected = type == DiscountType.FIXED_AMOUNT,
                            onClick = { type = DiscountType.FIXED_AMOUNT }
                        )
                        Text(stringResource(Resources.String.FixedAmount))
                    }
                }

                CustomTextField(
                    value = value,
                    onValueChange = { value = it },
                    placeholder = Resources.String.DiscountValueLabel,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                if (type == DiscountType.PERCENTAGE) {
                    CustomTextField(
                        value = maxDiscountAmount,
                        onValueChange = { maxDiscountAmount = it },
                        placeholder = Resources.String.MaxDiscountAmountLabel,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                CustomTextField(
                    value = minOrderAmount,
                    onValueChange = { minOrderAmount = it },
                    placeholder = Resources.String.MinOrderAmountLabel,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                CustomTextField(
                    value = usageLimit,
                    onValueChange = { usageLimit = it },
                    placeholder = Resources.String.UsageLimitLabel,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                    Text(stringResource(Resources.String.IsActiveLabel))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = discoverable, onCheckedChange = { discoverable = it })
                    Text(stringResource(Resources.String.CustomerDiscountPublish))
                }
                OutlinedTextField(start, { start = it.take(10) }, Modifier.fillMaxWidth(), singleLine = true,
                    isError = start.isNotBlank() && startsAt == null, placeholder = { Text("YYYY-MM-DD") },
                    label = { Text(stringResource(Resources.String.StartDateLabel)) })
                OutlinedTextField(end, { end = it.take(10) }, Modifier.fillMaxWidth(), singleLine = true,
                    isError = !datesValid && end.isNotBlank(), placeholder = { Text("YYYY-MM-DD") },
                    label = { Text(stringResource(Resources.String.EndDateLabel)) })

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Resources.String.Cancel))
                    }
                    Button(
                        onClick = {
                            onConfirm(CreateDiscountParam(
                                code, type, value.toDoubleOrNull() ?: 0.0,
                                maxDiscountAmount.toDoubleOrNull(), minOrderAmount.toDoubleOrNull(),
                                startsAt, endsAt, usageLimit.toIntOrNull(), isActive, discoverable,
                            ))
                        },
                        enabled = code.isNotBlank() && value.toDoubleOrNull() != null && datesValid
                    ) {
                        Text(if (discount == null) stringResource(Resources.String.Create) else stringResource(Resources.String.Update))
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalTime::class)
private fun discountDate(value: String, end: Boolean): String? {
    val date = value.trim().map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    if (!date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) return null
    val timestamp = date + if (end) "T23:59:59Z" else "T00:00:00Z"
    return runCatching { Instant.parse(timestamp) }.getOrNull()?.let { timestamp }
}


@OptIn(ExperimentalTime::class)
private fun orderedDiscountDates(start: String, end: String): Boolean =
    runCatching { Instant.parse(start) <= Instant.parse(end) }.getOrDefault(false)
