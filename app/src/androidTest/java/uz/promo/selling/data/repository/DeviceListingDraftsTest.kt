package uz.promo.selling.data.repository

import android.app.Application
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import uz.promo.selling.data.remote.models.ai.AiListingDraft
import uz.promo.selling.data.remote.models.ai.AiListingDraftResponse
import uz.promo.selling.domain.drafts.DraftForm
import java.io.File

class DeviceListingDraftsTest {
    @Test fun resumeAfterPickerFileIsGoneAndRefuseCrossAccountWrites() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val account = object : DraftAccount {
            var owner = 2100000101
            override fun current() = owner
            override suspend fun resolve() = owner
        }
        val drafts = DeviceListingDrafts(app, account)
        val picker = File.createTempFile("draft-test", ".jpg", app.cacheDir).apply { writeText("original") }
        val form = DraftForm("Edited", "Review", AiListingDraftResponse(AiListingDraft(title = "AI")),
            null, emptyMap(), null, false)
        val saved = drafts.save(null, form, listOf(Uri.fromFile(picker)))
        try {
            assertTrue(picker.delete())
            val opened = DeviceListingDrafts(app, account).read(saved.ref.id)
            assertEquals(form, opened.form)
            val photo = opened.photos.single()
            assertTrue(requireNotNull(photo.path).startsWith(app.noBackupFilesDir.path))
            assertEquals("original", app.contentResolver.openInputStream(photo)?.bufferedReader()?.use { it.readText() })
            account.owner++
            assertFalse(drafts.owns(saved.ref))
            assertTrue(runCatching { drafts.read(saved.ref.id) }.isFailure)
            assertTrue(runCatching { drafts.save(saved.ref, form, saved.photos) }.isFailure)
            assertTrue(runCatching { drafts.remove(saved.ref) }.isFailure)
            account.owner--
            assertEquals(saved.ref, drafts.save(saved.ref, form.copy(title = "Changed"), opened.photos).ref)
            assertEquals("Changed", drafts.read(saved.ref.id).form.title)
        } finally {
            account.owner = saved.ref.owner
            drafts.remove(saved.ref)
            picker.delete()
        }
        assertFalse(drafts.list().any { it.ref == saved.ref })
    }
}
