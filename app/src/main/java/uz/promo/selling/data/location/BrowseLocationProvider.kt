package uz.promo.selling.data.location

import android.app.Application
import kotlinx.coroutines.withTimeoutOrNull
import uz.promo.selling.domain.repository.BrowseArea
import uz.promo.selling.domain.repository.BrowseLocation
import uz.promo.selling.domain.repository.LocationTracker
import uz.promo.selling.utils.SharedPref
import javax.inject.Inject

class BrowseLocationProvider @Inject constructor(
    private val app: Application,
    private val tracker: LocationTracker,
) : BrowseLocation {
    override fun selectedArea(): BrowseArea? {
        if (!SharedPref.hasPickedLocation) return null
        return BrowseArea(
            SharedPref.latitude.toDoubleOrNull() ?: return null,
            SharedPref.longitude.toDoubleOrNull() ?: return null,
            SharedPref.radius,
        )
    }

    override suspend fun deviceArea(): BrowseArea? {
        if (!checkGpsEnabled(app)) return null
        val fix = withTimeoutOrNull(6_000) { tracker.currentLocation() } ?: return null
        return BrowseArea(fix.latitude, fix.longitude, SharedPref.radius)
    }
}
