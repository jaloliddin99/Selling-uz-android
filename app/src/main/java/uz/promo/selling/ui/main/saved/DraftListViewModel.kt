package uz.promo.selling.ui.main.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import uz.promo.selling.domain.drafts.DraftRef
import uz.promo.selling.domain.drafts.DraftSummary
import uz.promo.selling.domain.drafts.ListingDrafts
import javax.inject.Inject

data class DraftListState(
    val rows: List<DraftSummary> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
)

sealed interface DraftListIntent {
    data object Load : DraftListIntent
    data class Remove(val ref: DraftRef) : DraftListIntent
}

@HiltViewModel
class DraftListViewModel @Inject constructor(private val drafts: ListingDrafts) : ViewModel() {
    private val current = MutableStateFlow(DraftListState())
    val state = current.asStateFlow()

    fun accept(intent: DraftListIntent) {
        if (current.value.loading) return
        current.value = DraftListState(loading = true)
        viewModelScope.launch {
            current.value = try {
                if (intent is DraftListIntent.Remove) drafts.remove(intent.ref)
                DraftListState(rows = drafts.list())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                DraftListState(failed = true)
            }
        }
    }
}
