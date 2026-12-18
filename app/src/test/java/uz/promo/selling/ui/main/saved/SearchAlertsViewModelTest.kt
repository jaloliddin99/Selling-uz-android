package uz.promo.selling.ui.main.saved

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.getPublicProducts.Content
import uz.promo.selling.domain.repository.*

@OptIn(ExperimentalCoroutinesApi::class)
class SearchAlertsViewModelTest {
    private val repository = FakeAlerts()
    private lateinit var model: SearchAlertsViewModel
    private val criteria = AlertCriteria("Phone", listOf(53L), "Phones", 41.3, 69.2, 10, 5, 200,
        "2026-01-01", "2027-01-01", "price_asc")

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        model = SearchAlertsViewModel(repository)
    }

    @After fun tearDown() {
        model.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test fun feedRequiresFiltersAndKeepsParentAreaAndPrice() {
        assertNull(AlertCriteria.feed(BrowseQuery(), ""))
        val feed = BrowseQuery(53, BrowseArea(41.3, 69.2, 10), 200)
        assertEquals(AlertCriteria("", listOf(53L), "Phones", 41.3, 69.2, 10, priceMax = 200, browse = true),
            AlertCriteria.feed(feed, "Phones"))
    }

    @Test fun anonymousSaveMakesNoNetworkCallAndRepeatedTapOnlySendsOnce() = runTest {
        repository.isSignedIn = false
        model.accept(AlertIntent.Save(criteria))
        runCurrent()
        assertEquals(0, repository.writes)
        repository.isSignedIn = true
        repeat(2) { model.accept(AlertIntent.Save(criteria)) }
        runCurrent()
        assertEquals(1, repository.writes)
        assertEquals(criteria, model.state.value.saved?.criteria)
        assertFalse(model.state.value.busy)
    }

    @Test fun pauseReopenAndDeleteUseTheOriginalSnapshot() = runTest {
        backgroundScope.launch { model.matches.collect() }
        val row = repository.save(criteria)
        model.accept(AlertIntent.Load)
        runCurrent()
        model.accept(AlertIntent.Toggle(row))
        runCurrent()
        val paused = model.state.value.rows.single()
        assertFalse(paused.enabled)
        model.accept(AlertIntent.Open(paused))
        runCurrent()
        assertEquals(criteria, repository.lastOpen)
        model.accept(AlertIntent.Open(null))
        model.accept(AlertIntent.Remove(paused))
        runCurrent()
        assertTrue(model.state.value.rows.isEmpty())
        assertNull(model.state.value.selected)
    }

    @Test fun limitIsRetryableAndDoesNotClaimSuccess() = runTest {
        repository.atLimit = true
        model.accept(AlertIntent.Save(criteria))
        runCurrent()
        assertNull(model.state.value.saved)
        assertEquals(R.string.alert_limit, model.state.value.error)
        repository.atLimit = false
        model.accept(AlertIntent.Save(criteria))
        runCurrent()
        assertNull(model.state.value.error)
        assertNotNull(model.state.value.saved)
    }

    private class FakeAlerts : SearchAlerts {
        override var isSignedIn = true
        var atLimit = false
        var writes = 0
        var lastOpen: AlertCriteria? = null
        private val rows = mutableMapOf<Long, SavedSearch>()

        override suspend fun list() = rows.values.toList()
        override suspend fun save(criteria: AlertCriteria): SavedSearch {
            writes++
            if (atLimit) throw SearchAlerts.LimitReached()
            return SavedSearch(1L, criteria, true).also { rows[it.id] = it }
        }
        override suspend fun setEnabled(id: Long, enabled: Boolean) =
            rows.getValue(id).copy(enabled = enabled).also { rows[it.id] = it }
        override suspend fun remove(id: Long) { rows.remove(id) }
        override fun results(criteria: AlertCriteria) = flowOf(PagingData.empty<Content>()).also { lastOpen = criteria }
    }
}
