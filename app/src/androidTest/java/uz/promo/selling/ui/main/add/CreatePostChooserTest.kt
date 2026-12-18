package uz.promo.selling.ui.main.add

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uz.promo.selling.R
import uz.promo.selling.ui.TopAppBar
import uz.promo.selling.ui.theme.OnlineMarketTheme

class CreatePostChooserTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun aiAndManualActionsAreIndependentAndReachable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var drafts = 0
        var ai = 0
        var manual = 0
        compose.setContent {
            OnlineMarketTheme {
                Surface {
                    Column {
                        TopAppBar(title = stringResource(R.string.nav_add))
                        CreatePostChooserView(
                            onCreateWithAi = { ai++ }, onCreateManually = { manual++ }, onDrafts = { drafts++ },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText(context.getString(R.string.browse_start)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, ai)
            assertEquals(0, manual)
        }
        compose.onNodeWithText(context.getString(R.string.ai_create_manually_title)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, ai)
            assertEquals(1, manual)
            assertEquals(0, drafts)
        }
        compose.onNodeWithText(context.getString(R.string.library_drafts)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, ai)
            assertEquals(1, manual)
            assertEquals(1, drafts)
        }
    }
}
