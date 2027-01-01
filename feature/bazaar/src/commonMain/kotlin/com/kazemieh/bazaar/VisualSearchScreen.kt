package com.kazemieh.bazaar

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.bazaar.component.ProductCard
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.domain.marketplace.*
import kotlinx.coroutines.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class VisualSearchViewModel(private val market: MarketplaceRepository, private val photos: MarketPhotos) : ViewModel() {
    var preview by mutableStateOf<ImageBitmap?>(null)
        private set
    var results by mutableStateOf<AppResult<List<Product>>?>(null)
        private set
    var invalid by mutableStateOf(false)
        private set
    private var job: Job? = null

    fun select(bytes: ByteArray) {
        job?.cancel()
        preview = null
        invalid = false
        results = AppResult.Loading
        job = viewModelScope.launch {
            val picture = withContext(Dispatchers.Default) { decodePhoto(bytes) }
            preview = picture
            invalid = picture == null
            results = if (picture == null) null else rank(picture)
        }
    }

    fun retry() {
        val picture = preview ?: return
        job?.cancel()
        results = AppResult.Loading
        job = viewModelScope.launch { results = rank(picture) }
    }

    private suspend fun rank(picture: ImageBitmap): AppResult<List<Product>> {
        val source = market.searchProducts(null, null, null, null, null, "newest")
        if (source !is AppResult.Success) return AppResult.Error("catalog")
        val candidates = source.data.filter { it.active && !it.imageUrl.isNullOrBlank() }.distinctBy { it.id }.take(24)
        if (candidates.isEmpty()) return AppResult.Success(emptyList())
        return withContext(Dispatchers.Default) {
            val query = picture.signature()
            val scores = candidates.chunked(2).flatMap { group ->
                group.map { product ->
                    async {
                        val bytes = photos.load(requireNotNull(product.imageUrl)) ?: return@async null
                        val image = decodePhoto(bytes) ?: return@async null
                        product to photoDistance(query, image.signature())
                    }
                }.awaitAll().filterNotNull()
            }
            if (scores.isEmpty()) AppResult.Error("photos")
            else AppResult.Success(scores.sortedBy { it.second }.map { it.first })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualSearchScreen(
    navigateBack: () -> Unit, navigateToSearch: () -> Unit, navigateToProduct: (Long) -> Unit,
    viewModel: VisualSearchViewModel = koinViewModel(),
) {
    val picker = remember { ListingMediaPicker() }
    var unavailable by remember { mutableStateOf(false) }
    picker.InitializeListingMediaPicker { bytes, video -> unavailable = false; viewModel.select(if (video) byteArrayOf() else bytes) }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(S.VsTitle)) }, navigationIcon = {
            IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(S.LegacyBack)) }
        })
    }) { padding ->
        Box(Modifier.padding(padding)) {
            PhotoSearchContent(viewModel.preview, viewModel.results, viewModel.invalid, picker::open, viewModel::retry,
                navigateToSearch, navigateToProduct, unavailable,
                if (picker.supportsCamera) ({ unavailable = false; picker.capture { unavailable = true } }) else null)
        }
    }
}

@Composable
internal fun PhotoSearchContent(
    preview: ImageBitmap?, results: AppResult<List<Product>>?, invalid: Boolean,
    pick: () -> Unit, retry: () -> Unit, search: () -> Unit, open: (Long) -> Unit,
    unavailable: Boolean = false, capture: (() -> Unit)? = null,
) {
    var filters by remember { mutableStateOf(ProductFilters()) }
    var filtering by remember { mutableStateOf(false) }
    var all by rememberSaveable(preview) { mutableStateOf(false) }
    if (filtering) ProductFilterSheet(filters, { filtering = false }) { filters = it; filtering = false }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            if (preview != null) {
                Image(preview, stringResource(S.ApMainPhoto),
                    Modifier.fillMaxWidth().heightIn(max = 210.dp).aspectRatio(1.9f).clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Fit)
                Spacer(Modifier.height(12.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhotoSearchAction(stringResource(S.VsPickPhoto), Icons.Outlined.PhotoLibrary, Modifier.weight(1f), pick)
                if (capture != null) PhotoSearchAction(stringResource(S.TakeSearchPicture),
                    Icons.Outlined.PhotoCamera, Modifier.weight(1f), capture)
                PhotoSearchAction(stringResource(S.VisualPhotoFilter), Icons.Outlined.Tune,
                    Modifier.weight(1f), { filtering = true })
            }
            if (unavailable) Text(stringResource(S.CameraUnavailable), color = MaterialTheme.colorScheme.error)
            if (invalid) Text(stringResource(S.ExchangePhotoError), color = MaterialTheme.colorScheme.error)
            Text(stringResource(S.MarketPhotoLocal), style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp))
            TextButton(onClick = search) { Text(stringResource(S.VsTextSearch)) }
        }
        when (results) {
            null -> Unit
            AppResult.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            is AppResult.Error -> item { StatusMessage(stringResource(S.MarketImageError), retry) }
            is AppResult.Success -> {
                val matches = results.data.filter { it.price >= (filters.minimum ?: 0L) && it.price <= (filters.maximum ?: Long.MAX_VALUE) }
                val sorted = when (filters.sort) {
                    ProductSort.Newest -> matches
                    ProductSort.Cheapest -> matches.sortedBy { it.price }
                    ProductSort.MostExpensive -> matches.sortedByDescending { it.price }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(S.MarketByPhoto), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    }
                    if (matches.isEmpty()) StatusMessage(stringResource(S.HomeProductsEmpty))
                }
                items((if (all) sorted else sorted.take(4)).chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { ProductCard(it, Modifier.weight(1f), onClick = { open(it.id) }) }
                        if (pair.size < 2) Spacer(Modifier.weight(1f))
                    }
                }
                if (sorted.size > 4 && !all) item {
                    OutlinedButton(onClick = { all = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(S.MarketMoreResults)) }
                }
            }
        }
    }
}

@Composable
private fun PhotoSearchAction(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    action: () -> Unit,
) {
    FilledTonalButton(onClick = action, modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(8.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = AppTheme.colors.palette.light, contentColor = AppTheme.colors.palette.brand,
        ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(title, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
