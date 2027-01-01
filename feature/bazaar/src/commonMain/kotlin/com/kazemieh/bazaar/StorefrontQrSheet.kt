package com.kazemieh.bazaar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.workspace.VendorShopSummary
import com.kazemieh.domain.workspace.WorkspaceRepository
import io.github.alexzhirkevich.qrose.QrCodePainter
import io.github.alexzhirkevich.qrose.toByteArray
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

// Same public origin as PublicSeoController's default app.seo.base-url.
internal fun storefrontLink(id: String): String? {
    if (!Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}").matches(id)) return null
    return "https://rasteh.ir/p/shops/$id"
}

internal class StoreCode(url: String) : Painter() {
    private val code = QrCodePainter(url)
    override val intrinsicSize = Size(1024f, 1024f)
    override fun DrawScope.onDraw() {
        drawRect(Color.White)
        inset(size.minDimension * 0.1f) { with(code) { draw(size) } }
    }
}

class StorefrontQrViewModel(private val workspace: WorkspaceRepository) : ViewModel() {
    var shops by mutableStateOf<AppResult<List<VendorShopSummary>>>(AppResult.Loading)
        private set
    private var request: kotlinx.coroutines.Job? = null
    fun reload() {
        request?.cancel()
        shops = AppResult.Loading
        request = viewModelScope.launch { shops = workspace.listVendorShops() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorefrontQrSheet(dismiss: () -> Unit) {
    val vm = koinViewModel<StorefrontQrViewModel>()
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.reload(); loaded = true }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(Resources.String.MoreShopQr), style = MaterialTheme.typography.titleLarge)
            if (loaded) when (val result = vm.shops) {
                is AppResult.Error -> StatusMessage(stringResource(Resources.String.UnknownError), vm::reload)
                AppResult.Loading -> CircularProgressIndicator()
                is AppResult.Success -> {
                    val shops = result.data
                    var id by remember(shops) { mutableStateOf(shops.firstOrNull()?.shopLocationId) }
                    val current = shops.firstOrNull { it.shopLocationId == id }
                    if (current == null) StatusMessage(stringResource(Resources.String.MyShopsEmpty))
                    else {
                        if (shops.size > 1) com.kazemieh.designsystem.SegmentedControl(
                            shops, current, { it.name }, { id = it.shopLocationId }
                        )
                        val link = storefrontLink(current.shopLocationId)
                        if (link != null) key(link) { StoreCodeContent(current.name, link) }
                        else StatusMessage(stringResource(Resources.String.UnknownError), vm::reload)
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
internal fun StoreCodeContent(name: String, link: String) {
    val code = remember(link) { StoreCode(link) }
    var error by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val export = rememberStoreCodeExport(link) { error = true }
    Text(name, style = MaterialTheme.typography.titleMedium)
    Image(code, stringResource(Resources.String.ShopPublicLink), Modifier.sizeIn(maxWidth = 280.dp).fillMaxWidth().aspectRatio(1f).background(Color.White))
    Text(stringResource(Resources.String.ShowShopCode))
    SelectionContainer { Text(link, style = MaterialTheme.typography.bodySmall) }
    if (error) Text(stringResource(Resources.String.UnknownError), color = MaterialTheme.colorScheme.error)
    ActionButton(onClick = {
        error = false
        runCatching { export.save(code.toByteArray(1024, 1024)) }.onFailure { error = true }
    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Resources.String.SaveQrPrint)) }
    export.share?.let { share ->
        OutlinedButton(onClick = share, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(Resources.String.ShareQrLink))
        }
    }
    TextButton(onClick = { clipboard.setText(AnnotatedString(link)); copied = true }) {
        Text(stringResource(if (copied) Resources.String.ShopLinkCopied else Resources.String.CopyStoreLink))
    }
}

internal class StoreCodeExport(val save: (ByteArray) -> Unit, val share: (() -> Unit)? = null)

@Composable
internal expect fun rememberStoreCodeExport(link: String, onError: () -> Unit): StoreCodeExport
