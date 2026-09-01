package uz.promo.selling.ui.phone

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import uz.promo.selling.R
import uz.promo.selling.data.remote.ApiInterface
import uz.promo.selling.utils.SharedPref

/**
 * Drives the Telegram phone check.
 *
 * <p>Held by whichever screen offers it rather than owned by one of them: the
 * create-post flow raises it unprompted, the profile screen exposes it as a
 * standing option, and both need the same four states and the same three calls.
 * Plain class, not a view model — the host's [CoroutineScope] is passed in so it
 * dies with the host.
 */
class PhoneVerification(
    private val api: ApiInterface,
    private val context: Context,
    private val scope: CoroutineScope
) {
    var sheetVisible by mutableStateOf(false)
        private set

    /** Flips the sheet from "is this your number?" to code entry. */
    var codeSent by mutableStateOf(false)
        private set

    var sending by mutableStateOf(false)
        private set
    var verifying by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var verified by mutableStateOf(false)
        private set

    /**
     * Whether the number can be reached at all, as far as Telegram knows. Null
     * until asked. Used by the profile screen to hide the row rather than offer
     * a check that cannot succeed.
     */
    var available by mutableStateOf<Boolean?>(null)
        private set

    /** Asked once per session: a second refusal is not a maybe. */
    private var prompted = false

    /**
     * The number the last code went to. The server stores *this* on success -
     * the code proves control of it, not of whatever the account held before -
     * so the cached copy has to follow.
     */
    private var pendingNumber = ""

    /**
     * Raises the sheet if the check is switched on server-side and the number is
     * actually reachable. Silent otherwise — a seller without Telegram is never
     * shown a dead end.
     */
    fun offerOnce() {
        if (prompted || verified) return
        prompted = true
        scope.launch {
            if (refreshAbility()) sheetVisible = true
        }
    }

    /** Opens the sheet on request (the profile row), skipping the once-only gate. */
    fun open() {
        error = null
        codeSent = false
        sheetVisible = true
    }

    fun dismiss() {
        sheetVisible = false
        codeSent = false
        error = null
    }

    /**
     * @return true when the sheet is worth showing. An account with no number at
     *   all still qualifies: the sheet asks for one.
     */
    suspend fun refreshAbility(): Boolean {
        val phone = SharedPref.phoneNumber
        val ability = runCatching {
            api.canVerifyPhone(SharedPref.deviceToken, phone)
        }.getOrNull()?.data ?: return false
        // The server is the authority on this, not our in-memory flag: a check
        // done on another device, or in an earlier run, has to count too.
        if (ability.verified) verified = true
        available = ability.enabled && !ability.verified &&
                (phone.isBlank() || ability.canVerify)
        return available == true
    }

    fun sendCode(phoneNumber: String) {
        sending = true
        error = null
        scope.launch {
            val response = runCatching {
                api.sendPhoneCode(SharedPref.deviceToken, mapOf("phoneNumber" to phoneNumber))
            }.getOrNull()
            sending = false
            if (response?.success == true) {
                pendingNumber = phoneNumber
                codeSent = true
            } else {
                error = response?.message ?: context.getString(R.string.phone_verify_failed)
            }
        }
    }

    fun verify(code: Int, onVerified: () -> Unit = {}) {
        verifying = true
        error = null
        scope.launch {
            val response = runCatching {
                api.verifyPhoneCode(SharedPref.deviceToken, mapOf("code" to code))
            }.getOrNull()
            verifying = false
            if (response?.success == true) {
                verified = true
                if (pendingNumber.isNotBlank()) SharedPref.phoneNumber = pendingNumber
                sheetVisible = false
                codeSent = false
                onVerified()
            } else {
                error = response?.message ?: context.getString(R.string.phone_verify_failed)
            }
        }
    }
}
