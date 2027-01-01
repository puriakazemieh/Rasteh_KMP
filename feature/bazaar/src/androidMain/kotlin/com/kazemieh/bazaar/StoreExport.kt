package com.kazemieh.bazaar

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal actual fun rememberStoreCodeExport(link: String, onError: () -> Unit): StoreCodeExport {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var content by remember { mutableStateOf<ByteArray?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val bytes = content
        content = null
        if (uri != null && bytes != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(bytes) }
                }
            }.onFailure { onError() }
        }
    }
    return StoreCodeExport(
        save = { content = it; launcher.launch("rasteh-shop.png") },
        share = {
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, link) }
            runCatching { context.startActivity(Intent.createChooser(send, null)) }.onFailure { onError() }
        }
    )
}
