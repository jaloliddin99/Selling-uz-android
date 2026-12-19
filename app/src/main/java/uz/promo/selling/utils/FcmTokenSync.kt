package uz.promo.selling.utils

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import uz.promo.selling.data.worker.PushTokenWorker

/**
 * Keeps the server in step with who is logged in on this phone. Must run after every
 * login and logout, and whenever Firebase issues a new token.
 *
 * A job rather than a plain call, so that logging out without internet still stops the
 * old account's notifications once the phone is online again. The job looks at the session
 * when it runs, and a newer one replaces it, so a late logout can't undo a newer login.
 */
object FcmTokenSync {

    fun sync(context: Context) {
        val work = OneTimeWorkRequestBuilder<PushTokenWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(PushTokenWorker.WORK_NAME, ExistingWorkPolicy.REPLACE, work)
    }
}
