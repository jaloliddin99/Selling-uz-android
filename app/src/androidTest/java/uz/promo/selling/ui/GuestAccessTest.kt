package uz.promo.selling.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import uz.promo.selling.R
import uz.promo.selling.ui.auth.prompt.LoginReason
import uz.promo.selling.ui.auth.prompt.LoginSheet
import uz.promo.selling.ui.main.profile.GuestProfile
import uz.promo.selling.ui.navigation.Screen
import uz.promo.selling.ui.theme.OnlineMarketTheme

class GuestAccessTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var app: ApplicationState
    private var loggedIn = false
    private val route get() = app.navController.currentDestination?.route

    private fun text(id: Int) = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun start() {
        compose.setContent {
            val controller = rememberNavController()
            app = ApplicationState(controller) { loggedIn }
            NavHost(controller, Screen.Home.route) {
                listOf(
                    Screen.Home.route, Screen.SavedPosts.route, Screen.AddProduct.route, Screen.Chat.route,
                    Screen.Profile.route, Screen.Notifications.route, Screen.Login.route, Screen.Welcome.route,
                    Screen.CompleteProfile.route, Screen.Verification.ROUTE, Screen.ProductDetails.ROUTE,
                ).forEach { composable(it) { Text("screen") } }
            }
        }
        compose.waitForIdle()
    }

    private fun onUi(action: () -> Unit) {
        compose.runOnUiThread(action)
        compose.waitForIdle()
    }

    private fun logIn() = onUi { loggedIn = true; app.finishLogin() }

    @Test
    fun protectedTabsAskOverHomeAndProfileOpensForGuests() {
        start()
        mapOf(
            NavItems.SavedPosts to LoginReason.MyStuff,
            NavItems.AddProduct to LoginReason.PostAd,
            NavItems.Chat to LoginReason.Chats,
            NavItems.Notifications to LoginReason.Notifications,
        ).forEach { (item, reason) ->
            onUi { app.navigateToTopLevelDestination(item) }
            assertEquals(reason, app.loginPrompt)
            assertEquals(Screen.Home.route, route)
            onUi(app::dismissLogin)
        }
        onUi { app.navigateToTopLevelDestination(NavItems.Profile) }
        assertNull(app.loginPrompt)
        assertEquals(Screen.Profile.route, route)
    }

    @Test
    fun loginContinuesToTheWantedTab() {
        start()
        onUi { app.navigateToTopLevelDestination(NavItems.Chat) }
        logIn()
        assertNull(app.loginPrompt)
        assertEquals(Screen.Chat.route, route)
    }

    @Test
    fun emailRegistrationReturnsToTheListingItStartedFrom() {
        start()
        onUi { app.navController.navigate(Screen.ProductDetails(7).route) }
        onUi { app.requestLogin(LoginReason.MessageSeller) }
        onUi { app.openAuthScreen(Screen.Login) }
        assertNull(app.loginPrompt)
        onUi { app.navController.navigate(Screen.Welcome.route) }
        onUi { app.navController.navigate(Screen.Verification("a@b.uz").route) }
        logIn()
        assertEquals(Screen.ProductDetails.ROUTE, route)
    }

    @Test
    fun googleAccountWithoutAPhoneCompletesItFirstThenContinues() {
        start()
        onUi { app.navigateToTopLevelDestination(NavItems.AddProduct) }
        onUi { loggedIn = true; app.openProfileCompletion() }
        assertNull(app.loginPrompt)
        assertEquals(Screen.CompleteProfile.route, route)
        logIn()
        assertEquals(Screen.AddProduct.route, route)
    }

    @Test
    fun loggingOutKeepsTheAppOpenAndAnExpiredSessionOffersLogin() {
        loggedIn = true
        start()
        onUi { app.navigateToTopLevelDestination(NavItems.Chat) }
        val session = app.session
        onUi { loggedIn = false; app.finishLogout() }
        assertEquals(Screen.Home.route, route)
        assertNull(app.loginPrompt)
        assertEquals(session + 1, app.session)
        onUi { app.finishLogout(expired = true) }
        assertEquals(Screen.Home.route, route)
        assertEquals(LoginReason.SessionExpired, app.loginPrompt)
    }

    @Test
    fun sheetSaysWhyAndOffersEveryWayIn() {
        val taps = mutableListOf<String>()
        compose.setContent {
            OnlineMarketTheme(darkTheme = false) {
                LoginSheet(
                    LoginReason.PostAd, busy = false, onGoogle = { taps += "google" },
                    onEmail = { taps += "email" }, onCreateAccount = { taps += "create" }, onDismiss = {},
                )
            }
        }
        compose.onNodeWithText(text(R.string.login_reason_post)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.login_create_account)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.sign_in_with_google)).performClick()
        compose.onNodeWithText(text(R.string.login_with_email)).performClick()
        compose.waitForIdle()
        assertEquals(listOf("google", "email"), taps)
    }

    @Test
    fun guestProfileOffersSettingsAndSupportButNothingThatNeedsAnAccount() {
        val taps = mutableListOf<String>()
        compose.setContent {
            OnlineMarketTheme(darkTheme = false) {
                GuestProfile(
                    onLogin = { taps += "login" }, onAppearance = { taps += "theme" },
                    onNotificationSettings = { taps += "notifications" }, onHelp = { taps += "help" },
                    onLanguageChanged = {},
                )
            }
        }
        compose.onNodeWithText(text(R.string.app_language)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.login_action)).performClick()
        compose.onNodeWithText(text(R.string.change_theme)).performClick()
        compose.onNodeWithText(text(R.string.notif_settings)).performClick()
        compose.onNodeWithText(text(R.string.technical_assistance)).performClick()
        assertEquals(listOf("login", "theme", "notifications", "help"), taps)
        compose.onNodeWithText(text(R.string.update_profile)).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.logout)).assertDoesNotExist()
    }
}
