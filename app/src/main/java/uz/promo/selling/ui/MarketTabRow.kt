package uz.promo.selling.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.promo.selling.R
import uz.promo.selling.ui.theme.robotoFontFamily

@Composable
internal fun MarketTabRow(
    selectedIndex: Int,
    highlightIndex: Int,
    chatUnread: Int,
    onTabSelected: (NavItems.Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.selectableGroup()) {
        bottomTabs.forEachIndexed { index, tab ->
            // Dragging previews the icon without announcing a new destination until release.
            val highlighted = index == highlightIndex
            val colors = MaterialTheme.colorScheme
            val tint by animateColorAsState(
                if (highlighted) colors.primary else colors.onSurfaceVariant,
                label = "navTint",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = index == selectedIndex,
                        role = Role.Tab,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onTabSelected(tab) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
                    if (tab == NavItems.Chat && chatUnread > 0) {
                        BadgedBox(badge = {
                            Badge { Text(if (chatUnread > 99) "99+" else chatUnread.toString()) }
                        }) {
                            MarketTabIcon(tab, highlighted, tint)
                        }
                    } else {
                        MarketTabIcon(tab, highlighted, tint)
                    }
                }
                Text(
                    text = stringResource(tab.titleRes),
                    fontSize = 10.sp,
                    fontFamily = robotoFontFamily,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                )
            }
        }
    }
}

@Composable
private fun MarketTabIcon(tab: NavItems.Tab, highlighted: Boolean, tint: Color) {
    // The app theme can override the device appearance. Keep the cord visible on either surface.
    if (tab == NavItems.AddProduct) {
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        Image(
            painter = painterResource(if (dark) R.drawable.selling_post_dark else tab.iconRes),
            contentDescription = null,
            modifier = Modifier.size(32.dp, 28.dp),
        )
    } else {
        val scale by animateFloatAsState(if (highlighted) 1.055f else 1f, label = "navIconScale")
        Icon(
            painter = painterResource(if (highlighted) tab.selectedIconRes else tab.iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp).scale(scale),
        )
    }
}
