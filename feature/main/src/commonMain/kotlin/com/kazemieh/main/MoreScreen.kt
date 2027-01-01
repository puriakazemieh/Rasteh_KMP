package com.kazemieh.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.kazemieh.bazaar.ExchangePage
import com.kazemieh.bazaar.ExchangeSheet
import com.kazemieh.bazaar.PersonalListingDraft
import com.kazemieh.bazaar.PersonalListingSheet
import com.kazemieh.designsystem.SegmentedControl
import com.kazemieh.designsystem.SignOutConfirmation
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.kazemieh.common.util.toFaDigits
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.AppFont
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** نقشِ فعالِ نمایشِ پروفایل. */
private enum class ProfileRole { CUSTOMER, VENDOR, ADMIN }

/**
 * تبِ پروفایل · دقیقاً مطابقِ بستهٔ طراحیِ «Unified App»:
 * سربرگِ کاربر → سوییچرِ نقش (خریدار/فروشنده/ادمین) → محتوای هر نقش.
 */
@Composable
fun MoreScreen(
    isLoggedIn: Boolean,
    isAdmin: Boolean = false,
    isVendor: Boolean = false,
    userName: String = "",
    isSuperAdmin: Boolean = false,
    accountId: Long? = null,
    userPhone: String = "",
    onLoginClick: () -> Unit,
    onLogout: () -> Unit = {},
    onEditProfileClick: () -> Unit,
    onCustomerClubClick: () -> Unit,
    onSupportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAdminPanelClick: () -> Unit,
    onBecomeVendorClick: () -> Unit = {},
    onAdminShopsClick: () -> Unit = {},
    onChatsClick: () -> Unit = {},
    onBookmarksClick: () -> Unit = {},
    onMarketOrdersClick: () -> Unit = {},
    onDealsClick: () -> Unit = {},
    onActivityClick: () -> Unit = {},
    onWalletClick: () -> Unit = {},
    onReferralClick: () -> Unit = {},
    onFeaturesClick: () -> Unit = {},
    onVendorPanelClick: (Int) -> Unit = {},
    onAddProductClick: () -> Unit = {},
    onAdminManageClick: () -> Unit = {},
    // بلااستفاده‌ها (سازگاریِ عقب‌رو با فراخوان‌کننده):
    onPriceAlertsClick: () -> Unit = {},
    onGiftCardsClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
) {
    val colors = AppTheme.colors
    var confirmLogout by remember { mutableStateOf(false) }
    if (confirmLogout) {
        SignOutConfirmation(onDismiss = { confirmLogout = false }, onConfirm = { onLogout() })
    }
    var role by remember(isLoggedIn, isVendor, isAdmin, accountId, userPhone) { mutableStateOf(ProfileRole.CUSTOMER) }
    val dashVm: com.kazemieh.bazaar.ProfileDashboardViewModel = org.koin.compose.viewmodel.koinViewModel()
    val dash by dashVm.state.collectAsState()
    androidx.compose.runtime.LaunchedEffect(isLoggedIn, isVendor, isAdmin, accountId, userPhone) {
        dashVm.load(isVendor = isLoggedIn && isVendor, isAdmin = isLoggedIn && isAdmin)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 12.dp, bottom = 28.dp)
    ) {
        if (!isLoggedIn) {
            LoginPromptCard(onClick = onLoginClick)
            Spacer(Modifier.height(16.dp))
            // میهمان فقط منوی عمومی را می‌بیند.
            MenuGroup {
                MenuRow(Resources.Icon.Categories, stringResource(Resources.String.MoreSpecialFeatures), onFeaturesClick)
                MenuDivider()
                MenuRow(Resources.Icon.Settings, stringResource(Resources.String.MoreAccountSettings), onSettingsClick)
                MenuDivider()
                MenuRow(Resources.Icon.Edit, stringResource(Resources.String.MoreSupport), onSupportClick)
            }
            return@Column
        }

        var accountSheet by remember(accountId, userPhone) { mutableStateOf<com.kazemieh.bazaar.AccountSection?>(null) }
        accountSheet?.let { section ->
            if (section != com.kazemieh.bazaar.AccountSection.Quotes || isVendor) {
                com.kazemieh.bazaar.AccountHistorySheet(section, onDismiss = { accountSheet = null })
            }
        }
        var showAccess by remember(accountId, userPhone, isAdmin, isVendor) { mutableStateOf(false) }
        if (showAccess && (isAdmin || isVendor)) {
            com.kazemieh.bazaar.StoreAccessSheet(admin = role == ProfileRole.ADMIN && isAdmin) { showAccess = false }
        }
        var perks by remember(accountId) { mutableStateOf(false) }
        var editor by remember(accountId) { mutableStateOf(false) }
        val drafts = remember(accountId, isVendor) { androidx.compose.runtime.mutableStateMapOf<Long, com.kazemieh.bazaar.UnsentShop>() }
        if (perks) com.kazemieh.bazaar.AccountBenefits { perks = false }
        if (editor && isVendor) com.kazemieh.bazaar.EditShopSheet(drafts) { editor = false }
        var qrOpen by remember(accountId, userPhone) { mutableStateOf(false) }
        if (qrOpen && isVendor) com.kazemieh.bazaar.StorefrontQrSheet { qrOpen = false }
        var submittedListing by remember(accountId) { mutableStateOf<com.kazemieh.common.exchange.Listing?>(null) }
        var exchange by remember(accountId, isAdmin, isVendor) { mutableStateOf<ExchangePage?>(null) }
        exchange?.let { page ->
            if ((page != ExchangePage.Grant || isSuperAdmin) && (page != ExchangePage.Payout || isVendor) && (page != ExchangePage.Review || isAdmin)) {
                ExchangeSheet(page, initialListing = submittedListing) { exchange = null; submittedListing = null }
            }
        }
        var listing by com.kazemieh.bazaar.rememberPersonalDraft(accountId)
        var showListing by remember(accountId, userPhone) { mutableStateOf(false) }
        if (showListing) {
            PersonalListingSheet(listing, onChange = { listing = it }, dismiss = { showListing = false },
                onSubmitted = {
                    submittedListing = it
                    listing = PersonalListingDraft()
                    showListing = false
                    exchange = ExchangePage.Mine
                })
        }
        UserHeader(name = userName, phone = userPhone, onClick = onEditProfileClick)
        Spacer(Modifier.height(16.dp))

        if (isVendor || isAdmin) {
            Text(stringResource(Resources.String.MoreViewAppAs), fontFamily = AppFont(), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            RoleSwitcher(role = role, isVendor = isVendor, isAdmin = isAdmin, onRole = { role = it })
            Spacer(Modifier.height(16.dp))
        }

        if (role == ProfileRole.VENDOR && isVendor) {
            MenuGroup {
                MenuRow(Resources.Icon.Orders, stringResource(Resources.String.QuoteInbox)) {
                    accountSheet = com.kazemieh.bazaar.AccountSection.Quotes
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (role != ProfileRole.CUSTOMER) {
            val failed = if (role == ProfileRole.ADMIN) dash.adminFailed else dash.vendorFailed
            if (failed) {
                com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.UnknownError)) {
                    dashVm.load(isVendor, isAdmin)
                }
            }
            dash.message?.let { Text(it, color = colors.onSurface, modifier = Modifier.padding(vertical = 8.dp)) }
        }
        when (role) {
            ProfileRole.CUSTOMER -> CustomerContent(
                onMarketOrdersClick, onBookmarksClick, onActivityClick, onFeaturesClick,
                onCustomerClubClick, onWalletClick, onReferralClick, onSettingsClick, onSupportClick,
                onBecomeVendorClick, showBecomeVendor = !isVendor && !isAdmin, onLogout = { confirmLogout = true },
                onPerks = { perks = true },
                onExchange = { exchange = it },
                onListing = { showListing = true },
                onReviews = { accountSheet = com.kazemieh.bazaar.AccountSection.Reviews },
                onFollowing = { accountSheet = com.kazemieh.bazaar.AccountSection.Following },
            )
            ProfileRole.VENDOR -> VendorContent(
                dash = dash,
                shopName = dash.vendorShop?.name ?: userName.ifBlank { stringResource(Resources.String.VmMyShopFallback) },
                onOrders = { onVendorPanelClick(2) }, onPanel = { onVendorPanelClick(1) },
                onAccess = { showAccess = true },
                onEditShop = { editor = true },
                onPayout = { exchange = ExchangePage.Payout },
                onQr = { qrOpen = true },
                onAnalytics = { onVendorPanelClick(4) }, onDeals = onDealsClick,
                onWallet = onWalletClick,
                onAddProduct = onAddProductClick,
            )
            ProfileRole.ADMIN -> AdminContent(
                dash = dash,
                onAccess = { showAccess = true },
                onGrant = if (isSuperAdmin) ({ exchange = ExchangePage.Grant }) else null,
                onModerate = { exchange = ExchangePage.Review },
                onApprove = { dashVm.approve(it) }, onReject = { dashVm.reject(it) },
                onApproveNav = onAdminShopsClick, onManage = onAdminManageClick, onPanel = onAdminPanelClick,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// سربرگ و سوییچرِ نقش
// ---------------------------------------------------------------------------

@Composable
fun UserHeader(name: String, phone: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val displayName = name.ifBlank { stringResource(Resources.String.MoreUserFallback) }
    val initial = displayName.trim().firstOrNull()?.toString() ?: "?"
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(colors.primary, colors.accent2))),
            contentAlignment = Alignment.Center,
        ) {
            Text(initial, fontFamily = AppFont(), fontSize = FontSize.LARGE, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(displayName, fontFamily = AppFont(), fontSize = FontSize.MEDIUM, fontWeight = FontWeight.ExtraBold, color = colors.onSurface)
            if (phone.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(phone, fontFamily = AppFont(), fontSize = FontSize.REGULAR, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RoleSwitcher(role: ProfileRole, isVendor: Boolean, isAdmin: Boolean, onRole: (ProfileRole) -> Unit) {
    val colors = AppTheme.colors
    val items = buildList {
        add(ProfileRole.CUSTOMER to stringResource(Resources.String.MoreRoleCustomer))
        if (isVendor) add(ProfileRole.VENDOR to stringResource(Resources.String.MoreRoleVendor))
        if (isAdmin) add(ProfileRole.ADMIN to stringResource(Resources.String.MoreRoleAdmin))
    }
    SegmentedControl(
        options = items.map { it.first },
        selected = role,
        label = { selected -> items.first { it.first == selected }.second },
        onSelect = onRole,
        filled = true,
    )
}

// ---------------------------------------------------------------------------
// محتوای خریدار
// ---------------------------------------------------------------------------

@Composable
fun CustomerContent(
    onOrders: () -> Unit, onSavedShops: () -> Unit, onActivity: () -> Unit, onFeatures: () -> Unit,
    onClub: () -> Unit, onWallet: () -> Unit, onReferral: () -> Unit, onSettings: () -> Unit, onSupport: () -> Unit,
    onBecomeVendor: () -> Unit, showBecomeVendor: Boolean, onLogout: () -> Unit, onListing: () -> Unit,
    onExchange: (ExchangePage) -> Unit,
    onPerks: () -> Unit,
    onReviews: () -> Unit, onFollowing: () -> Unit,
) {
    MenuGroup {
        MenuRow(Resources.Icon.Orders, stringResource(Resources.String.MoreMyOrders), onOrders)
        MenuDivider()
        MenuRow(Resources.Icon.Categories, stringResource(Resources.String.ExchangeBrowse), { onExchange(ExchangePage.Browse) })
        MenuDivider()
        MenuRow(Resources.Icon.Orders, stringResource(Resources.String.ExchangeMyListings), { onExchange(ExchangePage.Mine) })
        MenuDivider()
        MenuRow(Resources.Icon.Person, stringResource(Resources.String.ExchangeChat), { onExchange(ExchangePage.Contacted) })
        MenuDivider()
        MenuRow(Resources.Icon.Plus, stringResource(Resources.String.ListingDraft), onListing)
        MenuDivider()
        MenuRow(Resources.Icon.StorePin, stringResource(Resources.String.MoreFollowedShops), onFollowing)
        MenuDivider()
        MenuRow(Resources.Icon.Checkmark, stringResource(Resources.String.MoreMyReviews), onReviews)
        MenuDivider()
        MenuRow(Resources.Icon.NavBookmark, stringResource(Resources.String.MainNavBookmarks), onSavedShops)
        MenuDivider()
        MenuRow(Resources.Icon.Clock, stringResource(Resources.String.MoreActivity), onActivity)
        MenuDivider()
        MenuRow(Resources.Icon.Categories, stringResource(Resources.String.MoreSpecialFeatures), onFeatures)
        MenuDivider()
        MenuRow(Resources.Icon.Checkmark, stringResource(Resources.String.ClubTitle), onClub)
        MenuDivider()
        MenuRow(Resources.Icon.Dollar, stringResource(Resources.String.CustomerSavings), onPerks)
        MenuDivider()
        MenuRow(Resources.Icon.Dollar, stringResource(Resources.String.MoreWalletLoyalty), onWallet)
        MenuDivider()
        MenuRow(Resources.Icon.Clock, stringResource(Resources.String.ExchangePlans), { onExchange(ExchangePage.Plans) })
        MenuDivider()
        MenuRow(Resources.Icon.Person, stringResource(Resources.String.MoreReferral), onReferral)
        MenuDivider()
        MenuRow(Resources.Icon.Settings, stringResource(Resources.String.MoreAccountSettings), onSettings)
        MenuDivider()
        MenuRow(Resources.Icon.Edit, stringResource(Resources.String.MoreSupport), onSupport)
    }
    if (showBecomeVendor) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(AppTheme.colors.accentSoft).clickable(onClick = onBecomeVendor).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(Resources.Icon.StorePin), null, tint = AppTheme.colors.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(Resources.String.MoreBecomeVendor), fontFamily = AppFont(), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = AppTheme.colors.onSurface)
                Text(stringResource(Resources.String.MoreBecomeVendorSub), fontFamily = AppFont(), fontSize = FontSize.EXTRA_SMALL, color = AppTheme.colors.onSurfaceVariant)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onLogout).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.Logout, null, tint = AppTheme.colors.sale, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(Resources.String.MoreLogout), fontFamily = AppFont(), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = AppTheme.colors.sale)
    }
}
