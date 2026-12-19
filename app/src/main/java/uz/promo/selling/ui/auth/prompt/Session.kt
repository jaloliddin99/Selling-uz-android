package uz.promo.selling.ui.auth.prompt

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Changes on every login and logout, so open screens can notice without being rebuilt. */
val LocalSession = staticCompositionLocalOf { 0 }

/** Runs [reload] when the user has logged in or out since this screen last loaded. */
@Composable
fun ReloadOnSessionChange(reload: () -> Unit) {
    val session = LocalSession.current
    val currentReload by rememberUpdatedState(reload)
    var loaded by rememberSaveable { mutableIntStateOf(session) }
    LaunchedEffect(session) {
        if (loaded != session) {
            loaded = session
            currentReload()
        }
    }
}
