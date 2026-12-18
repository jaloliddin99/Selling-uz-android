package uz.promo.selling.ui.main.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.promo.selling.domain.repository.BrowseLocation
import uz.promo.selling.domain.repository.BrowseQuery
import uz.promo.selling.domain.repository.BrowseRepository
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: BrowseRepository,
    private val location: BrowseLocation,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeState())
    val state = mutableState.asStateFlow()
    private val events = Channel<HomeEffect>(Channel.BUFFERED)
    val effects = events.receiveAsFlow()

    // Layout, loading and favorite changes must not restart paging.
    @OptIn(ExperimentalCoroutinesApi::class)
    val productsFlow = state.map { it.query }.distinctUntilChanged()
        .flatMapLatest(repository::listings)
        .cachedIn(viewModelScope)

    private var categoriesJob: Job? = null
    private var locationJob: Job? = null

    init { loadCategories() }

    fun accept(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.Category -> mutableState.update {
                it.copy(query = it.query.copy(categoryId = intent.id))
            }
            is HomeIntent.PriceLimit -> mutableState.update {
                it.copy(query = it.query.copy(maximumPrice = intent.maximum))
            }
            is HomeIntent.Favorite -> toggleFavorite(intent)
            HomeIntent.RefreshCategories -> loadCategories()
            HomeIntent.ToggleLayout -> mutableState.update {
                it.copy(layout = if (it.layout == FeedLayout.Grid) FeedLayout.List else FeedLayout.Grid)
            }
            HomeIntent.Nearby -> showNearby()
            HomeIntent.LocationPicked -> {
                locationJob?.cancel()
                val area = location.selectedArea()
                mutableState.update { it.withArea(area) }
            }
            HomeIntent.Latest, HomeIntent.Reset -> {
                locationJob?.cancel()
                mutableState.update {
                    if (intent == HomeIntent.Reset) it.copy(query = BrowseQuery(), locating = false)
                    else it.withArea(null)
                }
            }
        }
    }

    private fun showNearby() {
        if (state.value.locating || state.value.query.area != null) return
        locationJob = viewModelScope.launch {
            mutableState.update { it.copy(locating = true) }
            val area = location.selectedArea() ?: location.deviceArea()
            mutableState.update { it.withArea(area) }
            if (area == null) events.send(HomeEffect.ChooseArea)
        }
    }

    private fun loadCategories() {
        categoriesJob?.cancel()
        categoriesJob = viewModelScope.launch {
            mutableState.update { it.copy(loadingCategories = true, categoriesFailed = false) }
            try {
                val categories = repository.categories()
                mutableState.update { it.copy(categories = categories, loadingCategories = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(loadingCategories = false, categoriesFailed = true) }
            }
        }
    }

    private fun toggleFavorite(intent: HomeIntent.Favorite) {
        val (id, initial) = intent
        if (!repository.isSignedIn) {
            events.trySend(HomeEffect.SignIn)
            return
        }
        if (id in state.value.pendingFavorites) return
        val previous = state.value.favoriteOverrides[id] ?: initial
        mutableState.update { it.beginFavorite(id, initial) }
        viewModelScope.launch {
            try {
                val confirmed = repository.toggleFavorite(id)
                mutableState.update { it.finishFavorite(id, confirmed) }
                events.send(HomeEffect.FavoriteChanged(confirmed))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.finishFavorite(id, previous) }
                events.send(HomeEffect.FavoriteFailed)
            }
        }
    }
}

