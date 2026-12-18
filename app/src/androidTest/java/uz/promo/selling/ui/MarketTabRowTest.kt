package uz.promo.selling.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uz.promo.selling.ui.theme.OnlineMarketTheme

class MarketTabRowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun compactBarHasFiveLabeledTabsAndRoutesEachTap() {
        val selected = mutableIntStateOf(0)
        val taps = mutableListOf<NavItems.Tab>()
        val expected = listOf(
            NavItems.Home, NavItems.SavedPosts, NavItems.AddProduct, NavItems.Chat, NavItems.Profile,
        )
        compose.setContent {
            OnlineMarketTheme(darkTheme = false) {
                Surface {
                    MarketTabRow(
                        selectedIndex = selected.intValue,
                        highlightIndex = selected.intValue,
                        chatUnread = 0,
                        onTabSelected = {
                            taps.add(it)
                            selected.intValue = expected.indexOf(it)
                        },
                        modifier = Modifier.size(280.dp, 56.dp),
                    )
                }
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tabs = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        tabs.assertCountEquals(expected.size)
        expected.forEachIndexed { index, destination ->
            val title = context.getString(destination.titleRes)
            compose.onAllNodesWithText(title).assertCountEquals(1)
            tabs[index].assertIsDisplayed().assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp).performClick()
            compose.onNodeWithText(title).assertIsSelected()
        }
        compose.runOnIdle { assertEquals(expected, taps) }
    }

    @Test
    fun darkModeDragPreviewPreservesSelectionAndUnreadBadge() {
        val unread = mutableIntStateOf(103)
        compose.setContent {
            OnlineMarketTheme(darkTheme = true) {
                Surface {
                    MarketTabRow(
                        selectedIndex = 0,
                        highlightIndex = 3,
                        chatUnread = unread.intValue,
                        onTabSelected = {},
                        modifier = Modifier.size(280.dp, 56.dp),
                    )
                }
            }
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.onNodeWithText(context.getString(NavItems.Home.titleRes)).assertIsSelected()
        compose.onNodeWithText(context.getString(NavItems.Chat.titleRes)).assertIsNotSelected()
        compose.onNodeWithText("99+").assertIsDisplayed()
        compose.runOnIdle { unread.intValue = 3 }
        compose.onNodeWithText("3").assertIsDisplayed()
        compose.runOnIdle { unread.intValue = 0 }
        compose.onNodeWithText("3").assertDoesNotExist()
    }
}
