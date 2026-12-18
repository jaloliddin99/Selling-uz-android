package uz.promo.selling.data.location

import android.app.Application
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import uz.promo.selling.domain.repository.LocationTracker
import uz.promo.selling.utils.hasPermissionForLocation
import javax.inject.Inject
import kotlin.coroutines.resume

class DefaultLocationTracker @Inject constructor(
    private val locationClient: FusedLocationProviderClient,
    private val application: Application,
) : LocationTracker {
    override suspend fun currentLocation(): Location? {
        if (!application.hasPermissionForLocation()) return null
        return suspendCancellableCoroutine { continuation ->
            // The map and the feed can request a fix independently, even during navigation.
            val source = CancellationTokenSource()
            continuation.invokeOnCancellation { source.cancel() }
            try {
                locationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, source.token)
                    .addOnCompleteListener { result ->
                        continuation.resume(if (result.isSuccessful) result.result else null)
                    }
            } catch (_: SecurityException) {
                // Location access may have been withdrawn after the permission check.
                continuation.resume(null)
            }
        }
    }
}
