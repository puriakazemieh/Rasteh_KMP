package com.kazemieh.designsystem.messagebar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIPasteboard

@Composable
internal actual fun rememberCopyText(): (String) -> Unit = remember {
    { text ->
        UIPasteboard.generalPasteboard.string = text
    }
}
