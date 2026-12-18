package uz.promo.selling.ui.main.home

import uz.promo.selling.data.remote.models.category.CategoryParent
import uz.promo.selling.domain.repository.BrowseArea
import uz.promo.selling.domain.repository.BrowseQuery

enum class FeedLayout { Grid, List }

data class HomeState(
    val query: BrowseQuery = BrowseQuery(),
    val layout: FeedLayout = FeedLayout.Grid,
    val categories: List<CategoryParent> = emptyList(),
    val loadingCategories: Boolean = true,
    val categoriesFailed: Boolean = false,
    val locating: Boolean = false,
    val favoriteOverrides: Map<Int, Boolean> = emptyMap(),
    val pendingFavorites: Set<Int> = emptySet(),
) {
    fun beginFavorite(id: Int, initial: Boolean): HomeState {
        if (id in pendingFavorites) return this
        return copy(
            favoriteOverrides = favoriteOverrides + (id to !(favoriteOverrides[id] ?: initial)),
            pendingFavorites = pendingFavorites + id,
        )
    }

    fun finishFavorite(id: Int, confirmed: Boolean) = copy(
        favoriteOverrides = favoriteOverrides + (id to confirmed),
        pendingFavorites = pendingFavorites - id,
    )
}

sealed interface HomeIntent {
    data class Category(val id: Int?) : HomeIntent
    data class PriceLimit(val maximum: Int?) : HomeIntent
    data class Favorite(val id: Int, val initial: Boolean) : HomeIntent
    data object ToggleLayout : HomeIntent
    data object Latest : HomeIntent
    data object Nearby : HomeIntent
    data object LocationPicked : HomeIntent
    data object RefreshCategories : HomeIntent
    data object Reset : HomeIntent
}

sealed interface HomeEffect {
    data object ChooseArea : HomeEffect
    data object SignIn : HomeEffect
    data class FavoriteChanged(val saved: Boolean) : HomeEffect
    data object FavoriteFailed : HomeEffect
}

internal fun HomeState.withArea(area: BrowseArea?) = copy(query = query.copy(area = area), locating = false)
