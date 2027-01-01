package com.kazemieh.auth.component


import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kazemieh.designsystem.ActionButton

@Composable
fun AuthButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    ActionButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(text) }
}
