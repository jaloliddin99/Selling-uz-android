package uz.promo.selling.domain.repository

import android.location.Location

interface LocationTracker {
    /** One fix per request. A missing fix leaves the map available for manual selection. */
    suspend fun currentLocation(): Location?
}
