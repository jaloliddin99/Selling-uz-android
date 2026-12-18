package uz.promo.selling.ui.main.add

import android.app.Application
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import uz.promo.selling.domain.drafts.ListingDrafts
import uz.promo.selling.domain.drafts.ListingDraft
import java.util.UUID
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import uz.promo.selling.R
import uz.promo.selling.data.remote.models.ai.PriceSuggestionDTO
import uz.promo.selling.data.remote.models.leak.ModelLeak
import uz.promo.selling.data.remote.models.post.PostParamDTO
import uz.promo.selling.domain.repository.ListingPhotoPreparer
import uz.promo.selling.domain.state.Resource
import uz.promo.selling.domain.useCase.CategoryMainUseCase
import uz.promo.selling.domain.useCase.ai.AiListingDraftUseCase
import uz.promo.selling.domain.useCase.ai.AiPriceSuggestionUseCase
import uz.promo.selling.domain.useCase.postNewProduct.PostNewProductUseCase
import uz.promo.selling.domain.useCase.postNewProduct.UpdateProductUseCase
import uz.promo.selling.ui.auth.TextFieldState
import uz.promo.selling.ui.main.add.dynamic.DynamicViewData
import uz.promo.selling.ui.main.add.dynamic.listingFields
import uz.promo.selling.ui.map.MapScreenData
import uz.promo.selling.utils.SharedPref
import java.io.File
import javax.inject.Inject


