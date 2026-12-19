package uz.promo.selling.data.remote

import uz.promo.selling.utils.SharedPref
import javax.inject.Inject

/**
 * Tells the server who this phone's notifications belong to: the logged-in account,
 * or nobody once the user has logged out.
 */
class PushTokenRegistration @Inject constructor(private val api: ApiInterface) {

    suspend fun sync() {
        val token = SharedPref.fcmToken
        // Firebase has not issued one yet; the sync runs again when it does.
        if (token.isBlank()) return
        val body = mapOf("fcmToken" to token)
        if (SharedPref.deviceToken.isBlank()) api.detachFcmToken(body) else api.sendFcmToken(body)
    }
}
