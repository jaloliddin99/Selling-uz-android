package uz.promo.selling.ui.categoriesList

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import uz.promo.selling.data.remote.models.category.Category
import uz.promo.selling.domain.state.Resource
import uz.promo.selling.domain.useCase.allCategoriesUseCase.AllCategoriesUseCase
import uz.promo.selling.utils.SharedPref
import javax.inject.Inject

/** The posting wizard needs the full tree without creating a second Home feed. */
@HiltViewModel
class CategoryPickerViewModel @Inject constructor(categories: AllCategoriesUseCase) : ViewModel() {
    val state = categories(SharedPref.language)
        .stateIn(viewModelScope, SharingStarted.Eagerly, Resource.Loading<Category>())
}
