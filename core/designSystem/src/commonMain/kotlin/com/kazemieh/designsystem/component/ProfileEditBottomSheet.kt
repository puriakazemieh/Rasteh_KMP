package com.kazemieh.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.imePadding
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditBottomSheet(
    initialFirstName: String,
    initialLastName: String,
    email: String,
    initialPhone: String,
    isSaving: Boolean,
    saveError: Any? = null,
    onDismiss: () -> Unit,
    onConfirm: (firstName: String, lastName: String, phone: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        ProfileEditContent(initialFirstName, initialLastName, email, initialPhone, isSaving, saveError, onDismiss, onConfirm)
    }
}

@Composable
fun ProfileEditContent(
    initialFirstName: String,
    initialLastName: String,
    email: String,
    initialPhone: String,
    isSaving: Boolean,
    saveError: Any? = null,
    onDismiss: () -> Unit,
    onConfirm: (firstName: String, lastName: String, phone: String) -> Unit
) {
    val colors = AppTheme.colors
    var firstName by rememberSaveable(initialFirstName) { mutableStateOf(initialFirstName) }
    var lastName by rememberSaveable(initialLastName) { mutableStateOf(initialLastName) }
    var phone by rememberSaveable(initialPhone) { mutableStateOf(initialPhone) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .imePadding()
            .verticalScroll(rememberScrollState()).padding(bottom = 24.dp)
    ) {
        Text(
            text = stringResource(Resources.String.ProfEditInfo),
            fontFamily = AppFont(),
            fontSize = FontSize.LARGE,
            fontWeight = FontWeight.ExtraBold,
            color = colors.onSurface
        )

        Spacer(modifier = Modifier.height(20.dp))

        FieldLabel(stringResource(Resources.String.ProfFirstName))
        CustomTextField(
            value = firstName,
            onValueChange = { firstName = it },
            placeholder = stringResource(Resources.String.ProfFirstName),
            enabled = !isSaving,
            error = firstName.trim().length !in 3..50,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        FieldLabel(stringResource(Resources.String.ProfLastName))
        CustomTextField(
            value = lastName,
            onValueChange = { lastName = it },
            placeholder = stringResource(Resources.String.ProfLastName),
            enabled = !isSaving,
            error = lastName.trim().length !in 3..50,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        FieldLabel(stringResource(Resources.String.ProfEmail))
        CustomTextField(
            value = email,
            onValueChange = {},
            placeholder = stringResource(Resources.String.ProfEmail),
            enabled = false,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        FieldLabel(stringResource(Resources.String.ProfPhone))
        CustomTextField(
            value = phone,
            onValueChange = { phone = it },
            placeholder = stringResource(Resources.String.ProfPhone),
            enabled = !isSaving,
            error = phone.trim().length !in 5..30,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        if (saveError != null) {
            Text(
                text = com.kazemieh.designsystem.util.anyToString(saveError),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = stringResource(if (isSaving) Resources.String.Saving else Resources.String.UpdateProfile),
            enabled = !isSaving && firstName.trim().length in 3..50 &&
                lastName.trim().length in 3..50 && phone.trim().length in 5..30,
            onClick = { onConfirm(firstName.trim(), lastName.trim(), phone.trim()) }
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            text = stringResource(Resources.String.Cancel),
            secondary = true,
            enabled = !isSaving,
            onClick = onDismiss
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        fontFamily = AppFont(),
        fontSize = FontSize.SMALL,
        fontWeight = FontWeight.SemiBold,
        color = AppTheme.colors.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}