@HiltViewModel
class AddProductScreenViewModel @Inject constructor(
    private val postNewProductUseCase: PostNewProductUseCase,
    private val updateProductUseCase: UpdateProductUseCase,
    private val application: Application,
    private val categoryMainUseCase: CategoryMainUseCase,
    private val drafts: ListingDrafts,
    private val photoPreparer: ListingPhotoPreparer,
    private val aiListingDraftUseCase: AiListingDraftUseCase,
    private val aiPriceSuggestionUseCase: AiPriceSuggestionUseCase,
    private val apiInterface: uz.promo.selling.data.remote.ApiInterface,
) : AndroidViewModel(application) {


    var currentStep by mutableStateOf(1)
        private set

    fun goToNextStep() {
        if (currentStep < 3) currentStep++
    }

    fun goToPreviousStep() {
        if (currentStep > 1) currentStep--
    }

    var titleValue: TextFieldState by mutableStateOf(ProductTitleState())
    fun setTitle(newValue: TextFieldState) {
        titleValue = newValue
    }

    var descriptionVM: TextFieldState by mutableStateOf(ProductDescriptionState())
    fun setDescription(newValue: TextFieldState) {
        descriptionVM = newValue
    }

    private var photos by mutableStateOf<List<ImageUrl>>(emptyList())
    val imageList: List<ImageUrl> get() = photos

    fun setImageList(newItem: List<ImageUrl>) {
        photos = newItem.toList()
    }

    fun accept(intent: DraftIntent) {
        if (state.value.isAiLoading || state.value.draftBusy || state.value.isLoading) return
        when (intent) {
            is DraftIntent.Load -> loadDraft(intent.id)
            is DraftIntent.Save -> saveDraft(intent)
            DraftIntent.Leave -> {
                if (state.value.draftRef != null) {
                    clearStoredValues()
                    negotiable = false
                    _state.value = AddProductScreenState()
                }
            }
            is DraftIntent.PhotosChanged -> setImageList(intent.photos)
            DraftIntent.Generate -> generateDraftFromImages(photos)
            DraftIntent.EditPhotos -> _state.value = state.value.copy(aiDraft = null, error = "")
        }
    }

    private var feedback: Job? = null

    private fun draftOperation(block: suspend () -> Unit) {
        feedback?.cancel()
        _state.value = state.value.copy(draftBusy = true, draftSaved = false, draftFailed = false)
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = state.value.copy(draftFailed = true)
            } finally {
                _state.value = state.value.copy(draftBusy = false)
            }
        }
    }

    private fun saveDraft(intent: DraftIntent.Save) = draftOperation {
        val saved = drafts.save(state.value.draftRef, snapshot(intent), photos.map { it.uri })
        // Old revision files and picker grants can go away after a save.
        usePhotos(saved)
        _state.value = state.value.copy(draftRef = saved.ref, draftSaved = true)
        feedback = viewModelScope.launch {
            delay(3000)
            _state.value = state.value.copy(draftSaved = false)
        }
    }

    private fun usePhotos(draft: ListingDraft) {
        setImageList(draft.photos.map { ImageUrl(isFromCamera = false, uri = it, fakeUri = it) })
    }

    private fun loadDraft(id: String) {
        if (state.value.draftRef?.id?.toString() == id) return
        draftOperation {
            val draft = drafts.read(UUID.fromString(id))
            val form = draft.form
            titleValue.text = form.title
            descriptionVM.text = form.description
            dynamicViewData = form.fields.mapValues { it.value.toDynamicField() }
            dynamicViewDataCategoryId = form.schema?.id
            negotiable = form.negotiable
            usePhotos(draft)
            _state.value = state.value.copy(
                draftRef = draft.ref, restoredLocation = form.location?.toMap(),
                categoryDetail = form.schema, aiDraft = form.suggestion,
            )
        }
    }

    // Dynamic category-field values (AI pre-fills + user edits). Held in the VM
    // so navigating away mid-flow (map / category picker) doesn't wipe them —
    // the composables' own state dies with their composition.
    var dynamicViewData by mutableStateOf(mapOf<String, DynamicViewData>())
    // The category detail id dynamicViewData was built for; a different id means
    // the fields must be rebuilt for the new category.
    private var dynamicViewDataCategoryId: Int? = null


    private fun clearStoredValues() {
        currentStep = 1
        setTitle(ProductTitleState())
        setDescription(ProductDescriptionState())
        setImageList(listOf())
        dynamicViewData = emptyMap()
        dynamicViewDataCategoryId = null
    }


    private val _state = mutableStateOf(AddProductScreenState())
    val state: State<AddProductScreenState> = _state


    private var categoryJob: Job? = null

    fun loadCategoryDetails(categoryId: Int) {
        state.value.categoryDetail?.takeIf { it.id == categoryId }?.let {
            initializeFields(it)
            return
        }
        categoryJob?.cancel()
        _state.value = state.value.copy(categoryDetail = null, error = "")
        categoryJob = categoryMainUseCase.invoke(
            categoryId = categoryId
        ).onEach { result ->
            when (result) {
                // copy() (not a fresh state) so the AI draft / loading flags survive
                // loading a category's detail in the AI review flow.
                is Resource.Success -> {
                    result.data?.let(::initializeFields)
                    _state.value = _state.value.copy(
                        categoryDetail = result.data,
                        isLoading = false
                    )
                }

                is Resource.Error -> {
                    _state.value = _state.value.copy(
                        error = result.message ?: "An unexpected error occurred",
                        isLoading = false
                    )
                }

                is Resource.Loading -> {
                    _state.value = _state.value.copy(isLoading = true)
                }
            }
        }.launchIn(viewModelScope)
    }


    private fun initializeFields(detail: ModelLeak) {
        if (dynamicViewDataCategoryId == detail.id && dynamicViewData.isNotEmpty()) return
        dynamicViewData = listingFields(detail.parameters, state.value.aiDraft?.postParams.orEmpty())
        dynamicViewDataCategoryId = detail.id
    }

    fun postNewProduct(
        token: String = SharedPref.deviceToken,
        titleProduct: String,
        descriptionProduct: String,
        categoryId: Int,
        images: List<ImageUrl>,
        mapData: MapScreenData,
        postParams: List<PostParamDTO>
    ) {
        // Same instant-feedback + double-tap guard as generateDraftFromImages:
        // compression runs before the network call, so without this the button
        // looks unresponsive and repeated taps create duplicate posts.
        if (state.value.isLoading || state.value.draftBusy) return
        val draft = state.value.draftRef
        if (draft != null && !drafts.owns(draft)) {
            _state.value = state.value.copy(draftFailed = true)
            return
        }
        _state.value = _state.value.copy(isLoading = true, error = "")
        viewModelScope.launch {
            val fileParts: List<MultipartBody.Part> = compressImagesToParts(images)
            if (fileParts.isEmpty() || fileParts.size != images.size) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = application.getString(R.string.couldnt_read_images)
                )
                return@launch
            }
            val postParamsRequestBody = createPostParamsRequestBody(postParams)

            postNewProductUseCase(
                token,
                titleProduct,
                descriptionProduct,
                categoryId.toLong(),
                mapData.lat ?: 0.0,
                mapData.lon ?: 0.0,
                mapData.addressName,
                mapData.addressDescription,
                draft?.owner ?: SharedPref.userId,
                negotiable,
                fileParts,
                postParamsRequestBody
            ).onEach { result ->
                when (result) {
                    is Resource.Success -> {
                        if (draft != null) {
                            try {
                                drafts.remove(draft)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                // A local cleanup error must never cause a duplicate submission.
                                _state.value = state.value.copy(draftFailed = true)
                            }
                        }
                        clearStoredValues()
                        _state.value = _state.value.copy(
                            isLoading = false,
                            postNewProduct = result.data,
                            showSuccessDialog = true
                        )
                    }

                    is Resource.Error -> {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            error = result.message ?: "An unexpected error occurred"
                        )
                    }

                    is Resource.Loading -> {
                        _state.value = _state.value.copy(isLoading = true, error = "")
                    }
                }
            }.launchIn(viewModelScope)
        }
    }

    // True once an edit seed has been applied, so returning from the map or category
    // screen doesn't overwrite the user's in-progress changes with the original post.
    var editSeeded by mutableStateOf(false)
        private set

    /** Loads an existing post's values into the wizard. Applied once per edit session. */
    fun seedFromEdit(init: EditPostInit) {
        if (editSeeded) return
        editSeeded = true
        titleValue.text = init.title
        descriptionVM.text = init.description
        dynamicViewData = init.params
        dynamicViewDataCategoryId = init.category.id
        // The post's current photos go into the same list as newly picked ones, so
        // the picker shows them and the user can remove any of them.
        setImageList(init.existingImages)
    }

    /**
     * Saves changes to an existing post. Unlike [postNewProduct], an empty [images]
     * list is allowed — the server keeps the post's current photos when no files
     * are uploaded.
     */
    fun updateProduct(
        postId: Int,
        token: String = SharedPref.deviceToken,
        titleProduct: String,
        descriptionProduct: String,
        categoryId: Int,
        images: List<ImageUrl>,
        mapData: MapScreenData,
        postParams: List<PostParamDTO>
    ) {
        if (_state.value.isLoading) return
        _state.value = _state.value.copy(isLoading = true, error = "")
        viewModelScope.launch {
            // Photos already on the server are kept by id, never re-uploaded — only
            // newly picked local ones are compressed and sent.
            val (existing, freshlyPicked) = images.partition { it.existingId != null }
            val keepImageIds = existing.mapNotNull { it.existingId?.toLong() }
            val fileParts: List<MultipartBody.Part> = compressImagesToParts(freshlyPicked)
            val postParamsRequestBody = createPostParamsRequestBody(postParams)

            updateProductUseCase(
                token,
                postId.toLong(),
                titleProduct,
                descriptionProduct,
                categoryId.toLong(),
                mapData.lat ?: 0.0,
                mapData.lon ?: 0.0,
                mapData.addressName,
                mapData.addressDescription,
                fileParts,
                keepImageIds,
                negotiable,
                postParamsRequestBody
            ).onEach { result ->
                when (result) {
                    is Resource.Success -> {
                        clearStoredValues()
                        editSeeded = false
                        _state.value = _state.value.copy(
                            isLoading = false,
                            postNewProduct = result.data,
                            showSuccessDialog = true
                        )
                    }

                    is Resource.Error -> {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            error = result.message ?: "An unexpected error occurred"
                        )
                    }

                    is Resource.Loading -> {
                        _state.value = _state.value.copy(isLoading = true, error = "")
                    }
                }
            }.launchIn(viewModelScope)
        }
    }

    private fun createPostParamsRequestBody(postParams: List<PostParamDTO>): RequestBody {
        val json = Gson().toJson(postParams)
        return json.toRequestBody("application/json".toMediaTypeOrNull())
    }

    private fun generateDraftFromImages(
        images: List<ImageUrl>,
        token: String = SharedPref.deviceToken,
        lang: String = SharedPref.language.ifBlank { "uz" },
    ) {
        if (images.isEmpty()) return
        // Flip the loading state BEFORE the (slow) image compression so the
        // button shows progress instantly, and ignore taps while a generation
        // is already running — otherwise impatient re-taps start duplicate jobs.
        if (_state.value.isAiLoading) return
        _state.value = _state.value.copy(isAiLoading = true, error = "", aiLimitReached = false)
        viewModelScope.launch {
            val fileParts = compressImagesToParts(images)
            // Every picked image failed to read — bail out with a clear message
            // instead of letting OkHttp throw "Multipart body must have at least
            // one part."
            if (fileParts.isEmpty()) {
                _state.value = _state.value.copy(
                    isAiLoading = false,
                    error = application.getString(R.string.couldnt_read_images)
                )
                return@launch
            }
            aiListingDraftUseCase(token, fileParts, lang).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _state.value = _state.value.copy(isAiLoading = true, error = "")
                    }

                    is Resource.Success -> {
                        val envelope = result.data
                        val response = envelope?.data
                        // Backend returns HTTP 200 with success=false for quota/disabled.
                        if (envelope?.success == true && response?.draft != null) {
                            response.draft.title?.let { titleValue.text = it }
                            response.draft.description?.let { descriptionVM.text = it }
                            // A fresh generation may use the same category but a different item.
                            dynamicViewData = emptyMap()
                            dynamicViewDataCategoryId = null
                            _state.value = _state.value.copy(isAiLoading = false, aiDraft = response)
                        } else {
                            _state.value = _state.value.copy(
                                isAiLoading = false,
                                error = envelope?.message ?: application.getString(R.string.something_went_wrong),
                                aiLimitReached = envelope?.code == "AI_LIMIT_REACHED"
                            )
                        }
                    }

                    is Resource.Error -> {
                        _state.value = _state.value.copy(
                            isAiLoading = false,
                            error = result.message ?: "An unexpected error occurred"
                        )
                    }
                }
            }
        }
    }

    /**
     * Whether the server has the negotiable-price feature switched on. Read at
     * screen open; false until it answers, so a slow config call hides the
     * option rather than showing one the server would reject.
     */
    var negotiableEnabled by mutableStateOf(false)
        private set

    /** The seller's choice. Ignored entirely while [negotiableEnabled] is false. */
    var negotiable by mutableStateOf(false)
        private set

    fun onNegotiableChange(value: Boolean) {
        negotiable = value
    }

    fun loadFeatureFlags() {
        viewModelScope.launch {
            runCatching { apiInterface.getAppConfig() }
                .getOrNull()
                ?.data
                ?.features
                ?.get("negotiable_price")
                ?.let { negotiableEnabled = it }
        }
    }

    /**
     * The Telegram check, offered when the seller starts a listing. Never a
     * gate: dismissing it publishes with the number unverified.
     */
    val phone by lazy {
        uz.promo.selling.ui.phone.PhoneVerification(apiInterface, application, viewModelScope)
    }

    /** Closes the Premium upsell without retrying. */
    fun dismissAiLimit() {
        _state.value = _state.value.copy(aiLimitReached = false, error = "")
    }

    private suspend fun compressImagesToParts(images: List<ImageUrl>) =
        photoPreparer.prepare(images.map { it.uri })

    /**
     * Fetches a SQL-percentile price suggestion for the category (no AI cost).
     * Delivers the DTO on success (envelope.success && data != null), or null on
     * any error / disabled response so the caller can show a fallback message.
     */
    fun suggestPrice(
        categoryId: Long,
        currency: String?,
        onResult: (PriceSuggestionDTO?) -> Unit
    ) {
        viewModelScope.launch {
            aiPriceSuggestionUseCase(categoryId, currency).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val envelope = result.data
                        onResult(envelope?.takeIf { it.success }?.data)
                    }

                    is Resource.Error -> onResult(null)

                    is Resource.Loading -> { /* local loading handled in the UI */ }
                }
            }
        }
    }

    fun updateShowSuccessDialog(show: Boolean) {
        _state.value = _state.value.copy(showSuccessDialog = show)
    }

    fun updateSHowCameraOrGallery(show: Boolean) {
        _state.value = _state.value.copy(showCameraOrGalleryDialog = show)
    }

}

fun getRealPathFromURI(contentURI: Uri, application: Application): String? {
    val filePath: String?
    val cursor = application.contentResolver.query(contentURI, null, null, null, null)
    if (cursor == null) {
        filePath = contentURI.path
    } else {
        cursor.moveToFirst()
        val idx = cursor.getColumnIndex(MediaStore.Images.ImageColumns.DATA)
        filePath = cursor.getString(idx)
        cursor.close()
    }
    return filePath
}

val File.size get() = if (!exists()) 0.0 else length().toDouble()
val File.sizeInKb get() = size / 1024
