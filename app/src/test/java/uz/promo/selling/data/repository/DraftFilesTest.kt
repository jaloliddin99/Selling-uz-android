package uz.promo.selling.data.repository

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import uz.promo.selling.data.remote.models.ai.AiListingDraft
import uz.promo.selling.data.remote.models.ai.AiListingDraftResponse
import uz.promo.selling.data.remote.models.post.PostParamDTO
import uz.promo.selling.data.remote.models.post.PostUnitDTO
import uz.promo.selling.data.remote.models.post.PostValueDTO
import uz.promo.selling.domain.drafts.*
import java.io.IOException
import java.util.UUID

class DraftFilesTest {
    @get:Rule val folder = TemporaryFolder()
    private val ref = DraftRef(42, UUID.randomUUID())
    private val other = ref.copy(owner = 24)
    private val form = DraftForm(
        title = "Edited title", description = "Toshkent • чехол",
        suggestion = AiListingDraftResponse(AiListingDraft(title = "AI title", categoryId = 51)),
        schema = null,
        fields = mapOf("price" to DraftField(true, true, PostParamDTO(
            "price", "Narx", "Цена", "digit", listOf(PostValueDTO("20", "20", "20")),
            PostUnitDTO("uzs", "UZS"),
        ))),
        location = DraftLocation(41.3, 69.2, "Location", "Address", 10), negotiable = true,
    )
    private val photos = listOf({ "first".byteInputStream() }, { "second".byteInputStream() })

    @Test fun reopenAfterRestartUsesPrivatePhotosAndEditedFields() {
        DraftFiles(folder.root).save(ref, form, photos)
        val reopened = DraftFiles(folder.root).read(ref)
        assertEquals(form, reopened.form)
        assertEquals(listOf("first", "second"), reopened.photos.map { it.readText() })
    }

    @Test fun sameIdInTwoAccountsIsIsolatedAndGuestCannotList() {
        val files = DraftFiles(folder.root)
        files.save(ref, form, photos)
        assertTrue(files.list(other.owner).isEmpty())
        assertTrue(runCatching { files.read(other) }.isFailure)
        assertTrue(runCatching { files.list(-1) }.isFailure)
        files.save(other, form.copy(title = "Different"), photos)
        files.remove(ref)
        assertTrue(files.list(ref.owner).isEmpty())
        assertEquals("Different", files.read(other).form.title)
    }

    @Test fun failedSecondPhotoPreservesOldSnapshotAndRetryReplacesItOnce() {
        val files = DraftFiles(folder.root)
        val original = files.save(ref, form, photos)
        val next = form.copy(title = "Next")
        val failure = runCatching {
            files.save(ref, next, listOf({ original.photos.first().inputStream() }, { throw IOException() }))
        }
        assertTrue(failure.isFailure)
        assertEquals(original, files.read(ref))
        files.save(ref, next, listOf({ original.photos.last().inputStream() }))
        assertEquals(next.title, files.list(ref.owner).single().title)
        assertEquals("second", files.read(ref).photos.single().readText())
        assertTrue(original.photos.none { it.exists() })
    }

    @Test fun rejectsEmptyOrMissingPhotosWithoutLosingTheOriginal() {
        val files = DraftFiles(folder.root)
        val original = files.save(ref, form, photos)
        assertTrue(runCatching { files.save(ref, form, emptyList()) }.isFailure)
        assertTrue(runCatching { files.save(ref, form, listOf({ "".byteInputStream() })) }.isFailure)
        assertEquals(original, files.read(ref))
        original.photos.first().delete()
        assertTrue(runCatching { files.read(ref) }.isFailure)
        files.remove(ref)
        assertTrue(files.list(ref.owner).isEmpty())
    }
}
