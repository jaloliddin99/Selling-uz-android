package uz.promo.selling.ui.phone

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.promo.selling.R

/**
 * Offers to prove the seller's phone number over Telegram, at the moment they
 * start a listing.
 *
 * <p>Never a gate. "Not now" simply closes it and the post goes ahead with the
 * number unverified — so every exit from this sheet, including a failure, leads
 * back to posting. The only thing verification buys is the badge buyers see,
 * which is why the copy leads with that rather than with security.
 *
 * <p>The number is shown, not typed. The question is "is this yours?", and an
 * editable field asks something else — it invites re-entry of a number the
 * account already holds. So it sits in a box under the title as a statement,
 * with a pencil for the rarer case where the answer is no.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneVerifySheet(
    /** Pre-filled from the account; blank for a Google or Apple sign-up. */
    initialPhone: String,
    isSending: Boolean,
    isVerifying: Boolean,
    /** Set once a code is on its way, which flips the sheet to code entry. */
    codeSent: Boolean,
    error: String?,
    onSendCode: (String) -> Unit,
    onVerify: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    // Digits only throughout: the "+" is presentation, and the column holds it
    // without one.
    var phone by remember { mutableStateOf(initialPhone.filter(Char::isDigit)) }
    var code by remember { mutableStateOf("") }
    // An account with no number has nothing to confirm, so it opens ready to type.
    var editing by remember { mutableStateOf(phone.isBlank()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    if (codeSent) R.string.phone_code_title else R.string.phone_verify_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            if (codeSent) {
                Text(
                    text = stringResource(R.string.phone_code_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                CodeField(code = code, onCodeChange = { code = it })
                // Telegram exposes no way for another app to read the code -
                // no intent, no autofill hook - and Android 15 blocks reading it
                // out of the notification besides. So the round trip is
                // unavoidable; this at least makes it one tap each way.
                OpenTelegramButton()
            } else {
                // Directly under the title: it is the answer to the question the
                // title asks, so nothing goes between them.
                PhoneField(
                    phone = phone,
                    editing = editing,
                    onPhoneChange = { phone = it },
                    onToggleEdit = { editing = !editing }
                )
                Text(
                    text = stringResource(R.string.phone_verify_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (!error.isNullOrBlank()) {
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            val busy = isSending || isVerifying
            Button(
                onClick = { if (codeSent) code.toIntOrNull()?.let(onVerify) else onSendCode(phone) },
                enabled = !busy && (if (codeSent) code.length == 6 else phone.length >= 9),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        stringResource(
                            if (codeSent) R.string.phone_code_confirm
                            else R.string.phone_verify_action
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Always available, at both steps: the seller can leave at any point
            // and still post.
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.phone_verify_skip))
            }
        }
    }
}

/**
 * The number as a statement with a way out, rather than a field to fill in.
 * Reading and editing share one box so the pencil changes what is inside it
 * instead of moving the layout around.
 */
@Composable
private fun PhoneField(
    phone: String,
    editing: Boolean,
    onPhoneChange: (String) -> Unit,
    onToggleEdit: () -> Unit
) {
    val shape = RoundedCornerShape(11.dp)
    val focusRequester = remember { FocusRequester() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "+",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Box(modifier = Modifier.weight(1f).padding(start = 2.dp, top = 14.dp, bottom = 14.dp)) {
            if (editing) {
                BasicTextField(
                    value = phone,
                    onValueChange = { onPhoneChange(it.filter(Char::isDigit).take(15)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                if (phone.isEmpty()) {
                    Text(
                        text = stringResource(R.string.phone_verify_hint),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
            } else {
                Text(
                    text = groupUzbek(phone),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        IconButton(onClick = onToggleEdit) {
            Icon(
                imageVector = if (editing) Icons.Filled.Check else Icons.Filled.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Sends the seller to Telegram to fetch the code.
 *
 * <p>Any Telegram client registers the {@code tg} scheme, so an implicit intent
 * finds whichever one they use without the package-visibility declarations a
 * by-name launch would need. If none is installed the button simply does
 * nothing visible, which is the right outcome: the sheet was only offered
 * because Telegram said it could reach this number.
 */
@Composable
private fun OpenTelegramButton() {
    val context = LocalContext.current
    TextButton(onClick = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("tg://")))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me")))
            }
        }
    }) {
        Text(stringResource(R.string.phone_code_open_telegram))
    }
}

/** The 6 digits, spaced out so they read as a code rather than a number. */
@Composable
private fun CodeField(code: String, onCodeChange: (String) -> Unit) {
    BasicTextField(
        value = code,
        onValueChange = { onCodeChange(it.filter(Char::isDigit).take(6)) },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(vertical = 14.dp),
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            letterSpacing = 8.sp,
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
    )
}

/**
 * "998901234567" -> "998 90 123 45 67". Only for numbers shaped like ours;
 * anything else is left alone rather than grouped wrongly.
 */
private fun groupUzbek(digits: String): String {
    if (digits.length != 12 || !digits.startsWith("998")) return digits
    return "998 ${digits.substring(3, 5)} ${digits.substring(5, 8)} " +
            "${digits.substring(8, 10)} ${digits.substring(10)}"
}
