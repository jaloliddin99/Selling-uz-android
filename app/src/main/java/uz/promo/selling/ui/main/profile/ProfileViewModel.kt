package uz.promo.selling.ui.main.profile

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.app.Application
import android.widget.Toast
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.zelory.compressor.Compressor
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import uz.promo.selling.R
import uz.promo.selling.data.local.SearchHistoryDao
import uz.promo.selling.domain.state.Resource
import uz.promo.selling.domain.useCase.GetProfileUseCase
import uz.promo.selling.ui.main.add.ImageUrl
import uz.promo.selling.ui.main.add.getRealPathFromURI
import uz.promo.selling.ui.main.add.sizeInKb
import uz.promo.selling.ui.main.home.GetProfileState
import uz.promo.selling.utils.FileManager.getFileFromUri
import uz.promo.selling.utils.SharedPref
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getProfileUseCase: GetProfileUseCase,
    private val searchHistoryDao: SearchHistoryDao,
    private val apiInterface: uz.promo.selling.data.remote.ApiInterface,
    private val application: Application
) : AndroidViewModel(application)  {

    /**
     * True while a deletion request is awaiting review. The account keeps
     * working meanwhile, so this only changes what the profile screen offers:
     * withdraw rather than request again.
     */
    var deletionPending by mutableStateOf(false)
        private set

    /**
     * The standing offer to prove the account's number, as opposed to the
     * prompt the create-post flow raises. Same states, same calls.
     */
    val phone by lazy {
        uz.promo.selling.ui.phone.PhoneVerification(apiInterface, application, viewModelScope)
    }

    /**
     * True once the server says the number is proved. Read from the profile
     * response, then kept in step with a verification done on this screen.
     */
    var phoneVerified by mutableStateOf(false)
        private set

    /** Decides whether the profile even offers the row. */
    fun refreshPhoneAbility() {
        viewModelScope.launch { phone.refreshAbility() }
    }

    fun refreshDeletionRequest() {
        viewModelScope.launch {
            runCatching {
                apiInterface.getAccountDeletionRequest(SharedPref.deviceToken)
            }.getOrNull()?.let { response ->
                deletionPending = response.data.pending
            }
        }
    }

    fun requestAccountDeletion(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                apiInterface.requestAccountDeletion(SharedPref.deviceToken)
            }.getOrNull()?.success == true
            if (ok) deletionPending = true
            onDone(ok)
        }
    }

    fun withdrawAccountDeletion(onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                apiInterface.withdrawAccountDeletion(SharedPref.deviceToken)
            }.getOrNull()?.success == true
            if (ok) deletionPending = false
            onDone(ok)
        }
    }

    /**
     * Wipes device-local data belonging to the signing-out user. `SharedPref.clearAccount()`
     * only covers preferences — the Room search history is separate and would
     * otherwise show the previous account's searches to whoever logs in next.
     */
    fun clearLocalUserData() {
        viewModelScope.launch {
            runCatching { searchHistoryDao.clearAll() }
        }
    }



    private val _state = mutableStateOf(GetProfileState())
    val state: State<GetProfileState> = _state

    fun refresh(){
        if (SharedPref.deviceToken.isBlank()) {
            _state.value = GetProfileState()
            return
        }
        getProfile(
            token = SharedPref.deviceToken,
        )
    }

    init {
        refresh()
    }

    private fun getProfile(
        token: String,
    ) {
        getProfileUseCase(
            token,
        ).onEach { result ->
            when (result) {
                is Resource.Success -> {
                    SharedPref.userId = result.data?.data?.id ?: -1
                    // Cached so the verification sheet at post creation opens
                    // pre-filled instead of asking for a number the account
                    // already has.
                    SharedPref.phoneNumber = result.data?.data?.phoneNumber.orEmpty()
                    phoneVerified = result.data?.data?.phoneVerified == true
                    _state.value = GetProfileState(getProfile = result.data?.data)
                }

                is Resource.Error -> {
                    _state.value = GetProfileState(
                        error = result.message ?: "An unexpected error occured"
                    )
                }

                is Resource.Loading -> {
                    _state.value = GetProfileState(isLoading = true)
                }
            }
        }.launchIn(viewModelScope)
    }


    fun updateProfileImage(
        photoUri: ImageUrl,
    ){
        val contentResolver = application.contentResolver

        val builder: MultipartBody.Builder =
            MultipartBody.Builder().setType(MultipartBody.FORM)

        viewModelScope.launch {
            if (!photoUri.isFromCamera) {
                getRealPathFromURI(photoUri.uri, application)?.let { photoPath ->
                    val file = File(photoPath)
                    val compressedImageFile = Compressor.compress(application, file)
                    if (compressedImageFile.sizeInKb > 1000) {
                        Toast.makeText(
                            application,
                            application.getString(R.string.selectet_image_size),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@launch
                    }
                    if (compressedImageFile.exists()) {
                        builder.addFormDataPart(
                            "file",
                            compressedImageFile.name,
                            RequestBody.create(
                                "image/*".toMediaTypeOrNull(),
                                compressedImageFile
                            )
                        )
                    }
                }
            } else {
                contentResolver.getFileFromUri(photoUri.uri, application)?.let { file ->
                    val compressedImageFile = Compressor.compress(application, file)
                    if (compressedImageFile.sizeInKb > 1000) {
                        Toast.makeText(
                            application,
                            application.getString(R.string.selectet_image_size),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@launch
                    }
                    if (compressedImageFile.exists()) {
                        builder.addFormDataPart(
                            "file",
                            compressedImageFile.name,
                            RequestBody.create(
                                "image/*".toMediaTypeOrNull(),
                                compressedImageFile
                            )
                        )
                    }
                }

            }
            val requestBody: RequestBody = builder.build()

            getProfileUseCase.updateProfileImage(
                token = SharedPref.deviceToken,
                requestBody,
            ).onEach { result ->
                when (result) {
                    is Resource.Success -> {
                        refresh()
                        _state.value = _state.value.copy(updateProfileImage = result.data)
                    }

                    is Resource.Error -> {
                        refresh()
                        _state.value = GetProfileState(
                            error = result.message ?: "An unexpected error occured"
                        )
                    }
                    is Resource.Loading -> {
                        _state.value = _state.value.copy(isLoading = true)
                    }
                }
            }.launchIn(viewModelScope)
        }

    }

}