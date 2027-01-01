package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.UIKit.*

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberStoreCodeExport(link: String, onError: () -> Unit): StoreCodeExport {
    fun present(item: Any) {
        var host = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return onError()
        while (host.presentedViewController != null) host = host.presentedViewController ?: break
        val share = UIActivityViewController(listOf(item), null)
        share.popoverPresentationController?.sourceView = host.view
        share.popoverPresentationController?.sourceRect = host.view.bounds
        host.presentViewController(share, true, null)
    }
    return StoreCodeExport(
        save = { bytes ->
            val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
            UIImage.imageWithData(data)?.let(::present) ?: onError()
        },
        share = { present(link) },
    )
}
