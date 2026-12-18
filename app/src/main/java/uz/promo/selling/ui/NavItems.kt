package uz.promo.selling.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import uz.promo.selling.R
import uz.promo.selling.ui.navigation.Screen

sealed class NavItems(val screenRoute: String, @StringRes val titleRes: Int) {
    sealed class Tab(
        route: String,
        @StringRes title: Int,
        @DrawableRes val iconRes: Int,
        @DrawableRes val selectedIconRes: Int = iconRes,
    ) : NavItems(route, title)

    object Home : Tab(
        Screen.Home.route, R.string.nav_home,
        R.drawable.selling_home, R.drawable.selling_home_selected,
    )

    object SavedPosts : Tab(
        Screen.SavedPosts.route, R.string.nav_saved_posts,
        R.drawable.selling_library, R.drawable.selling_library_selected,
    )

    object AddProduct : Tab(Screen.AddProduct.route, R.string.nav_add, R.drawable.selling_post)

    object Chat : Tab(
        Screen.Chat.route, R.string.nav_chat,
        R.drawable.selling_chat, R.drawable.selling_chat_selected,
    )

    object Profile : Tab(
        Screen.Profile.route, R.string.nav_profile,
        R.drawable.selling_profile, R.drawable.selling_profile_selected,
    )

    object Saved : NavItems(Screen.Saved.route, R.string.nav_saved)
    object ProfileUpdate : NavItems(Screen.ProfileUpdate.route, R.string.update_profile)
    object PasswordUpdate : NavItems(Screen.PasswordUpdate.route, R.string.password_update)
    object Categories : NavItems(Screen.Categories.route, R.string.select_category_without)
    object MyPosts : NavItems(Screen.MyProducts.route, R.string.nav_my_posts)
    object Notifications : NavItems(Screen.Notifications.route, R.string.notifications)
    object FilterCategories : NavItems(Screen.FilterCategory.ROUTE, R.string.categories)
}

internal val bottomTabs = listOf(
    NavItems.Home, NavItems.SavedPosts, NavItems.AddProduct, NavItems.Chat, NavItems.Profile,
)
