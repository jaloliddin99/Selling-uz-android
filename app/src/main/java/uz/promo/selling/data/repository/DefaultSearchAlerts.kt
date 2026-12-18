package uz.promo.selling.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import retrofit2.HttpException
import uz.promo.selling.data.paging.SearchPagingSource
import uz.promo.selling.data.remote.ApiInterface
import uz.promo.selling.data.remote.models.GenericModel
import uz.promo.selling.domain.repository.AlertCriteria
import uz.promo.selling.domain.repository.BrowseArea
import uz.promo.selling.domain.repository.BrowseQuery
import uz.promo.selling.domain.repository.BrowseRepository
import uz.promo.selling.domain.repository.SearchAlerts
import uz.promo.selling.utils.SharedPref
import javax.inject.Inject

class DefaultSearchAlerts @Inject constructor(
    private val api: ApiInterface,
    private val browse: BrowseRepository,
) : SearchAlerts {
    override val isSignedIn get() = browse.isSignedIn

    private suspend fun <T> request(block: suspend (String) -> GenericModel<T>): T {
        check(isSignedIn)
        try {
            val result = block(SharedPref.deviceToken)
            check(result.success)
            return result.data
        } catch (error: HttpException) {
            when (error.code()) {
                409 -> throw SearchAlerts.LimitReached()
                404 -> throw SearchAlerts.Unavailable()
                else -> throw error
            }
        }
    }

    override suspend fun list() = request(api::savedSearches)
    override suspend fun save(criteria: AlertCriteria) = request { api.saveSearch(it, criteria) }
    override suspend fun setEnabled(id: Long, enabled: Boolean) = request { api.setSearchEnabled(it, id, enabled) }
    override suspend fun remove(id: Long) {
        check(request { api.removeSearch(it, id) })
    }

    override fun results(criteria: AlertCriteria) = with(criteria) {
        if (criteria.browse) {
            val area = if (lat != null && lon != null && radius != null) BrowseArea(lat, lon, radius) else null
            this@DefaultSearchAlerts.browse.listings(BrowseQuery(categoryIds.firstOrNull()?.toInt(), area, priceMax))
        } else {
            Pager(PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false)) {
                SearchPagingSource(
                    api, query, requireNotNull(lat), requireNotNull(lon), requireNotNull(radius),
                    categoryIds, startDate, endDate, priceMin, priceMax, sort,
                )
            }.flow
        }
    }
}
