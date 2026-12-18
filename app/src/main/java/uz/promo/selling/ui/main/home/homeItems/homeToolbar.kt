package uz.promo.selling.ui.main.home.homeItems

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.promo.selling.R
import uz.promo.selling.domain.repository.BrowseQuery
import uz.promo.selling.ui.theme.MarketForest
import uz.promo.selling.ui.theme.MarketLime
import uz.promo.selling.ui.theme.MarketTag

@Composable
internal fun HomeToolbar(
    query: BrowseQuery,
    onSearch: () -> Unit,
    onMap: () -> Unit,
    onNotifications: () -> Unit,
    onFilters: () -> Unit,
    searchModifier: Modifier,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MarketTag(Modifier.width(32.dp))
            Text("Selling.uz", Modifier.weight(1f).padding(start = 7.dp), color = MaterialTheme.colorScheme.primary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-.8).sp)
            TextButton(onClick = onMap, modifier = Modifier.widthIn(max = 112.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)) {
                Icon(Icons.Outlined.LocationOn, stringResource(R.string.update_location), Modifier.size(17.dp))
                Text(query.area?.let { stringResource(R.string.distance_km, it.radiusKm) }
                    ?: stringResource(R.string.browse_area), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onNotifications) {
                Icon(Icons.Outlined.Notifications, stringResource(R.string.notifications))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                searchModifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .46f))
                    .clickable(role = Role.Button, onClick = onSearch)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.search_hint_default), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onFilters, modifier = Modifier.size(48.dp).background(MarketForest, CircleShape)) {
                BadgedBox(badge = { if (query.maximumPrice != null) Badge() }) {
                    Icon(Icons.Outlined.Tune, stringResource(R.string.filter_title), tint = MarketLime)
                }
            }
        }
    }
}
