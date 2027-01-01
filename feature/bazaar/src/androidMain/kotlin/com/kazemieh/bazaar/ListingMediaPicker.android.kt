package com.kazemieh.bazaar

import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

actual class ListingMediaPicker actual constructor() {
    private var camera: ManagedActivityResultLauncher<Void?, android.graphics.Bitmap?>? = null
    actual val supportsCamera: Boolean get() = camera != null
    actual fun capture(unavailable: () -> Unit) {
        val active = camera ?: return unavailable()
        runCatching { active.launch(null) }.onFailure { unavailable() }
    }

    private var launcher: ManagedActivityResultLauncher<PickVisualMediaRequest, Uri?>? = null

    @Composable
    actual fun InitializeListingMediaPicker(onMediaSelect: (bytes: ByteArray, isVideo: Boolean) -> Unit) {
        val context = LocalContext.current
        camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            if (bitmap != null) {
                val jpeg = java.io.ByteArrayOutputStream()
                val ok = bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, jpeg)
                onMediaSelect(if (ok) jpeg.toByteArray() else byteArrayOf(), false)
            }
        }
        launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let {
                val mimeType = context.contentResolver.getType(it)
                val isVideo = mimeType?.startsWith("video") == true
                val bytes = runCatching {
                    context.contentResolver.openInputStream(it)?.use { stream ->
                        val out = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(8192)
                        while (out.size() <= 4194304) {
                            val count = stream.read(chunk)
                            if (count < 0) break
                            out.write(chunk, 0, count)
                        }
                        out.toByteArray()
                    }
                }.getOrNull() ?: ByteArray(0)
                onMediaSelect(bytes, isVideo)
            }
        }
    }

    actual fun open() {
        launcher?.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}
