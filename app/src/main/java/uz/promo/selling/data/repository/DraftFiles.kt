package uz.promo.selling.data.repository

import com.google.gson.Gson
import uz.promo.selling.domain.drafts.DraftForm
import uz.promo.selling.domain.drafts.DraftRef
import uz.promo.selling.domain.drafts.DraftSummary
import java.io.File
import java.io.InputStream
import java.util.UUID

/** Called under the repository mutex. A revision only becomes visible once every photo is on disk. */
internal class DraftFiles(private val root: File) {
    private val gson = Gson()
    data class Snapshot(val form: DraftForm, val photos: List<File>)

    private fun directory(owner: Int): File {
        require(owner > 0)
        return File(root, owner.toString())
    }

    private fun folder(ref: DraftRef) = File(directory(ref.owner), ref.id.toString())

    private fun latest(folder: File): File? = folder.listFiles()
        ?.filter { it.isDirectory && it.name.toLongOrNull() != null }
        ?.maxByOrNull { it.name.toLong() }

    private fun form(revision: File): DraftForm =
        gson.fromJson(File(revision, "form.json").readText(), DraftForm::class.java)

    fun list(owner: Int): List<DraftSummary> = directory(owner).listFiles().orEmpty().mapNotNull { dir ->
        val id = runCatching { UUID.fromString(dir.name) }.getOrNull() ?: return@mapNotNull null
        val current = latest(dir) ?: return@mapNotNull null
        val title = runCatching { form(current).title }.getOrNull().orEmpty()
        DraftSummary(DraftRef(owner, id), title, current.name.toLong())
    }.sortedByDescending { it.updated }

    fun read(ref: DraftRef): Snapshot {
        val current = checkNotNull(latest(folder(ref)))
        val count = File(current, "count").readText().toInt()
        check(count > 0)
        val photos = (0 until count).map {
            File(current, "$it.photo").also { photo -> check(photo.length() > 0) }
        }
        return Snapshot(form(current), photos)
    }

    fun save(ref: DraftRef, form: DraftForm, photos: List<() -> InputStream>): Snapshot {
        require(photos.isNotEmpty())
        val dir = folder(ref)
        val previous = latest(dir)?.name?.toLong() ?: 0L
        val revision = File(dir, maxOf(System.currentTimeMillis(), previous + 1).toString())
        val staging = File(dir, ".writing")
        if (staging.exists()) check(staging.deleteRecursively())
        check(staging.mkdirs())
        try {
            photos.forEachIndexed { index, open ->
                open().use { input ->
                    File(staging, "$index.photo").outputStream().use { check(input.copyTo(it) > 0) }
                }
            }
            File(staging, "count").writeText(photos.size.toString())
            File(staging, "form.json").writeText(gson.toJson(form))
            check(staging.renameTo(revision))
        } finally {
            if (staging.exists()) staging.deleteRecursively()
        }
        // A crash between rename and cleanup still leaves one unambiguous newest revision.
        dir.listFiles()?.filter { it != revision }?.forEach { it.deleteRecursively() }
        return read(ref)
    }

    fun remove(ref: DraftRef) {
        check(folder(ref).deleteRecursively())
    }
}
