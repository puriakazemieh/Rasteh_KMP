package com.kazemieh.settings

@androidx.compose.runtime.Composable
internal actual fun installedVersion(): String? = platform.Foundation.NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
