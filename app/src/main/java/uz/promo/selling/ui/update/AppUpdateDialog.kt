package uz.promo.selling.ui.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import uz.promo.selling.R

/**
 * Update prompt. A mandatory one takes no dismissal at all - not the button,
 * not a tap outside, not back - because the point is that this build should no
 * longer be talking to the server.
 */
@Composable
fun AppUpdateDialog(
    state: AppUpdateState,
    onUpdate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!state.mandatory) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !state.mandatory,
            dismissOnClickOutside = !state.mandatory
        ),
        title = {
            Text(
                stringResource(
                    if (state.mandatory) R.string.update_required_title
                    else R.string.update_available_title
                )
            )
        },
        text = {
            Text(
                stringResource(
                    if (state.mandatory) R.string.update_required_body
                    else R.string.update_available_body
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onUpdate(state.storeUrl) }) {
                Text(stringResource(R.string.update_action))
            }
        },
        dismissButton = if (state.mandatory) null else {
            { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) } }
        }
    )
}
