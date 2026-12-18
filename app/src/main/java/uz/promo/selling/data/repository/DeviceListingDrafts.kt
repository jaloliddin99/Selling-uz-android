package uz.promo.selling.data.repository

import android.app.Application
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import uz.promo.selling.data.remote.ApiInterface
import uz.promo.selling.domain.drafts.DraftForm
import uz.promo.selling.domain.drafts.DraftRef
import uz.promo.selling.domain.drafts.ListingDraft
import uz.promo.selling.domain.drafts.ListingDrafts
import uz.promo.selling.utils.SharedPref
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface DraftAccount {
    fun current(): Int?
    suspend fun resolve(): Int
}

/** The profile tab may never have been opened. Bind an authenticated ID to this login once,
 * then allow offline reads without trusting a previous account's cached profile. */
@Singleton
class SessionDraftAccount @Inject constructor(app: Application, private val api: ApiInterface) : DraftAccount {
    private val identity = app.getSharedPreferences("draft-account", 0)

    private fun session(): String {
        check(SharedPref.hasValidSession)
        val token = SharedPref.refreshToken.ifBlank { SharedPref.deviceToken }
        return MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    override fun current(): Int? {
        if (!SharedPref.hasValidSession || identity.getString("session", null) != session()) return null
        return identity.getInt("owner", -1).takeIf { it > 0 }
    }

    override suspend fun resolve(): Int {
        current()?.let { return it }
        val login = session()
        val profile = api.getProfile(SharedPref.deviceToken)
        check(profile.success && profile.data.id > 0 && session() == login)
        val owner = profile.data.id
        check(identity.edit().putString("session", login).putInt("owner", owner).commit())
        return owner
    }
}

@Singleton
class DeviceListingDrafts @Inject constructor(
    private val app: Application, private val account: DraftAccount,
) : ListingDrafts {
    private val files = DraftFiles(File(app.noBackupFilesDir, "listing-drafts-v1"))
    private val mutex = Mutex()

    private suspend fun <T> access(block: (Int) -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            val owner = account.resolve()
            block(owner).also { check(owner == account.current()) }
        }
    }

    override fun owns(ref: DraftRef) = account.current() == ref.owner

    override suspend fun list() = access(files::list)

    private fun DraftFiles.Snapshot.toListing(ref: DraftRef) = ListingDraft(ref, form, photos.map(Uri::fromFile))

    override suspend fun read(id: UUID) = access { owner ->
        val ref = DraftRef(owner, id)
        files.read(ref).toListing(ref)
    }

    override suspend fun save(existing: DraftRef?, form: DraftForm, photos: List<Uri>) = access { owner ->
        val ref = existing ?: DraftRef(owner, UUID.randomUUID())
        check(ref.owner == owner)
        val sources = photos.map { uri -> { checkNotNull(app.contentResolver.openInputStream(uri)) } }
        files.save(ref, form, sources).toListing(ref)
    }

    override suspend fun remove(ref: DraftRef) = access { owner ->
        check(ref.owner == owner)
        files.remove(ref)
    }
}
