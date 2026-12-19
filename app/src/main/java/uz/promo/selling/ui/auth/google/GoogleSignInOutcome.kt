package uz.promo.selling.ui.auth.google

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import uz.promo.selling.utils.localizedError

/** Reports how a Google login ended, once, for every screen that offers the button. */
@Composable
fun GoogleSignInOutcome(
    viewModel: GoogleAuthViewModel,
    onLoggedIn: () -> Unit,
    onProfileIncomplete: () -> Unit,
) {
    val state = viewModel.state.value
    val context = LocalContext.current
    LaunchedEffect(state.result) {
        if (state.result?.status == true) {
            viewModel.consumeOutcome()
            if (state.needsProfile) onProfileIncomplete() else onLoggedIn()
        }
    }
    LaunchedEffect(state.error) {
        if (state.error.isNotBlank()) {
            viewModel.consumeOutcome()
            Toast.makeText(context, localizedError(context, state.error), Toast.LENGTH_LONG).show()
        }
    }
}
