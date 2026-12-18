package uz.promo.selling.ui.main.home

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import uz.promo.selling.data.remote.models.category.CategoryParent
import uz.promo.selling.data.remote.models.getPublicProducts.Content
import uz.promo.selling.domain.repository.BrowseArea
import uz.promo.selling.domain.repository.BrowseLocation
import uz.promo.selling.domain.repository.BrowseQuery
import uz.promo.selling.domain.repository.BrowseRepository

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val repository = FakeRepository()
    private val location = FakeLocation()
    private val area = BrowseArea(41.3, 69.2, 10)
    private lateinit var model: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        model = HomeViewModel(repository, location)
    }

    @After
    fun tearDown() {
        model.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun onlyChangesToFiltersRestartPaging() = runTest {
        backgroundScope.launch { model.productsFlow.collect() }
        runCurrent()
        model.accept(HomeIntent.Category(5))
        runCurrent()
        model.accept(HomeIntent.PriceLimit(1_000_000))
        runCurrent()
        location.picked = area
        model.accept(HomeIntent.Nearby)
        runCurrent()
        val combined = BrowseQuery(5, area, 1_000_000)
        assertEquals(combined, model.state.value.query)
        assertEquals(0, location.requests)
        assertEquals(4, repository.queries.size)
        model.accept(HomeIntent.ToggleLayout)
        model.accept(HomeIntent.Category(5))
        model.accept(HomeIntent.Favorite(1, false))
        runCurrent()
        assertEquals(4, repository.queries.size)
        assertEquals(combined, repository.queries.last())
        model.accept(HomeIntent.Latest)
        runCurrent()
        assertEquals(combined.copy(area = null), repository.queries.last())
        model.accept(HomeIntent.Reset)
        runCurrent()
        assertEquals(BrowseQuery(), repository.queries.last())
        assertEquals(FeedLayout.List, model.state.value.layout)
    }

    @Test
    fun selectingLatestCancelsTheOutstandingDeviceFix() = runTest {
        model.accept(HomeIntent.Nearby)
        runCurrent()
        assertTrue(model.state.value.locating)
        model.accept(HomeIntent.Latest)
        location.device.complete(area)
        runCurrent()
        assertFalse(model.state.value.locating)
        assertNull(model.state.value.query.area)
    }

    @Test
    fun noDeviceFixOpensMapAndSelectionKeepsActiveFilters() = runTest {
        model.accept(HomeIntent.Category(7))
        location.device.complete(null)
        model.accept(HomeIntent.Nearby)
        assertEquals(HomeEffect.ChooseArea, model.effects.first())
        location.picked = area
        model.accept(HomeIntent.LocationPicked)
        assertEquals(BrowseQuery(7, area), model.state.value.query)
    }

    @Test
    fun guestIsPromptedWithoutSendingAFavoriteRequest() = runTest {
        repository.isSignedIn = false
        model.accept(HomeIntent.Favorite(17, false))
        assertEquals(HomeEffect.SignIn, model.effects.first())
        runCurrent()
        assertTrue(repository.likes.isEmpty())
        assertTrue(model.state.value.favoriteOverrides.isEmpty())
    }

    @Test
    fun repeatedTapsSendOneRequestAndAFailureRestoresTheOriginalHeart() = runTest {
        repeat(2) { model.accept(HomeIntent.Favorite(42, true)) }
        runCurrent()
        assertEquals(listOf(42), repository.likes)
        assertEquals(false, model.state.value.favoriteOverrides[42])
        repository.likeResult.completeExceptionally(IllegalStateException())
        assertEquals(HomeEffect.FavoriteFailed, model.effects.first())
        assertEquals(true, model.state.value.favoriteOverrides[42])
        assertTrue(model.state.value.pendingFavorites.isEmpty())
    }

    @Test
    fun backendResultOverridesOptimisticFavorite() = runTest {
        model.accept(HomeIntent.Favorite(12, false))
        assertEquals(true, model.state.value.favoriteOverrides[12])
        repository.likeResult.complete(false)
        assertEquals(HomeEffect.FavoriteChanged(false), model.effects.first())
        assertEquals(false, model.state.value.favoriteOverrides[12])
    }

    @Test
    fun categoryFailureIsRetryableAndDoesNotClearAPriceLimit() = runTest {
        repository.failCategories = true
        model.accept(HomeIntent.RefreshCategories)
        model.accept(HomeIntent.PriceLimit(500))
        runCurrent()
        assertTrue(model.state.value.categoriesFailed)
        repository.failCategories = false
        model.accept(HomeIntent.RefreshCategories)
        runCurrent()
        assertFalse(model.state.value.loadingCategories)
        assertFalse(model.state.value.categoriesFailed)
        assertEquals(500, model.state.value.query.maximumPrice)
    }

    private class FakeLocation : BrowseLocation {
        var picked: BrowseArea? = null
        val device = CompletableDeferred<BrowseArea?>()
        var requests = 0

        override fun selectedArea() = picked
        override suspend fun deviceArea(): BrowseArea? {
            requests++
            return device.await()
        }
    }

    private class FakeRepository : BrowseRepository {
        override var isSignedIn = true
        var failCategories = false
        val queries = mutableListOf<BrowseQuery>()
        val likes = mutableListOf<Int>()
        val likeResult = CompletableDeferred<Boolean>()

        override fun listings(query: BrowseQuery) = flowOf(PagingData.empty<Content>()).also { queries += query }
        override suspend fun categories(): List<CategoryParent> {
            check(!failCategories)
            return emptyList()
        }

        override suspend fun toggleFavorite(postId: Int): Boolean {
            likes += postId
            return likeResult.await()
        }
    }
}
