package uz.promo.selling.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavDestination
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import uz.promo.selling.ui.auth.prompt.LoginReason
import uz.promo.selling.ui.navigation.Screen


@Composable
fun rememberNiaAppState(
    navController: NavHostController = rememberNavController(),
): ApplicationState {
    // Saved, because the email code is read in another app and Android may stop this one meanwhile.
    return rememberSaveable(
        navController,
        saver = listSaver(
            save = { listOf(it.session, it.loginPrompt, it.afterLogin) },
            restore = {
                ApplicationState(navController).apply {
                    restore(it[0] as Int, it[1] as LoginReason?, it[2] as LoginReason?)
                }
            },
        ),
    ) { ApplicationState(navController) }
}


@Stable
class ApplicationState(
    val navController: NavHostController,
    private val isLoggedIn: () -> Boolean = ::isUserLoggedIn,
){
    /** Shown as a sheet over the current screen; null when nothing is being asked. */
    var loginPrompt by mutableStateOf<LoginReason?>(null)
        private set

    /** Changes on every login and logout. Screens read it through LocalSession. */
    var session by mutableIntStateOf(0)
        private set

    /** What the guest was trying to do, remembered while they log in. */
    internal var afterLogin: LoginReason? = null
        private set

    internal fun restore(session: Int, loginPrompt: LoginReason?, afterLogin: LoginReason?) {
        this.session = session
        this.loginPrompt = loginPrompt
        this.afterLogin = afterLogin
    }

    val currentDestination: NavDestination?
        @Composable get() = navController
            .currentBackStackEntryAsState().value?.destination
    val currentTopLevelDestination: NavItems?
        @Composable get() = when (currentDestination?.route) {
            Screen.Home.route -> NavItems.Home
            Screen.AddProduct.route -> NavItems.AddProduct
            Screen.Saved.route -> NavItems.Saved
            Screen.SavedPosts.route -> NavItems.SavedPosts
            Screen.Chat.route -> NavItems.Chat
            Screen.Profile.route -> NavItems.Profile
            Screen.Categories.route -> NavItems.Categories
            Screen.MyProducts.route -> NavItems.MyPosts
            Screen.ProfileUpdate.route -> NavItems.ProfileUpdate
            Screen.PasswordUpdate.route -> NavItems.PasswordUpdate
            Screen.Notifications.route -> NavItems.Notifications
            Screen.FilterCategory.ROUTE -> NavItems.FilterCategories
            else -> null
        }

    fun navigateToTopLevelDestination(topLevelDestination: NavItems) {
        val reason = LoginReason.forDestination(topLevelDestination)
        if (reason != null && !isLoggedIn()) {
            requestLogin(reason)
            return
        }

        val topLevelNavOptions = navOptions {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }

        when (topLevelDestination) {
            NavItems.Home -> navController.navigate(Screen.Home.route, topLevelNavOptions)
            NavItems.MyPosts -> navController.navigate(Screen.MyProducts.route, topLevelNavOptions)
            NavItems.AddProduct -> navController.navigate(Screen.AddProduct.route, topLevelNavOptions)
            NavItems.Saved -> navController.navigate(Screen.Saved.route, topLevelNavOptions)
            NavItems.SavedPosts -> navController.navigate(Screen.SavedPosts.route, topLevelNavOptions)
            NavItems.Chat -> navController.navigate(Screen.Chat.route, topLevelNavOptions)
            NavItems.Profile -> navController.navigate(Screen.Profile.route, topLevelNavOptions)
            // A page opened on top of the current one, not a tab.
            NavItems.Notifications -> navController.navigate(Screen.Notifications.route)
            else -> {}
        }
    }

    fun navigateToSearch() {
        navController.navigate(Screen.Search.route)
    }

    /** Asks a guest to log in without taking them away from the screen they are on. */
    fun requestLogin(reason: LoginReason) {
        afterLogin = reason
        loginPrompt = reason
    }

    fun dismissLogin() {
        loginPrompt = null
    }

    fun openAuthScreen(screen: Screen) {
        loginPrompt = null
        navController.navigate(screen.route) { launchSingleTop = true }
    }

    /** Logged in, but the account still lacks a name or a phone number. */
    fun openProfileCompletion() {
        session++
        leaveAuthScreens()
        openAuthScreen(Screen.CompleteProfile)
    }

    /** Puts the user back where the login interrupted them, or on the tab they asked for. */
    fun finishLogin() {
        session++
        loginPrompt = null
        leaveAuthScreens()
        val destination = afterLogin?.destination
        afterLogin = null
        destination?.let(::navigateToTopLevelDestination)
    }

    /** The app stays usable as a guest. Screens of the old account are dropped, not kept for later. */
    fun finishLogout(expired: Boolean = false) {
        session++
        loginPrompt = null
        afterLogin = null
        bottomTabs.forEach { navController.clearBackStack(it.screenRoute) }
        openFreshHome()
        if (expired) requestLogin(LoginReason.SessionExpired)
    }

    private fun leaveAuthScreens() {
        while (navController.currentDestination?.route in AUTH_ROUTES) {
            if (navController.previousBackStackEntry == null) return openFreshHome()
            navController.popBackStack()
        }
    }

    private fun openFreshHome() {
        navController.navigate(Screen.Home.route) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    private companion object {
        val AUTH_ROUTES = setOf(
            Screen.Welcome.route, Screen.Login.route, Screen.Verification.ROUTE,
            Screen.ForgotPassword.ROUTE, Screen.ResetPassword.ROUTE, Screen.CompleteProfile.route,
        )
    }
}
