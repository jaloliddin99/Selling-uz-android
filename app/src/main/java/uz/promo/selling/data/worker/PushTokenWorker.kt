package uz.promo.selling.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import uz.promo.selling.data.remote.PushTokenRegistration

@HiltWorker
class PushTokenWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val registration: PushTokenRegistration
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        registration.sync()
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
    }

    companion object {
        const val WORK_NAME = "push_token_sync"
        private const val MAX_RETRIES = 8
    }
}
