package com.kazemieh.bazaar

import androidx.compose.runtime.Composable

expect class ListingMediaPicker() {
    @Composable
    fun InitializeListingMediaPicker(onMediaSelect: (bytes: ByteArray, isVideo: Boolean) -> Unit)
    val supportsCamera: Boolean
    fun capture(unavailable: () -> Unit)
    fun open()
}
