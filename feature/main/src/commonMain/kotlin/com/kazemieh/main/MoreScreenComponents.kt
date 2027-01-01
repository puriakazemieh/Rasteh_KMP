package com.kazemieh.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun VendorContent(
    dash: com.kazemieh.bazaar.ProfileDashboardState,
    shopName: String,
    onAccess: () -> Unit,
    onEditShop: () -> Unit,
    onPayout: () -> Unit,
    onQr: () -> Unit, onAnalytics: () -> Unit, onWallet: () -> Unit,
    onOrders: () -> Unit, onPanel: () -> Unit, onDeals: () -> Unit, onAddProduct: () -> Unit,
) {
    val colors = AppTheme.colors
    val verified = dash.vendorShop?.verified ?: false
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.accentSoft).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(colors.surface), contentAlignment = Alignment.Center) {
            Icon(painterResource(Resources.Icon.StorePin), null, tint = colors.primary, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(shopName, fontFamily = AppFont(), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = colors.onSurface)
            Spacer(Modifier.height(3.dp))
            val rating = dash.vendorShop?.rating ?: 0.0
            val place = listOfNotNull(dash.vendorShop?.floor, dash.vendorShop?.locationName).joinToString(" · ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rating > 0) {
                    Icon(Icons.Filled.Star, null, tint = colors.palette.rating, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(rating.toString().toFaDigits(), fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    if (place.isNotBlank()) Text(" · ", fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = colors.onSurfaceVariant)
                }
                Text(place.ifBlank { stringResource(Resources.String.MoreVendorPanelSub) }, fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = colors.onSurfaceVariant, maxLines = 1)
            }
        }
        if (verified) Box(Modifier.clip(RoundedCornerShape(8.dp)).background(colors.ok).padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(stringResource(Resources.String.LegacyVerified), fontFamily = AppFont(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
    Spacer(Modifier.height(12.dp))
    if (dash.vendorReady) StatRow(
        StatData(dash.vendorOrderCount, stringResource(Resources.String.VendorTabOrders)),
        StatData(dash.myProducts.size, stringResource(Resources.String.MoreMyProducts)),
        StatData(dash.myProducts.count { !it.active }, stringResource(Resources.String.MoreInactive)),
    )
    Spacer(Modifier.height(12.dp))
    ActionGrid(
        ActionTileData(Resources.Icon.Orders, stringResource(Resources.String.VendorTabOrders), onOrders),
        ActionTileData(Resources.Icon.Categories, stringResource(Resources.String.MoreManageProducts), onPanel),
        ActionTileData(Resources.Icon.Plus, stringResource(Resources.String.VendorAddProduct), onAddProduct),
        ActionTileData(Resources.Icon.Dollar, stringResource(Resources.String.MoreFollowerDiscount), onDeals),
        ActionTileData(Resources.Icon.Clock, stringResource(Resources.String.MoreStatsPerf), onAnalytics),
        ActionTileData(Resources.Icon.Dollar, stringResource(Resources.String.MoreWalletLoyalty), onWallet),
        ActionTileData(Resources.Icon.Person, stringResource(Resources.String.ShopMembers), onAccess),
        ActionTileData(Resources.Icon.Edit, stringResource(Resources.String.MoreEditShop), onEditShop),
        ActionTileData(Resources.Icon.Dollar, stringResource(Resources.String.ExchangePayout), onPayout),
        ActionTileData(Resources.Icon.MapPin, stringResource(Resources.String.MoreShopQr), onQr),
        columns = 3,
        centered = true,
    )
    if (dash.myProducts.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Resources.String.MoreLatestProducts), fontFamily = AppFont(), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = colors.onSurface)
        Spacer(Modifier.height(8.dp))
        MenuGroup {
            dash.myProducts.take(4).forEachIndexed { i, p ->
                if (i > 0) MenuDivider()
                Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onPanel).padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
                        Icon(painterResource(Resources.Icon.Orders), null, tint = colors.primary, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(p.name, modifier = Modifier.weight(1f), fontFamily = AppFont(), fontSize = FontSize.SMALL, fontWeight = FontWeight.Medium, color = colors.onSurface, maxLines = 1)
                    Text(stringResource(if (p.active) Resources.String.VendorActive else Resources.String.VendorInactive), fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = if (p.active) colors.ok else colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AdminContent(
    dash: com.kazemieh.bazaar.ProfileDashboardState,
    onAccess: () -> Unit,
    onGrant: (() -> Unit)?,
    onModerate: () -> Unit,
    onApprove: (Long) -> Unit, onReject: (Long, String) -> Unit,
    onApproveNav: () -> Unit, onManage: () -> Unit, onPanel: () -> Unit,
) {
    var rejectionId by rememberSaveable { mutableStateOf<Long?>(null) }
    dash.pendingShops.firstOrNull { it.id == rejectionId }?.let { shop ->
        com.kazemieh.bazaar.ShopRejectionDialog(shop, dismiss = { rejectionId = null }) { reason ->
            rejectionId = null
            onReject(shop.id, reason)
        }
    }
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.accentSoft).clickable(onClick = onPanel).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Resources.String.MoreAdminPassageTitle), fontFamily = AppFont(), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = colors.onSurface)
            Text(stringResource(Resources.String.MoreAdminWelcome), fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = colors.onSurfaceVariant)
        }
        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(colors.onSurface).padding(horizontal = 10.dp, vertical = 5.dp)) {
            Text(stringResource(Resources.String.AdminPanel), fontFamily = AppFont(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.surface)
        }
    }
    Spacer(Modifier.height(12.dp))
    if (dash.adminReady) StatRow(
        StatData(dash.activeShopCount, stringResource(Resources.String.MoreAdminActiveShops)),
        StatData(dash.openReportCount, stringResource(Resources.String.MoreAdminOpenReports)),
        StatData(dash.pendingShops.size, stringResource(Resources.String.MoreAdminPendingApproval)),
    )
    Spacer(Modifier.height(12.dp))
    ActionGrid(
        ActionTileData(
            Resources.Icon.Checkmark, stringResource(Resources.String.MoreAdminApproveShops), onApproveNav,
            subtitle = if (dash.pendingShops.isNotEmpty()) stringResource(Resources.String.MoreAdminNewCountFormat, dash.pendingShops.size.toString().toFaDigits()) else null,
            subtitleColor = colors.sale,
        ),
        ActionTileData(
            Resources.Icon.Warning, stringResource(Resources.String.MoreAdminViolationReport), onManage,
            subtitle = if (dash.openReportCount > 0) stringResource(Resources.String.MoreAdminOpenCountFormat, dash.openReportCount.toString().toFaDigits()) else null,
            subtitleColor = colors.sale,
        ),
        ActionTileData(Resources.Icon.Plus, stringResource(Resources.String.MoreAdminQuickAddShop), onManage),
        ActionTileData(Resources.Icon.Checkmark, stringResource(Resources.String.ExchangeModeration), onModerate),
        ActionTileData(Resources.Icon.Person, stringResource(Resources.String.ShopAccess), onAccess),
        columns = 2,
        centered = false,
    )
    if (onGrant != null) MenuGroup {
        MenuRow(Resources.Icon.Dollar, stringResource(Resources.String.ExchangeManageLimit), onGrant)
    }
    if (dash.pendingShops.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Resources.String.MoreAdminPendingApproval), fontFamily = AppFont(), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = colors.onSurface)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            dash.pendingShops.take(5).forEach { shop ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
                        Icon(painterResource(Resources.Icon.StorePin), null, tint = colors.primary, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(shop.name, fontFamily = AppFont(), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1)
                        val sub = listOfNotNull(shop.rastehLabel, shop.floor).joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = colors.onSurfaceVariant, maxLines = 1)
                    }
                    if (dash.busyShopId == shop.id) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary)
                    } else {
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(colors.ok).clickable { onApprove(shop.id) }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                            Text(stringResource(Resources.String.MoreAdminReview), fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.clip(RoundedCornerShape(8.dp)).background(colors.sale.copy(alpha = 0.12f)).clickable { rejectionId = shop.id }.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(stringResource(Resources.String.AuthAdminReject), fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, fontWeight = FontWeight.Bold, color = colors.sale)
                        }
                    }
                }
            }
        }
    }
}

