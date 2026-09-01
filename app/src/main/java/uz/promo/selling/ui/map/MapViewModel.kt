package uz.promo.selling.ui.map

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import uz.promo.selling.domain.repository.LocationTracker
import uz.promo.selling.domain.state.Resource
import uz.promo.selling.data.remote.models.reverse.FeatureMember
import uz.promo.selling.domain.useCase.LocationReverseUseCase
import uz.promo.selling.ui.main.home.MapScreenScreenState
import uz.promo.selling.utils.LOCATION_REVERSE_URL
import uz.promo.selling.utils.SharedPref
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class MapViewModel @Inject constructor(
    private val locationReverseUseCase: LocationReverseUseCase,
    private val locationTrackerRepository: LocationTracker,
) :
    ViewModel() {

    private val _state = mutableStateOf(MapScreenScreenState())
    val state: State<MapScreenScreenState> = _state

    private val _query: MutableStateFlow<String> = MutableStateFlow("")
    val query: StateFlow<String> get() = _query

    fun listenRevereTyping(s: String) {
        _query.value = s
    }


    init {
        viewModelScope.launch {
            _query
                .filter {
                    it.length > 3
                }.debounce(1000)
                .collectLatest {
                    getLocationReverse(it)
                }
        }
    }

    private fun getLocationReverse(
        addressName: String? = null,
        location: LatLng? = null,
    ) {
        val url =
            if (addressName != null)
                "$LOCATION_REVERSE_URL${addressName}&lang=${SharedPref.language}&format=json"
            else
                "${LOCATION_REVERSE_URL}${location!!.longitude},${location.latitude}&lang=${SharedPref.language}&format=json"

        locationReverseUseCase
            .invoke(url)
            .onEach { result ->
                when (result) {
                    is Resource.Success -> {
                        _state.value = if (addressName != null)
                            _state.value.copy(
                                isLoading = false,
                                error = "",
                                featureMember = result.data
                            )
                        else _state.value.copy(
                            isLoading = false, error = "",
                            singleFutureMember = result.data,
                        )
                    }

                    is Resource.Error -> {
                        _state.value =
                            _state.value.copy(
                                isLoading = false,
                                error = result.message ?: "An unexpected error occurred"
                            )
                    }

                    is Resource.Loading -> {
                        _state.value = _state.value.copy(
                            isLoading = true,
                            error = ""
                        )
                    }
                }
            }.launchIn(viewModelScope)
    }


    fun reverseGeocodeFromCamera(latLng: LatLng) {
        getLocationReverse(location = latLng)
    }

    fun selectLocation(featureMember: FeatureMember) {
        _state.value = _state.value.copy(
            singleFutureMember = listOf(featureMember),
            featureMember = null,
            // Move the camera to the picked search result.
            cameraTarget = parseLatLng(featureMember.GeoObject.Point.pos)
        )
    }

    /** Parses a Yandex "longitude latitude" point string into a [LatLng]. */
    private fun parseLatLng(pos: String): LatLng? {
        val parts = pos.trim().split(" ")
        if (parts.size < 2) return null
        val lng = parts[0].toDoubleOrNull() ?: return null
        val lat = parts[1].toDoubleOrNull() ?: return null
        return LatLng(lat, lng)
    }

    /** Cleared once the screen has animated to the target, so the same target can be re-requested. */
    fun consumeCameraTarget() {
        if (_state.value.cameraTarget != null) {
            _state.value = _state.value.copy(cameraTarget = null)
        }
    }

    /**
     * Guards against a second collector: the screen locates on open and the GPS
     * button can be tapped while that is still running.
     */
    private var locationJob: Job? = null

    fun locationObserve() {
        if (locationJob?.isActive == true) return
        locationJob = viewModelScope.launch {
            // first(), not collectLatest: every fix used to set a new cameraTarget,
            // and successive fixes differ by metres, so the LaunchedEffect keyed on
            // it restarted the camera animation from wherever the camera had got
            // to. Over a long flight - Tashkent to wherever the user actually is -
            // it never arrived and settled somewhere in between. One fix is all
            // this needs; stopLocationUpdates() below was already saying so, but
            // ran too late to stop the extra emissions.
            val location = locationTrackerRepository.getCurrentLocation().first()
            stopLocationUpdates()
            SharedPref.latitude = location.latitude.toString()
            SharedPref.longitude = location.longitude.toString()
            getLocationReverse(location = LatLng(location.latitude, location.longitude))
            _state.value = _state.value.copy(
                latLng = LatLng(location.latitude, location.longitude),
                // Recenter the map on the device location.
                cameraTarget = LatLng(location.latitude, location.longitude),
                isLoading = false
            )
        }
    }

    fun startLocationUpdates() {
        _state.value = _state.value.copy(isLoading = true)
        locationTrackerRepository.startLocationUpdate()
    }

    private fun stopLocationUpdates() {
        locationTrackerRepository.stopLocationUpdate()
    }
}
