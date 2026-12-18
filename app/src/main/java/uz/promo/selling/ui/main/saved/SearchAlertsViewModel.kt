package uz.promo.selling.ui.main.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.promo.selling.R
import uz.promo.selling.domain.repository.AlertCriteria
import uz.promo.selling.domain.repository.SavedSearch
import uz.promo.selling.domain.repository.SearchAlerts
import javax.inject.Inject

data class AlertsState(
    val rows: List<SavedSearch> = emptyList(),
    val selected: SavedSearch? = null,
    val busy: Boolean = false,
    val error: Int? = null,
    val lastRequest: AlertCriteria? = null,
    val saved: SavedSearch? = null,
)

sealed interface AlertIntent {
    data object Load : AlertIntent
    data class Open(val row: SavedSearch?) : AlertIntent
    data class Save(val criteria: AlertCriteria) : AlertIntent
    data class Toggle(val row: SavedSearch) : AlertIntent
    data class Remove(val row: SavedSearch) : AlertIntent
}

@HiltViewModel
class SearchAlertsViewModel @Inject constructor(private val alerts: SearchAlerts) : ViewModel() {
    private val current = MutableStateFlow(AlertsState())
    val state = current.asStateFlow()
    val signedIn get() = alerts.isSignedIn

    @OptIn(ExperimentalCoroutinesApi::class)
    val matches = state.map { it.selected }.distinctUntilChanged().flatMapLatest { row ->
        if (row == null) flowOf(PagingData.empty()) else alerts.results(row.criteria)
    }.cachedIn(viewModelScope)

    fun accept(intent: AlertIntent) {
        if (intent is AlertIntent.Open) {
            current.update { it.copy(selected = intent.row) }
            return
        }
        if (current.value.busy || !signedIn) return
        current.update { it.copy(busy = true, error = null, saved = null,
            lastRequest = (intent as? AlertIntent.Save)?.criteria) }
        viewModelScope.launch {
            try {
                when (intent) {
                    AlertIntent.Load -> {
                        val rows = alerts.list()
                        current.update { it.copy(rows = rows) }
                    }
                    is AlertIntent.Save -> {
                        val saved = alerts.save(intent.criteria)
                        current.update { it.copy(saved = saved) }
                    }
                    is AlertIntent.Toggle -> {
                        val updated = alerts.setEnabled(intent.row.id, !intent.row.enabled)
                        current.update { state ->
                            state.copy(rows = state.rows.map { if (it.id == updated.id) updated else it })
                        }
                    }
                    is AlertIntent.Remove -> {
                        alerts.remove(intent.row.id)
                        current.update { state -> state.copy(rows = state.rows.filterNot { it.id == intent.row.id }) }
                    }
                    is AlertIntent.Open -> Unit
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = when {
                    error is SearchAlerts.LimitReached -> R.string.alert_limit
                    error is SearchAlerts.Unavailable && current.value.rows.isEmpty() -> R.string.alert_offline
                    else -> R.string.alert_error
                }
                current.update { it.copy(error = message) }
            } finally {
                current.update { it.copy(busy = false) }
            }
        }
    }
}