internal data class StatData(val value: Int, val label: String)

@Composable
internal fun StatRow(vararg stats: StatData) {
    val colors = AppTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        stats.forEach { s ->
            Column(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(14.dp)).padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(s.value.toString().toFaDigits(), fontFamily = AppFont(), fontSize = FontSize.MEDIUM, fontWeight = FontWeight.ExtraBold, color = colors.primary)
                Spacer(Modifier.height(2.dp))
                Text(s.label, fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun MenuGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(AppTheme.colors.surface).border(1.dp, AppTheme.colors.line, RoundedCornerShape(16.dp)),
    ) { content() }
}

@Composable
internal fun MenuDivider() {
    HorizontalDivider(color = AppTheme.colors.line, modifier = Modifier.padding(horizontal = 14.dp))
}

@Composable
internal fun MenuRow(icon: DrawableResource, title: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = colors.primary, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(title, modifier = Modifier.weight(1f), fontFamily = AppFont(), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Medium, color = colors.onSurface)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

internal data class ActionTileData(
    val icon: DrawableResource,
    val label: String,
    val onClick: (() -> Unit)?,
    val subtitle: String? = null,
    val subtitleColor: Color? = null,
)

@Composable
internal fun ActionGrid(vararg tiles: ActionTileData, columns: Int = 2, centered: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.toList().chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { t -> Box(Modifier.weight(1f)) { ActionTile(t, centered) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun ActionTile(t: ActionTileData, centered: Boolean) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp)).clickable(enabled = t.onClick != null) { t.onClick?.invoke() }.padding(14.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
            Icon(painterResource(t.icon), null, tint = colors.primary, modifier = Modifier.size(19.dp))
        }
        Text(
            t.label, fontFamily = AppFont(), fontSize = FontSize.SMALL, fontWeight = FontWeight.Medium, color = if (t.onClick == null) colors.onSurfaceVariant else colors.onSurface,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start, maxLines = 2,
        )
        if (t.subtitle != null) {
            Text(t.subtitle, fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, fontWeight = FontWeight.Bold, color = t.subtitleColor ?: colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun LoginPromptCard(onClick: () -> Unit) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(colors.primary, colors.accent2)))
            .clickable(onClick = onClick).padding(22.dp),
    ) {
        Text(stringResource(Resources.String.MoreLoginTitle), fontFamily = AppFont(), fontSize = FontSize.MEDIUM, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(Resources.String.MoreLoginSub), fontFamily = AppFont(), fontSize = FontSize.SMALL, color = Color.White.copy(alpha = 0.9f))
    }
}
