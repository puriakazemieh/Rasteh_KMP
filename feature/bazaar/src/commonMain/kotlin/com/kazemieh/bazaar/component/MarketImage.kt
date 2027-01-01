package com.kazemieh.bazaar.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.Resources
import com.seiko.imageloader.rememberImagePainter
import org.jetbrains.compose.resources.painterResource

internal val LocalMarketImage = androidx.compose.runtime.staticCompositionLocalOf<(String) -> androidx.compose.ui.graphics.ImageBitmap?> {
    { null }
}

@Composable
internal fun MarketImage(url: String?, modifier: Modifier, store: Boolean = false) {
    Box(
        modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (store) Resources.Icon.StorePin else Resources.Icon.Orders),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        if (!url.isNullOrBlank()) {
            val local = LocalMarketImage.current(url)
            if (local != null) Image(local, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            else Image(rememberImagePainter(url), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
    }
}
