package com.kazemieh.bazaar.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.IconToggleButton
import com.kazemieh.bazaar.availableForOrder
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import com.kazemieh.designsystem.AppTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.Product
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** کارتِ کالا در صفحهٔ فروشگاه. */
@Composable
fun ProductCard(
    product: Product,
    modifier: Modifier = Modifier,
    buying: Boolean = false,
    onClick: (() -> Unit)? = null,
    onBuy: (() -> Unit)? = null,
    bookmarked: Boolean = false,
    bookmarkBusy: Boolean = false,
    onBookmark: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MarketImage(product.imageUrl, Modifier.fillMaxWidth().aspectRatio(1.16f))
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = product.name,
                    modifier = Modifier.weight(1f),
                    fontSize = FontSize.REGULAR,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (onBookmark != null) {
                    IconToggleButton(checked = bookmarked, enabled = !bookmarkBusy, onCheckedChange = { onBookmark() }) {
                        Icon(
                            if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = stringResource(Resources.String.LegacyBookmark),
                            modifier = Modifier.size(20.dp),
                            tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (product.price > 0) {
                Column {
                    Text(
                        text = stringResource(Resources.String.VendorPriceTomanFormat, product.price.toLong().toFaPrice()),
                        fontSize = FontSize.SMALL,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    product.oldPrice?.let {
                        Text(
                            text = it.toLong().toFaPrice(),
                            fontSize = FontSize.EXTRA_SMALL,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(Resources.String.PcShowcaseCall),
                    fontSize = FontSize.SMALL,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (product.purchasable && onBuy != null) {
            Button(
                onClick = onBuy,
                enabled = !buying && product.availableForOrder,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(15.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppTheme.colors.palette.action, contentColor = AppTheme.colors.palette.onAction),
            ) {
                if (buying) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = AppTheme.colors.palette.onAction)
                } else {
                    Text(stringResource(Resources.String.PcBuy), fontSize = FontSize.SMALL)
                }
            }
        } else if (product.purchasable && product.stock in 1..3) {
            Text(
                text = stringResource(Resources.String.PcQtyFormat, product.stock.toFaDigits()),
                fontSize = FontSize.EXTRA_SMALL,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}
