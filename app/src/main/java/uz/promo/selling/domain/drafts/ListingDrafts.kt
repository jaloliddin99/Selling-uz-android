package uz.promo.selling.domain.drafts

import android.net.Uri
import uz.promo.selling.data.remote.models.ai.AiListingDraftResponse
import uz.promo.selling.data.remote.models.leak.ModelLeak
import uz.promo.selling.data.remote.models.post.PostParamDTO
import java.util.UUID

data class DraftRef(val owner: Int, val id: UUID)
data class DraftSummary(val ref: DraftRef, val title: String, val updated: Long)
data class DraftField(val required: Boolean, val valid: Boolean, val value: PostParamDTO)
data class DraftLocation(
    val lat: Double?, val lon: Double?, val name: String, val description: String, val radius: Int,
)

data class DraftForm(
    val title: String,
    val description: String,
    val suggestion: AiListingDraftResponse,
    val schema: ModelLeak?,
    val fields: Map<String, DraftField>,
    val location: DraftLocation?,
    val negotiable: Boolean,
)

data class ListingDraft(val ref: DraftRef, val form: DraftForm, val photos: List<Uri>)

interface ListingDrafts {
    suspend fun list(): List<DraftSummary>
    suspend fun read(id: UUID): ListingDraft
    suspend fun save(existing: DraftRef?, form: DraftForm, photos: List<Uri>): ListingDraft
    suspend fun remove(ref: DraftRef)
    fun owns(ref: DraftRef): Boolean
}
