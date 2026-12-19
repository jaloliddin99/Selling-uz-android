package uz.promo.selling.ui.auth.prompt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.launch
import uz.promo.selling.R
import uz.promo.selling.ui.ApplicationState
import uz.promo.selling.ui.auth.google.GoogleAuthViewModel
import uz.promo.selling.ui.auth.google.GoogleSignInButton
import uz.promo.selling.ui.auth.google.GoogleSignInOutcome
import uz.promo.selling.ui.navigation.Screen
import uz.promo.selling.ui.theme.MarketTag

/** Shows the login sheet over whatever screen the guest is on. */
@Composable
fun LoginSheetHost(appState: ApplicationState) {
    val google = hiltViewModel<GoogleAuthViewModel>()
    val context = LocalContext.current
    // Outside the check below: closing the sheet does not cancel a Google login already under way.
    GoogleSignInOutcome(google, appState::finishLogin, appState::openProfileCompletion)

    val reason = appState.loginPrompt ?: return
    LoginSheet(
        reason = reason,
        busy = google.state.value.isLoading,
        onGoogle = { google.signInWithGoogle(context) },
        onEmail = { appState.openAuthScreen(Screen.Login) },
        onCreateAccount = { appState.openAuthScreen(Screen.Welcome) },
        onDismiss = appState::dismissLogin,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoginSheet(
    reason: LoginReason,
    busy: Boolean,
    onGoogle: () -> Unit,
    onEmail: () -> Unit,
    onCreateAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun closeThen(next: () -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion { next() }
    }
    // A sheet is its own window and would fall back to the language the app was started in.
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
            LoginSheetContent(reason, busy, onGoogle, { closeThen(onEmail) }, { closeThen(onCreateAccount) })
        }
    }
}

@Composable
private fun LoginSheetContent(
    reason: LoginReason,
    busy: Boolean,
    onGoogle: () -> Unit,
    onEmail: () -> Unit,
    onCreateAccount: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MarketTag(Modifier.width(64.dp))
        Text(
            stringResource(reason.title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.login_keep_browsing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(
            onClick = onEmail,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) { Text(stringResource(R.string.login_with_email)) }
        GoogleSignInButton(onClick = onGoogle, enabled = !busy)
        TextButton(onClick = onCreateAccount, enabled = !busy) {
            Text(stringResource(R.string.login_create_account))
        }
    }
}
