package com.android.memosnap.feature.note.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.domain.repository.CategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    /** Null until the categories are loaded. */
    val categories: StateFlow<List<Category>?> = categoryRepository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun isNameTaken(name: String, except: Category): Boolean =
        categories.value.orEmpty().any {
            it.id != except.id && it.name.equals(name.trim(), ignoreCase = true)
        }

    /** Creates the category, or renames it if it already has an id. */
    fun save(category: Category) {
        val name = category.name.trim()
        if (name.isEmpty() || isNameTaken(name, except = category)) return
        viewModelScope.launch {
            categoryRepository.insertCategory(category.copy(name = name))
        }
    }

    fun delete(category: Category) {
        viewModelScope.launch { categoryRepository.deleteCategory(category.id) }
    }
}
