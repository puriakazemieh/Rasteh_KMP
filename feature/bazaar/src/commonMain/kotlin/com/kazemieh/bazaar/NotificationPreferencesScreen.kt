package com.kazemieh.bazaar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class NotificationChannelOption(val key: String, val labelRes: StringResource) {
    IN_APP("IN_APP", Resources.String.CapNotifInApp),
    SMS("SMS", Resources.String.CapNotifSms),
    PUSH("PUSH", Resources.String.CapNotifPush),
    EMAIL("EMAIL", Resources.String.CapNotifEmail),
}

/**
 * Accessible notification preferences screen (48dp touch targets + heading semantics).
 * Mandatory transactional notifications are always delivered regardless of opt-out.
 */
@Composable
fun NotificationPreferencesScreen(
    preferences: Map<NotificationChannelOption, Boolean>,
    onToggle: (NotificationChannelOption, Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Resources.String.CapNotifPrefsTitle),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.rastehHeading(),
        )
        Text(
            text = stringResource(Resources.String.CapNotifPrefsMandatoryHint),
            fontSize = FontSize.SMALL,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        NotificationChannelOption.entries.forEach { channel ->
            val enabled = preferences[channel] ?: true
            Row(
                modifier = Modifier.fillMaxWidth().minTouchTarget().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = stringResource(channel.labelRes), fontSize = FontSize.REGULAR)
                Switch(
                    checked = enabled,
                    onCheckedChange = { onToggle(channel, it) },
                )
            }
        }
    }
}
