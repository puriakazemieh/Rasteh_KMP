package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

actual class ListingMediaPicker actual constructor() {
    private var onMediaSelect: ((ByteArray, Boolean) -> Unit)? = null

    @Composable
    actual fun InitializeListingMediaPicker(onMediaSelect: (bytes: ByteArray, isVideo: Boolean) -> Unit) {
        this.onMediaSelect = onMediaSelect
    }

    actual val supportsCamera = false
    actual fun capture(unavailable: () -> Unit) = unavailable()

    actual fun open() {
        val fileChooser = JFileChooser()
        fileChooser.fileFilter = FileNameExtensionFilter("Media Files", "jpg", "png", "jpeg")
        val result = fileChooser.showOpenDialog(null)
        if (result == JFileChooser.APPROVE_OPTION) {
            val file = fileChooser.selectedFile
            val isVideo = file.extension.lowercase() in listOf("mp4", "mov", "avi")
            onMediaSelect?.invoke(runCatching { if (file.length() <= 4194304L) file.readBytes() else ByteArray(0) }.getOrDefault(ByteArray(0)), isVideo)
        }
    }
}
