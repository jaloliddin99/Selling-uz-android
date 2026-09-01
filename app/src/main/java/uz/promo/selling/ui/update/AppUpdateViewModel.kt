package uz.promo.selling.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import uz.promo.selling.BuildConfig
import uz.promo.selling.data.remote.ApiInterface
import javax.inject.Inject

/** What the update prompt should say, or null when the build is current. */
data class AppUpdateState(
    val storeUrl: String,
    /** Below the server's minimum: the prompt cannot be dismissed. */
    val mandatory: Boolean
)

/**
 * Checks the installed build against what the store should be serving.
 *
 * The comparison happens here rather than on the server: the app knows its own
 * version, so nothing needs sending up. A failed call leaves the state null - a
 * network blip must never strand someone behind a dialog they cannot pass.
 */
@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val apiInterface: ApiInterface
) : ViewModel() {

    private val _state = MutableStateFlow<AppUpdateState?>(null)
    val state: StateFlow<AppUpdateState?> = _state

    private var checked = false

    fun checkOnce() {
        if (checked) return
        checked = true
        viewModelScope.launch {
            runCatching { apiInterface.getAppConfig() }
                .getOrNull()
                ?.data
                ?.appVersions
                ?.get("android")
                ?.let { info ->
                    val installed = BuildConfig.VERSION_CODE
                    _state.value = when {
                        info.minVersion > installed ->
                            AppUpdateState(info.storeUrl, mandatory = true)
                        info.latestVersion > installed ->
                            AppUpdateState(info.storeUrl, mandatory = false)
                        else -> null
                    }
                }
        }
    }

    /** Only meaningful for the optional prompt; a mandatory one has no dismiss. */
    fun dismiss() {
        _state.value = null
    }
}
