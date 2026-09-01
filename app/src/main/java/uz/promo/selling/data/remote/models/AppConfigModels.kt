package uz.promo.selling.data.remote.models

import androidx.annotation.Keep

/** Whether this number can be reached over Telegram, and whether the feature is on. */
@Keep
data class PhoneVerifyAbility(
    val enabled: Boolean = false,
    /** Already proved - the offer is over, not merely postponed. */
    val verified: Boolean = false,
    val canVerify: Boolean = false
)

/** Whether the caller has a deletion request awaiting review. */
@Keep
data class AccountDeletionStatus(
    val pending: Boolean = false
)

/** Response of GET /api/v1/config — server-controlled switches read at launch. */
@Keep
data class AppConfigEnvelope(
    val success: Boolean? = null,
    val data: AppConfigData? = null
)

@Keep
data class AppConfigData(
    val features: Map<String, Boolean>? = null,
    val appVersions: Map<String, AppVersionInfo>? = null
)

/**
 * What the store should be serving. The app compares its own BuildConfig
 * version against these; nothing is sent up.
 */
@Keep
data class AppVersionInfo(
    val latestVersion: Int = 0,
    val minVersion: Int = 0,
    val storeUrl: String = ""
)
