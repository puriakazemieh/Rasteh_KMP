package com.kazemieh.bazaar

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import io.github.alexzhirkevich.qrose.toByteArray
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StoreCodeTest {
    @Test
    fun exportedCodeIsDecodableAndUsesPublicLocationId() {
        val id = "b9c9b9f4-aa12-4536-b415-a510da7769df"
        assertNull(storefrontLink("19"))
        assertNull(storefrontLink("$id?next=1"))
        val url = checkNotNull(storefrontLink(id))
        val png = StoreCode(url).toByteArray(1024, 1024)
        val image = ImageIO.read(png.inputStream())
        val source = RGBLuminanceSource(1024, 1024, image.getRGB(0, 0, 1024, 1024, null, 0, 1024))
        val decoded = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source)))
        assertEquals("https://rasteh.ir/p/shops/$id", decoded.text)
    }
}
