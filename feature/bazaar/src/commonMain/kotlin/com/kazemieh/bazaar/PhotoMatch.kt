package com.kazemieh.bazaar

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.abs
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Bound decoded allocation as well as compressed file size, before calling platform decoders. */
internal fun ByteArray.supportedPhoto(): Boolean {
    if (size !in 24..4_194_304) return false
    fun byte(i: Int) = this[i].toInt() and 255
    fun short(i: Int) = byte(i) * 256 + byte(i + 1)
    fun fits(w: Int, h: Int) = w in 1..8192 && h in 1..8192 && w.toLong() * h <= 20_000_000L
    if (short(0) == 0x8950 && short(2) == 0x4e47 && short(16) == 0 && short(20) == 0) {
        return fits(short(18), short(22))
    }
    if (short(0) != 0xffd8) return false
    var i = 2
    while (i + 8 < size && byte(i) == 255) {
        val marker = byte(i + 1)
        if (marker == 255) { i++; continue }
        val segment = short(i + 2)
        if (segment < 2 || i + 2 + segment > size) return false
        if (marker in 0xc0..0xc3) return segment >= 8 && fits(short(i + 7), short(i + 5))
        if (marker == 0xda || marker == 0xd9) return false
        i += 2 + segment
    }
    return false
}

internal fun decodePhoto(bytes: ByteArray) =
    if (bytes.supportedPhoto()) runCatching { bytes.decodeToImageBitmap() }.getOrNull() else null

/** Spatial colour averages and a direction-independent palette for a local, approximate ranking. */
internal fun ImageBitmap.signature(): IntArray {
    val features = IntArray(4 * 4 * 3 + 64)
    val line = IntArray(width)
    for (row in 0 until 32) {
        readPixels(line, startY = (2 * row + 1) * height / 64, width = width, height = 1)
        for (col in 0 until 32) {
            val pixel = line[(2 * col + 1) * width / 64]
            val offset = (row / 8 * 4 + col / 8) * 3
            var bin = 0
            for (channel in 0..2) {
                val value = (pixel ushr (channel * 8)) and 255
                features[offset + channel] += value
                bin = bin * 4 + (value ushr 6)
            }
            features[48 + bin]++
        }
    }
    return features
}

internal fun photoDistance(a: IntArray, b: IntArray) = a.indices.sumOf {
    abs(a[it] - b[it]) * (if (it < 48) 1 else 128)
}
