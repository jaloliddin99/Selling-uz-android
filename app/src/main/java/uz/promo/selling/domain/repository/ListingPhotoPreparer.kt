package uz.promo.selling.domain.repository

import android.net.Uri
import okhttp3.MultipartBody

/** Resolves gallery/camera URIs into the same upload format for drafts and publishing. */
interface ListingPhotoPreparer {
    suspend fun prepare(photos: List<Uri>): List<MultipartBody.Part>
}
