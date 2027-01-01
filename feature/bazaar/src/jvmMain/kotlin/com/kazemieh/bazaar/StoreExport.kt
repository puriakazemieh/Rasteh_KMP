package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Files
import java.nio.file.StandardOpenOption

@Composable
internal actual fun rememberStoreCodeExport(link: String, onError: () -> Unit): StoreCodeExport =
    StoreCodeExport(save = { bytes ->
        val picker = FileDialog(null as Frame?, "PNG", FileDialog.SAVE)
        try {
            picker.file = "rasteh-shop.png"
            picker.isVisible = true
            picker.files.firstOrNull()?.let { Files.write(it.toPath(), bytes, StandardOpenOption.CREATE_NEW) }
        } finally {
            picker.dispose()
        }
    })
