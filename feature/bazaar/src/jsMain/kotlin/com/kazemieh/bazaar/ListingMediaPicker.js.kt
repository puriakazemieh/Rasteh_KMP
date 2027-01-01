package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import kotlinx.browser.document
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import org.w3c.dom.HTMLInputElement
import org.w3c.files.FileReader
import org.w3c.files.get

actual class ListingMediaPicker actual constructor() {
    private var onMediaSelect: ((ByteArray, Boolean) -> Unit)? = null

    @Composable
    actual fun InitializeListingMediaPicker(onMediaSelect: (bytes: ByteArray, isVideo: Boolean) -> Unit) {
        this.onMediaSelect = onMediaSelect
    }

    actual val supportsCamera: Boolean
        get() = js("'capture' in document.createElement('input')") as Boolean
    actual fun capture(unavailable: () -> Unit) {
        runCatching { choose(true) }.onFailure { unavailable() }
    }

    actual fun open() = choose(false)
    private fun choose(camera: Boolean) {
        val input = document.createElement("input") as HTMLInputElement
        input.type = "file"
        input.accept = "image/jpeg,image/png"
        if (camera) input.setAttribute("capture", "environment")
        input.onchange = {
            val file = input.files?.get(0)
            if (file != null && file.size.toLong() > 4194304L) onMediaSelect?.invoke(ByteArray(0), false)
            else if (file != null) {
                val isVideo = file.type.startsWith("video")
                val reader = FileReader()
                reader.onload = { _ ->
                    val arrayBuffer = reader.result as? ArrayBuffer
                    if (arrayBuffer != null) {
                        val int8Array = Int8Array(arrayBuffer)
                        val bytes = ByteArray(int8Array.length)

                        for (i in 0 until int8Array.length) {
                            bytes[i] = int8Array[i]
                        }

                        onMediaSelect?.invoke(bytes, isVideo)
                    }
                }
                reader.readAsArrayBuffer(file)
            }
        }
        input.click()
    }
}
