package uz.promo.selling.ui.main.add

import uz.promo.selling.domain.drafts.DraftRef
import uz.promo.selling.ui.map.MapScreenData
import uz.promo.selling.data.remote.models.ModelSuccess
import uz.promo.selling.data.remote.models.ai.AiListingDraftResponse
import uz.promo.selling.data.remote.models.leak.ModelLeak

internal enum class CreationMode { Ai, Manual }

sealed interface DraftIntent {
    data class PhotosChanged(val photos: List<ImageUrl>) : DraftIntent
    data class Save(val categoryId: Int?, val label: String, val location: MapScreenData?) : DraftIntent
    data class Load(val id: String) : DraftIntent
    data object Leave : DraftIntent
    data object Generate : DraftIntent
    data object EditPhotos : DraftIntent
}

data class AddProductScreenState(
    val isLoading: Boolean = false,
    val draftRef: DraftRef? = null,
    val restoredLocation: MapScreenData? = null,
    val draftBusy: Boolean = false,
    val draftSaved: Boolean = false,
    val draftFailed: Boolean = false,
    val postNewProduct: ModelSuccess? = null,
    val error: String = "",
    val showSuccessDialog: Boolean = false,
    val categoryDetail: ModelLeak? = null,
    val showCameraOrGalleryDialog: Boolean = false,
    val isAiLoading: Boolean = false,
    val aiDraft: AiListingDraftResponse? = null,
    /** Free daily AI quota is spent - show the Premium upsell, not an error. */
    val aiLimitReached: Boolean = false,
)
