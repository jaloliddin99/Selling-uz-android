package uz.promo.selling.ui.main.saved

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import uz.promo.selling.R
import uz.promo.selling.domain.repository.AlertCriteria
import uz.promo.selling.domain.repository.SavedSearch
import uz.promo.selling.ui.main.home.ProductItem

@Composable
internal fun SaveSearchButton(criteria: AlertCriteria, onSignIn: () -> Unit) {
    val model = hiltViewModel<SearchAlertsViewModel>()
    val state by model.state.collectAsState()
    val signedIn = model.signedIn
    val current = state.takeIf { it.lastRequest == criteria }
    val text = when {
        !signedIn -> R.string.alert_signin
        current?.saved?.enabled == true -> R.string.alert_saved
        current?.saved?.enabled == false -> R.string.alert_paused
        else -> R.string.alert_save
    }
    Column(Modifier.padding(horizontal = 12.dp)) {
        TextButton(
            enabled = !state.busy,
            onClick = { if (signedIn) model.accept(AlertIntent.Save(criteria)) else onSignIn() },
        ) {
            if (state.busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Icon(Icons.Outlined.Notifications, null, Modifier.size(19.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(text))
        }
        current?.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun AlertCriteria.heading() = query.ifBlank { categoryName.ifBlank { stringResource(R.string.all) } }

@Composable
private fun AlertCriteria.details(): String {
    val parts = mutableListOf<String>()
    if (query.isNotBlank() && categoryName.isNotBlank()) parts += categoryName
    radius?.let { parts += stringResource(R.string.distance_km, it) }
    priceMin?.let { parts += stringResource(R.string.alert_from) + " " + "%,d".format(it) }
    priceMax?.let { parts += stringResource(R.string.alert_to) + " " + "%,d".format(it) }
    startDate?.let { parts += "≥ " + it }
    endDate?.let { parts += "≤ " + it }
    return parts.joinToString(" · ")
}

@Composable
fun SearchAlertsRoute(onBack: () -> Unit, onProduct: (Int) -> Unit) {
    val model = hiltViewModel<SearchAlertsViewModel>()
    val state by model.state.collectAsState()
    val selected = state.selected
    var removing by remember { mutableStateOf<SavedSearch?>(null) }
    LaunchedEffect(Unit) { model.accept(AlertIntent.Load) }
    if (selected != null) {
        val close = { model.accept(AlertIntent.Open(null)) }
        BackHandler(onBack = close)
        LibraryPage(selected.criteria.heading(), close) {
            Text(selected.criteria.details(), Modifier.padding(horizontal = 16.dp))
            val posts = model.matches.collectAsLazyPagingItems()
            LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(8.dp)) {
                items(posts.itemCount) { index ->
                    posts[index]?.let { ProductItem(data = it, onItemClicked = onProduct, onItemLongLicked = {}) }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val load = posts.loadState
                    when {
                        load.refresh is LoadState.Error || load.append is LoadState.Error ->
                            TextButton(onClick = posts::retry) { Text(stringResource(R.string.library_retry)) }
                        load.refresh is LoadState.Loading || load.append is LoadState.Loading -> LinearProgressIndicator()
                        posts.itemCount == 0 -> Text(stringResource(R.string.browse_empty), Modifier.padding(16.dp))
                    }
                }
            }
        }
        return
    }

    LibraryPage(stringResource(R.string.library_alerts), onBack) {
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        when {
            !model.signedIn -> Text(stringResource(R.string.alert_signin), Modifier.padding(16.dp))
            state.error != null -> TextButton(onClick = { model.accept(AlertIntent.Load) }) {
                Text(stringResource(requireNotNull(state.error)) + " " + stringResource(R.string.library_retry))
            }
            !state.busy && state.rows.isEmpty() -> Text(stringResource(R.string.alert_empty), Modifier.padding(16.dp))
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.rows, key = { it.id }) { row ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().clickable { model.accept(AlertIntent.Open(row)) }.padding(16.dp)) {
                        Text(row.criteria.heading(), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                        Text(row.criteria.details(), style = MaterialTheme.typography.bodyMedium)
                    }
                    HorizontalDivider()
                    Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (row.enabled) R.string.alert_enabled else R.string.alert_paused),
                            Modifier.weight(1f))
                        Switch(row.enabled, { model.accept(AlertIntent.Toggle(row)) }, enabled = !state.busy)
                        IconButton({ removing = row }, enabled = !state.busy) {
                            Icon(Icons.Outlined.Delete, stringResource(R.string.library_delete))
                        }
                    }
                }
            }
        }
    }
    removing?.let { row ->
        ConfirmRemoval(R.string.alert_remove, { removing = null }) {
            removing = null
            model.accept(AlertIntent.Remove(row))
        }
    }
}
