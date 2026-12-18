package uz.promo.selling.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import uz.promo.selling.data.paging.ProductsPagingSource
import uz.promo.selling.data.remote.ApiInterface
import uz.promo.selling.domain.repository.BrowseQuery
import uz.promo.selling.domain.repository.BrowseRepository
import uz.promo.selling.domain.repository.NetworkRepository
import uz.promo.selling.utils.SharedPref
import javax.inject.Inject

class DefaultBrowseRepository @Inject constructor(
    private val api: ApiInterface,
    private val network: NetworkRepository,
) : BrowseRepository {
    override val isSignedIn get() = SharedPref.hasValidSession

    override fun listings(query: BrowseQuery) = Pager(
        // The API offsets pages by page * size. Keep the first page the same size as appends.
        config = PagingConfig(pageSize = 20, initialLoadSize = 20, enablePlaceholders = false),
        pagingSourceFactory = {
            ProductsPagingSource(
                apiInterface = api,
                categoryId = query.categoryId,
                toPrice = query.maximumPrice,
                lat = query.area?.latitude,
                lon = query.area?.longitude,
                radius = query.area?.radiusKm,
            )
        },
    ).flow

    override suspend fun categories() =
        network.getAllParentCategories(SharedPref.language).sortedBy { it.position }

    override suspend fun toggleFavorite(postId: Int): Boolean {
        val result = network.likePost(postId, SharedPref.deviceToken, SharedPref.language)
        check(result.success) { result.message }
        return result.data.isLiked
    }
}
