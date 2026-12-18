package uz.promo.selling.ui.main.add

import uz.promo.selling.data.remote.models.post.toPostDto
import uz.promo.selling.domain.drafts.DraftField
import uz.promo.selling.domain.drafts.DraftForm
import uz.promo.selling.domain.drafts.DraftLocation
import uz.promo.selling.ui.main.add.dynamic.DynamicViewData
import uz.promo.selling.ui.map.MapScreenData

internal fun AddProductScreenViewModel.snapshot(input: DraftIntent.Save): DraftForm {
    val suggestion = checkNotNull(state.value.aiDraft)
    val category = suggestion.draft?.copy(
        categoryId = input.categoryId?.toLong(), categoryLabel = input.label,
    )
    val detail = state.value.categoryDetail?.takeIf { it.id == input.categoryId }
    return DraftForm(
        title = titleValue.text,
        description = descriptionVM.text,
        suggestion = suggestion.copy(draft = category),
        schema = detail,
        fields = if (detail == null) emptyMap() else dynamicViewData.mapValues { (_, value) ->
            DraftField(value.isRequired, value.isValid, value.toPostDto())
        },
        location = input.location?.let {
            DraftLocation(it.lat, it.lon, it.addressName, it.addressDescription, it.radiusKm)
        },
        negotiable = negotiable,
    )
}

internal fun DraftField.toDynamicField() = with(value) {
    DynamicViewData(required, valid, code, label_uz, label_ru, type, post_value, param_unit)
}

internal fun DraftLocation.toMap() = MapScreenData(lat, lon, name, description, radius)
