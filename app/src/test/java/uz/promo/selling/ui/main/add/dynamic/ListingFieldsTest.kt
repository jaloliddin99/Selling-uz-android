package uz.promo.selling.ui.main.add.dynamic

import org.junit.Assert.*
import org.junit.Test
import uz.promo.selling.data.remote.models.leak.Parameter
import uz.promo.selling.data.remote.models.leak.Validation
import uz.promo.selling.data.remote.models.post.PostParamDTO
import uz.promo.selling.data.remote.models.post.PostValueDTO

class ListingFieldsTest {
    private fun field(code: String, type: String = "text", required: Boolean = true) = Parameter(
        code = code, id = 1, label_uz = code, label_ru = code, range = false, type = type,
        units = emptyList(), validation = Validation(required, null, null, null), values = emptyList(),
    )

    private fun suggestion(code: String, text: String) = PostParamDTO(
        code, code, code, "text", listOf(PostValueDTO("", text, text)),
    )

    @Test
    fun onlySuggestionsForTheActiveCategoryAreApplied() {
        val fields = listingFields(
            listOf(field("brand"), field("size", required = false)),
            listOf(suggestion("brand", "ABC"), suggestion("color", "blue")),
        )
        assertEquals(setOf("brand", "size"), fields.keys)
        assertEquals("ABC", fields.getValue("brand").post_value.single().label_uz)
        assertTrue(fields.requiredFieldsReady(negotiable = false))
    }

    @Test
    fun suggestedAmountsNeverSetPricesOrSalaries() {
        val fields = listingFields(
            listOf(field("price", "price"), field("range", "salary")),
            listOf(suggestion("price", "900"), suggestion("range", "1200")),
        )
        assertFalse(fields.getValue("price").isValid)
        assertFalse(fields.getValue("range").isValid)
        assertFalse(fields.requiredFieldsReady(negotiable = true))
    }

    @Test
    fun negotiableExemptsOnlyThePriceAndEmptySuggestionsAreNotValid() {
        val parameters = listOf(field("brand"), field("price", "price"))
        val blank = listingFields(parameters, listOf(suggestion("brand", " ")))
        assertFalse(blank.requiredFieldsReady(negotiable = true))
        val filled = listingFields(parameters, listOf(suggestion("brand", "ABC")))
        assertFalse(filled.requiredFieldsReady(negotiable = false))
        assertTrue(filled.requiredFieldsReady(negotiable = true))
    }
}
