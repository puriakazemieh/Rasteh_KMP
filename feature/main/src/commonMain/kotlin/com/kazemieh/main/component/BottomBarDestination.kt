package com.kazemieh.main.component

import com.kazemieh.common.Screen
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/**
 * Bottom bar tabs (RTL order: Home, Saved, Cart, Messages, Profile).
 */
enum class BottomBarDestination(
    val icon: DrawableResource,
    val labelRes: StringResource,
    val screen: Screen
) {
    Home(
        icon = Resources.Icon.NavHome,
        labelRes = Resources.String.MainNavHome,
        screen = Screen.ProductsOverview
    ),
    Bookmarks(
        icon = Resources.Icon.NavBookmark,
        labelRes = Resources.String.MainNavBookmarks,
        screen = Screen.Bookmarks
    ),
    Cart(
        icon = Resources.Icon.ShoppingCart,
        labelRes = Resources.String.Cart,
        screen = Screen.Cart
    ),
    Messages(
        icon = Resources.Icon.NavChat,
        labelRes = Resources.String.MainNavMessages,
        screen = Screen.ChatList
    ),
    Profile(
        icon = Resources.Icon.NavUser,
        labelRes = Resources.String.MainNavProfile,
        screen = Screen.Categories
    )
}
