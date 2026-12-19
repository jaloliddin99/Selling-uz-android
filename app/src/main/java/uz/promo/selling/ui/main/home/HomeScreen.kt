package uz.promo.selling.ui.main.home

import android.location.Location
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.launch
import uz.promo.selling.ui.auth.prompt.LoginReason
import uz.promo.selling.ui.auth.prompt.ReloadOnSessionChange
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.getPublicProducts.Content
import uz.promo.selling.domain.repository.BrowseArea
import uz.promo.selling.ui.main.home.homeItems.BrowseControls
import uz.promo.selling.ui.main.home.homeItems.BrowseFilters
import uz.promo.selling.ui.main.home.homeItems.HomeToolbar
import uz.promo.selling.ui.main.home.homeItems.ShimmerProductItem

@Composable
fun HomeRoute(
    homeViewModel: HomeViewModel,
    navigateToProduct: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onMapClick: () -> Unit,
    onNotificationClick: () -> Unit,
    searchBarModifier: Modifier,
    postImageModifier: @Composable (Int) -> Modifier,
    onLoginRequired: (LoginReason) -> Unit,
) {
    val state by homeViewModel.state.collectAsStateWithLifecycle()
    val products = homeViewModel.productsFlow.collectAsLazyPagingItems()
    // The feed marks the listings this account has saved.
    ReloadOnSessionChange { products.refresh() }
    val host = remember { SnackbarHostState() }
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val chooseArea by rememberUpdatedState(onMapClick)
    val signIn by rememberUpdatedState(onLoginRequired)

    LaunchedEffect(owner, homeViewModel) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            homeViewModel.effects.collect { effect ->
                when (effect) {
                    HomeEffect.SignIn -> signIn(LoginReason.SaveListing)
                    HomeEffect.ChooseArea -> chooseArea()
                    else -> {
                        val message = when (effect) {
                            is HomeEffect.FavoriteChanged -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (effect.saved) R.string.post_liked else R.string.post_unliked
                            }
                            else -> R.string.browse_like_failed
                        }
                        host.currentSnackbarData?.dismiss()
                        launch { host.showSnackbar(context.getString(message), duration = SnackbarDuration.Short) }
                    }
                }
            }
        }
    }

    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            Column {
                HomeToolbar(state.query, onSearchClick, onMapClick, onNotificationClick,
                    onFilters = { filtersOpen = true }, searchModifier = searchBarModifier)
                BrowseFeed(state, products, homeViewModel::accept, navigateToProduct, postImageModifier, onMapClick, onLoginRequired)
            }
            SnackbarHost(host, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 82.dp))
        }
    }
    if (filtersOpen) {
        BrowseFilters(
            query = state.query,
            onApply = { homeViewModel.accept(HomeIntent.PriceLimit(it)); filtersOpen = false },
            onLocation = { filtersOpen = false; onMapClick() },
            onReset = { homeViewModel.accept(HomeIntent.Reset); filtersOpen = false },
            onDismiss = { filtersOpen = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseFeed(
    state: HomeState,
    products: LazyPagingItems<Content>,
    accept: (HomeIntent) -> Unit,
    onProduct: (Int) -> Unit,
    imageModifier: @Composable (Int) -> Modifier,
    onMap: () -> Unit,
    onLoginRequired: (LoginReason) -> Unit,
) {
    val grid = rememberLazyGridState()
    val refresh = products.loadState.refresh
    val append = products.loadState.append
    val area = state.query.area
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var previousQuery by remember { mutableStateOf(state.query) }
    LaunchedEffect(state.query) {
        if (previousQuery != state.query) {
            previousQuery = state.query
            grid.scrollToItem(0)
        }
    }

    PullToRefreshBox(
        isRefreshing = refresh is LoadState.Loading && products.itemCount > 0,
        onRefresh = { accept(HomeIntent.RefreshCategories); products.refresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Fixed(if (state.layout == FeedLayout.Grid) 2 else 1),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 90.dp + bottom),
        ) {
            item(key = "browse", span = { GridItemSpan(maxLineSpan) }) { BrowseControls(state, accept) { onLoginRequired(LoginReason.SaveSearch) } }
            if (refresh is LoadState.Error) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FeedNotice(R.string.browse_failed, R.string.browse_retry, products::retry)
                }
            } else if (products.itemCount == 0) {
                if (refresh is LoadState.Loading) {
                    items(4) { ShimmerProductItem() }
                } else {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (area != null) FeedNotice(R.string.no_posts_for_location, R.string.update_location, onMap)
                        else FeedNotice(R.string.browse_empty, R.string.filter_reset_all) { accept(HomeIntent.Reset) }
                    }
                }
            }
            items(count = products.itemCount, key = products.itemKey { it.id }) { index ->
                val post = products[index] ?: return@items
                val meters = remember(area, post.latitude, post.longitude) { distanceMeters(area, post) }
                ProductItem(
                    data = post,
                    onItemClicked = onProduct,
                    paddingValues = PaddingValues(0.dp),
                    onItemLongLicked = {},
                    imageModifier = imageModifier(post.id),
                    isLiked = state.favoriteOverrides[post.id] ?: (post.isLiked == true),
                    favoritePending = post.id in state.pendingFavorites,
                    onLikeClicked = { accept(HomeIntent.Favorite(it, post.isLiked == true)) },
                    layout = state.layout,
                    distance = meters?.let {
                        if (it < 1000) stringResource(R.string.distance_m, it)
                        else stringResource(R.string.distance_km, it / 1000)
                    },
                )
            }
            if (append is LoadState.Loading || append is LoadState.Error) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    if (append is LoadState.Error) FeedNotice(R.string.browse_failed, R.string.browse_retry, products::retry)
                    else Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
        }
    }
}

private fun distanceMeters(area: BrowseArea?, post: Content): Int? {
    if (area == null || post.latitude == null || post.longitude == null) return null
    val result = FloatArray(1)
    Location.distanceBetween(area.latitude, area.longitude, post.latitude, post.longitude, result)
    return result.first().toInt()
}

@Composable
private fun FeedNotice(message: Int, action: Int, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(message), textAlign = TextAlign.Center)
        TextButton(onClick = onClick) { Text(stringResource(action)) }
    }
}
