package uz.promo.selling.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import uz.promo.selling.data.remote.models.getPublicProducts.Content

data class AlertCriteria(
    val query: String,
    val categoryIds: List<Long>,
    val categoryName: String,
    val lat: Double?,
    val lon: Double?,
    val radius: Int?,
    val priceMin: Int? = null,
    val priceMax: Int? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val sort: String? = null,
    val browse: Boolean = false,
) {
    companion object {
        fun feed(query: BrowseQuery, categoryName: String): AlertCriteria? {
            if (query == BrowseQuery()) return null
            return AlertCriteria(
                query = "", categoryIds = listOfNotNull(query.categoryId?.toLong()),
                categoryName = categoryName.take(200), lat = query.area?.latitude,
                lon = query.area?.longitude, radius = query.area?.radiusKm,
                priceMax = query.maximumPrice, browse = true,
            )
        }
    }
}

data class SavedSearch(val id: Long, val criteria: AlertCriteria, val enabled: Boolean)

interface SearchAlerts {
    val isSignedIn: Boolean
    suspend fun list(): List<SavedSearch>
    suspend fun save(criteria: AlertCriteria): SavedSearch
    suspend fun setEnabled(id: Long, enabled: Boolean): SavedSearch
    suspend fun remove(id: Long)
    fun results(criteria: AlertCriteria): Flow<PagingData<Content>>

    class LimitReached : Exception()
    class Unavailable : Exception()
}
