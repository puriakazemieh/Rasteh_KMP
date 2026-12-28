package com.kazemieh.designsystem.messagebar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

@Composable
internal actual fun rememberCopyText(): (String) -> Unit = remember {
    { text ->
        runCatching {
            window.navigator.clipboard.writeText(text)
        }
    }
}
