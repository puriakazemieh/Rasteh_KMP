package com.kazemieh.settings

@androidx.compose.runtime.Composable
internal actual fun installedVersion(): String? = SettingsState::class.java.`package`?.implementationVersion
