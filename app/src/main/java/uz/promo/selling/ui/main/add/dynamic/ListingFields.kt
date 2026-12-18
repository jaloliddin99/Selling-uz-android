package uz.promo.selling.ui.main.add.dynamic

import uz.promo.selling.data.remote.models.leak.Parameter
import uz.promo.selling.data.remote.models.post.PostParamDTO
import uz.promo.selling.data.remote.models.post.PostValueDTO

/** Only the active category defines the fields and their validation rules. */
internal fun listingFields(
    parameters: List<Parameter>,
    suggestions: List<PostParamDTO>,
): Map<String, DynamicViewData> {
    val byCode = suggestions.associateBy { it.code }
    return parameters.associate { parameter ->
        // Price is always a seller decision, including when a suggestion is available.
        val suggestion = byCode[parameter.code]?.takeIf {
            parameter.code != "price" && parameter.type != "price" && parameter.type != "salary" &&
                it.post_value.orEmpty().any { value ->
                    !value.key.isNullOrBlank() || !value.label_uz.isNullOrBlank() || !value.label_ru.isNullOrBlank()
                }
        }
        parameter.code to DynamicViewData(
            isRequired = parameter.validation.is_required,
            isValid = suggestion != null,
            code = parameter.code,
            label_ru = parameter.label_ru,
            label_uz = parameter.label_uz,
            type = parameter.type,
            post_value = suggestion?.post_value ?: listOf(PostValueDTO(key = "", label_uz = "", label_ru = "")),
            unit = suggestion?.param_unit,
        )
    }
}

internal fun Map<String, DynamicViewData>.requiredFieldsReady(negotiable: Boolean): Boolean =
    values.all { !it.isRequired || it.isValid || (negotiable && it.code == "price") }
