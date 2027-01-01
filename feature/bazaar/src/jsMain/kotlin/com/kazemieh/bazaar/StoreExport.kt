package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import kotlinx.browser.document
import org.w3c.dom.HTMLAnchorElement
import kotlin.io.encoding.Base64

@Composable
internal actual fun rememberStoreCodeExport(link: String, onError: () -> Unit): StoreCodeExport =
    StoreCodeExport(save = { bytes ->
        val anchor = document.createElement("a") as HTMLAnchorElement
        anchor.download = "rasteh-shop.png"
        anchor.href = "data:image/png;base64," + Base64.encode(bytes)
        anchor.click()
    })
