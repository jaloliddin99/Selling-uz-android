package uz.promo.selling.data.repository

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import id.zelory.compressor.Compressor
import id.zelory.compressor.constraint.format
import id.zelory.compressor.constraint.quality
import id.zelory.compressor.constraint.resolution
import id.zelory.compressor.constraint.size
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import uz.promo.selling.domain.repository.ListingPhotoPreparer
import uz.promo.selling.utils.FileManager.getFileFromUri
import javax.inject.Inject

class DefaultListingPhotoPreparer @Inject constructor(
    private val app: Application,
) : ListingPhotoPreparer {
    override suspend fun prepare(photos: List<Uri>) = withContext(Dispatchers.IO) {
        photos.mapNotNull { uri ->
            ensureActive()
            val copy = app.contentResolver.getFileFromUri(uri, app) ?: return@mapNotNull null
            val upload = try {
                Compressor.compress(app, copy) {
                    resolution(1600, 1600)
                    quality(80)
                    format(Bitmap.CompressFormat.JPEG)
                    size(700_000)
                }.takeIf { it.exists() } ?: copy
            } catch (cancelled: CancellationException) {
                copy.delete()
                throw cancelled
            } catch (_: Exception) {
                // Some phone formats cannot be decoded by Compressor. Keep the original cache copy.
                copy
            }
            if (upload != copy) copy.delete()
            if (!upload.exists()) return@mapNotNull null
            MultipartBody.Part.createFormData("files", upload.name, upload.asRequestBody("image/*".toMediaType()))
        }
    }
}
