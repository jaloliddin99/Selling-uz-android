package uz.promo.selling.ui.main.home

import com.google.android.gms.maps.model.LatLng
import uz.promo.selling.data.remote.models.ModelSuccess
import uz.promo.selling.data.remote.models.getProfile.User
import uz.promo.selling.data.remote.models.reverse.FeatureMember
import uz.promo.selling.data.remote.models.showProducts.PostDetailsData

data class RegionsScreenState(
    val isLoading: Boolean = false,
    val error: String = "",
    val showAlertDialog: Boolean = false,
)

data class MapScreenScreenState(
    val isLoading: Boolean = false,
    val error: String = "",
    val featureMember: List<FeatureMember>? = null,
    val singleFutureMember: List<FeatureMember>? = null,
    val latLng: LatLng? = null,
    // Explicit one-shot camera move target (search-result tap or GPS button).
    // Never set from a reverse-geocode result, to avoid a move↔geocode loop.
    val cameraTarget: LatLng? = null,
)

data class PresentProductState(
    val isLoading: Boolean = false,
    val registerMain: PostDetailsData? = null,
    val delete: ModelSuccess? = null,
    val error: String = ""
)

data class MyProfileScreen(
    val isLoading: Boolean = false,
    val getProfile: ModelSuccess? = null,
    val error: String = ""
)


data class GetProfileState(
    val isLoading: Boolean = false,
    val getProfile: User? = null,
    val updateProfileImage: ModelSuccess? = null,
    val error: String = ""
)

data class UpdateProfileState(
    val isLoading: Boolean = false,
    val getProfile: ModelSuccess? = null,
    val error: String = ""
)


data class ForgotPasswordState(
    val isLoading: Boolean = false,
    val main: ModelSuccess? = null,
    val error: String = "",
)

data class ResetNewPasswordState(
    val isLoading: Boolean = false,
    val main: ModelSuccess? = null,
    val error: String = "",
)
