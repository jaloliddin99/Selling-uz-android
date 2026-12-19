package uz.promo.selling.utils

import android.content.Context

/** The one way out of an account: logged out by the user, or by an expired session. */
fun endSession(context: Context) {
    SharedPref.clearAccount()
    FcmTokenSync.sync(context)
}
