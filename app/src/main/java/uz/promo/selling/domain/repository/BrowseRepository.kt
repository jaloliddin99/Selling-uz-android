package uz.promo.selling.domain.repository

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import uz.promo.selling.data.remote.models.category.CategoryParent
import uz.promo.selling.data.remote.models.getPublicProducts.Content

data class BrowseArea(val latitude: Double, val longitude: Double, val radiusKm: Int)

data class BrowseQuery(
    val categoryId: Int? = null,
    val area: BrowseArea? = null,
    val maximumPrice: Int? = null,
)

interface BrowseRepository {
    fun listings(query: BrowseQuery): Flow<PagingData<Content>>
    suspend fun categories(): List<CategoryParent>
    suspend fun toggleFavorite(postId: Int): Boolean
    val isSignedIn: Boolean
}

interface BrowseLocation {
    fun selectedArea(): BrowseArea?
    suspend fun deviceArea(): BrowseArea?
}
