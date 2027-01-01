package com.kazemieh.settings

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.SignOutConfirmation
import org.jetbrains.compose.resources.DrawableResource
import org.koin.compose.koinInject
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import com.kazemieh.designsystem.SegmentedControl
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppLanguage
import com.kazemieh.common.AppThemeMode
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Radius
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    loggedIn: Boolean,
    openAccount: () -> Unit,
    notifications: () -> Unit,
    support: () -> Unit,
    signedOut: () -> Unit,
    connectedDevices: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    navigateBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val profile = koinInject<com.kazemieh.domain.profile.GetProfileUseCase>()
    val signOut = koinInject<com.kazemieh.domain.auth.SignOutUseCase>()
    val scope = rememberCoroutineScope()
    var account by remember(loggedIn) { mutableStateOf(SettingsAccount(loggedIn)) }
    LaunchedEffect(loggedIn) {
        if (loggedIn) (profile() as? AppResult.Success)?.data?.let { p ->
            val name = p.fullName?.takeIf { it.isNotBlank() } ?: listOfNotNull(p.firstName, p.lastName).joinToString(" ")
            account = account.copy(name = name, phone = p.mobile ?: p.phone.orEmpty())
        }
    }
    SettingsContent(navigateBack, state, viewModel::handleIntent, account, openAccount, notifications, support, connectedDevices) {
        if (!account.busy && loggedIn) {
            account = account.copy(busy = true, failed = false)
            scope.launch {
                if (signOut() is AppResult.Success) signedOut()
                else account = account.copy(busy = false, failed = true)
            }
        }
    }
}

data class SettingsAccount(
    val loggedIn: Boolean, val name: String = "", val phone: String = "",
    val busy: Boolean = false, val failed: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    navigateBack: () -> Unit,
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    account: SettingsAccount,
    openAccount: () -> Unit,
    notifications: () -> Unit,
    support: () -> Unit,
    connectedDevices: (() -> Unit)? = null,
    signOut: () -> Unit,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var confirm by remember(account.loggedIn) { mutableStateOf(false) }
    if (confirm) SignOutConfirmation({ confirm = false }, signOut)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (account.loggedIn) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    if (account.failed) Text(stringResource(Resources.String.UnknownError), color = MaterialTheme.colorScheme.error)
                    ActionButton({ confirm = true }, Modifier.widthIn(max = 564.dp).fillMaxWidth(), !account.busy) {
                        Text(stringResource(Resources.String.MoreLogout))
                    }
                }
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Resources.String.Settings),
                        fontFamily = AppFont(),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(
                            modifier = Modifier.graphicsLayer { rotationY = if (isRtl) 180f else 0f },
                            painter = painterResource(Resources.Icon.BackArrow),
                            contentDescription = stringResource(Resources.String.BackDesc),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            SettingsLink(account.name.ifBlank {
                stringResource(if (account.loggedIn) Resources.String.MyProfile else Resources.String.Login)
            }, Resources.Icon.Person, openAccount, account.phone, highlighted = true)
            Spacer(Modifier.height(8.dp))
            SegmentedControl(
                options = AppThemeMode.entries,
                selected = state.themeMode,
                label = { stringResource(it.toResource()) },
                onSelect = { onIntent(SettingsIntent.SelectThemeMode(it)) },
                filled = true,
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Resources.String.MoreAccountSettings), style = MaterialTheme.typography.titleMedium)
            if (account.loggedIn) {
                SettingsLink(stringResource(Resources.String.ProfTabInfo), Resources.Icon.Person, openAccount,
                    stringResource(Resources.String.UpdateProfile))
                SettingsLink(stringResource(Resources.String.NotifTitle), null, notifications,
                    vector = Icons.Outlined.Notifications)
                connectedDevices?.let {
                    SettingsLink(stringResource(Resources.String.ConnectedDevices), Resources.Icon.Person, it)
                }
            }
            var languageOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            SettingsLink(stringResource(Resources.String.Language), null, { languageOpen = !languageOpen },
                state.language.label, vector = Icons.Outlined.Language)
            if (languageOpen) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(Radius.md)
                ) {
                    Column {
                        AppLanguage.entries.forEachIndexed { index, language ->
                            SettingsItem(
                                label = language.label,
                                isSelected = state.language == language,
                                onSelect = {
                                    languageOpen = false
                                    onIntent(SettingsIntent.SelectLanguage(language))
                                }
                            )
                            if (index < AppLanguage.entries.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }

            }
            SettingsLink(stringResource(Resources.String.MoreSupport), null, support,
                installedVersion()?.let { "Rasteh · $it" }.orEmpty(), vector = Icons.Outlined.HelpOutline)
        }
    }
}

fun AppThemeMode.toResource(): StringResource {
    return when (this) {
        AppThemeMode.LIGHT -> Resources.String.Light
        AppThemeMode.DARK -> Resources.String.Dark
        AppThemeMode.SYSTEM -> Resources.String.SystemDefault
    }
}

@Composable
fun SettingsItem(
    label: String,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 14.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onSelect
        )
        Text(
            text = label,
            modifier = Modifier.padding(start = 12.dp),
            fontFamily = AppFont(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@Composable
private fun SettingsLink(title: String, icon: DrawableResource?, open: () -> Unit, subtitle: String = "", highlighted: Boolean = false, vector: ImageVector? = null) {
    val isRtlDirection = LocalLayoutDirection.current == LayoutDirection.Rtl
    val palette = AppTheme.colors.palette
    Row(Modifier.fillMaxWidth().background(if (highlighted) palette.light else palette.canvas, RoundedCornerShape(16.dp))
        .clickable(onClick = open).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val badge = Modifier.size(44.dp).background(palette.light, RoundedCornerShape(14.dp)).padding(11.dp)
        if (vector != null) Icon(vector, null, badge, tint = palette.brand)
        else Icon(painterResource(requireNotNull(icon)), null, badge, tint = palette.brand)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle.isNotBlank()) Text("\u2066$subtitle\u2069", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        if (!highlighted) Icon(painterResource(Resources.Icon.BackArrow), null,
            Modifier.size(16.dp).graphicsLayer { rotationY = if (isRtlDirection) 0f else 180f }, tint = palette.muted)
    }
}

@Composable
internal expect fun installedVersion(): String?
