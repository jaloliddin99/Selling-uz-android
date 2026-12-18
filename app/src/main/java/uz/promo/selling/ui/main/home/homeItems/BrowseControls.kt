package uz.promo.selling.ui.main.home.homeItems

import uz.promo.selling.domain.repository.AlertCriteria
import uz.promo.selling.ui.main.saved.SaveSearchButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import uz.promo.selling.BuildConfig
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.category.CategoryParent
import uz.promo.selling.domain.repository.BrowseQuery
import uz.promo.selling.ui.main.home.FeedLayout
import uz.promo.selling.ui.main.home.HomeIntent
import uz.promo.selling.ui.main.home.HomeState
import uz.promo.selling.ui.theme.MarketInk
import uz.promo.selling.ui.theme.MarketLime
import uz.promo.selling.utils.formatNumberWithSpaces

@Composable
private fun CategoryTile(category: CategoryParent?, selected: Boolean, onSelect: () -> Unit) {
    Column(
        Modifier.width(72.dp).selectable(selected, role = Role.Tab, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier.size(50.dp).clip(RoundedCornerShape(17.dp))
                .background(if (selected) MarketLime else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .46f)),
            contentAlignment = Alignment.Center,
        ) {
            if (category?.image != null) {
                AsyncImage("${BuildConfig.BASE_URL}categories/image/${category.image}", null, Modifier.size(29.dp))
            } else {
                Icon(Icons.Outlined.GridView, null, tint = if (selected) MarketInk else MaterialTheme.colorScheme.primary)
            }
        }
        Text(category?.title ?: stringResource(R.string.all), textAlign = TextAlign.Center,
            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
internal fun BrowseControls(state: HomeState, accept: (HomeIntent) -> Unit, onSignIn: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        when {
            state.loadingCategories && state.categories.isEmpty() -> ShimmerCategoriesRow()
            state.categoriesFailed && state.categories.isEmpty() -> TextButton(
                onClick = { accept(HomeIntent.RefreshCategories) },
            ) { Text(stringResource(R.string.browse_retry)) }
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                item(key = "all") {
                    CategoryTile(null, state.query.categoryId == null) { accept(HomeIntent.Category(null)) }
                }
                items(state.categories, key = { it.id }) { category ->
                    val selected = state.query.categoryId == category.id
                    CategoryTile(category, selected) { accept(HomeIntent.Category(if (selected) null else category.id)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val nearby = state.query.area != null
            FeedTab(stringResource(R.string.browse_latest), !nearby) { accept(HomeIntent.Latest) }
            Spacer(Modifier.width(18.dp))
            if (state.locating) {
                val description = stringResource(R.string.browse_loading_location)
                CircularProgressIndicator(
                    Modifier.size(20.dp).semantics { contentDescription = description },
                    strokeWidth = 2.dp,
                )
            } else {
                FeedTab(stringResource(R.string.browse_nearby), nearby) { accept(HomeIntent.Nearby) }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { accept(HomeIntent.ToggleLayout) }, contentPadding = PaddingValues(4.dp)) {
                val grid = state.layout == FeedLayout.Grid
                Icon(if (grid) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView, null, Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(if (grid) R.string.browse_list else R.string.browse_grid))
            }
        }
        val label = state.categories.firstOrNull { it.id == state.query.categoryId }?.title.orEmpty()
        AlertCriteria.feed(state.query, label)?.let { SaveSearchButton(it, onSignIn) }
        state.query.maximumPrice?.let {
            InputChip(selected = true, onClick = { accept(HomeIntent.PriceLimit(null)) },
                label = { Text(stringResource(R.string.browse_limit) + " · " + formatNumberWithSpaces(it.toString())) },
                trailingIcon = { Text("×") })
        }
    }
}

@Composable
private fun FeedTab(text: String, selected: Boolean, onSelect: () -> Unit) {
    Column(
        Modifier.width(IntrinsicSize.Max).defaultMinSize(minHeight = 48.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onSelect),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, fontSize = 18.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).background(
            if (selected) MarketLime else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(50)))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseFilters(
    query: BrowseQuery,
    onApply: (Int?) -> Unit,
    onLocation: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var maximum by rememberSaveable(query.maximumPrice) { mutableStateOf(query.maximumPrice) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.filter_title), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onReset) { Text(stringResource(R.string.filter_reset_all)) }
            }
            TextButton(onClick = onLocation) {
                Icon(Icons.Outlined.LocationOn, null)
                Text(query.area?.let { stringResource(R.string.filter_km_radius, it.radiusKm) }
                    ?: stringResource(R.string.filter_tap_change_location))
            }
            Text(stringResource(R.string.browse_limit), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf(null, 1_000_000, 10_000_000, 100_000_000).forEach { value ->
                    FilterChip(maximum == value, { maximum = value }, label = {
                        Text(if (value == null) stringResource(R.string.browse_any)
                            else formatNumberWithSpaces(value.toString()))
                    })
                }
            }
            Button(onClick = { onApply(maximum) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MarketLime, contentColor = MarketInk)) {
                Text(stringResource(R.string.txt_apply_filter))
            }
        }
    }
}
