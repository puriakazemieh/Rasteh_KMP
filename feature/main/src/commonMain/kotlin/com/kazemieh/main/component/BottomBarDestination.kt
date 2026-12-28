package com.kazemieh.main.component

import com.kazemieh.common.Screen
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/**
 * Bottom bar tabs (RTL order: Home, Search, Messages, Saved, Profile).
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
    Search(
        icon = Resources.Icon.NavSearch,
        labelRes = Resources.String.MainNavSearch,
        screen = Screen.Search
    ),
    Messages(
        icon = Resources.Icon.NavChat,
        labelRes = Resources.String.MainNavMessages,
        screen = Screen.ChatList
    ),
    Bookmarks(
        icon = Resources.Icon.NavBookmark,
        labelRes = Resources.String.MainNavBookmarks,
        screen = Screen.Bookmarks
    ),
    Profile(
        icon = Resources.Icon.NavUser,
        labelRes = Resources.String.MainNavProfile,
        screen = Screen.Categories
    )
}
