package uz.promo.selling.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException
import uz.promo.selling.data.remote.ApiInterface
import uz.promo.selling.data.remote.models.getPublicProducts.Content
import uz.promo.selling.utils.SharedPref

class ProductsPagingSource(
    private val apiInterface: ApiInterface,
    private val categoryId: Int? = null,
    private val query: String? = null,
    private val startDate: String? = null,
    private val endDate: String? = null,
    private val fromPrice: Int? = null,
    private val toPrice: Int? = null,
    private val sort: String? = null,
    private val lat: Double? = null,
    private val lon: Double? = null,
    private val radius: Int? = null,
) : PagingSource<Int, Content>() {

    override fun getRefreshKey(state: PagingState<Int, Content>): Int? {
        return state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Content> {
        val page = params.key ?: 0
        return try {
            val response = apiInterface.getPublicProducts(
                page = page,
                size = params.loadSize,
                lang = SharedPref.language,
                categoryId = categoryId,
                query = query,
                startDate = startDate,
                endDate = endDate,
                fromPrice = fromPrice,
                toPrice = toPrice,
                sort = sort,
                lat = lat,
                lon = lon,
                radius = radius,
                // Authenticated feed requests get per-post isLiked from the backend.
                token = SharedPref.deviceToken.takeIf { it.isNotEmpty() }
            )
            check(response.success) { response.message }
            val data = response.data
            LoadResult.Page(
                data = data.content,
                prevKey = if (page == 0) null else page - 1,
                nextKey = if (data.last) null else page + 1
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}
