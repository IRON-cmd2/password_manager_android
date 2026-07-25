package com.koroshnova.passwordmanager.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.data.repository.PasswordRepository
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ویومدل افزودن/ویرایش رمز.
 */
class EditPasswordViewModel(
    private val repository: PasswordRepository
) : ViewModel() {

    sealed class SaveState {
        data object Idle : SaveState()
        data object Saving : SaveState()
        data object Saved : SaveState()
        data class Error(val message: String) : SaveState()
    }

    private val _loaded = MutableStateFlow<PasswordItem?>(null)
    val loaded: StateFlow<PasswordItem?> = _loaded

    private val _saveState = MutableStateFlow<SaveState>(SaveState.Idle)
    val saveState: StateFlow<SaveState> = _saveState

    val categories: StateFlow<List<Category>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun load(id: Long) {
        if (id <= 0) return
        viewModelScope.launch {
            _loaded.value = repository.getPassword(id)
        }
    }

    fun save(item: PasswordItem) {
        _saveState.value = SaveState.Saving
        viewModelScope.launch {
            try {
                repository.savePassword(item)
                _saveState.value = SaveState.Saved
            } catch (e: Exception) {
                _saveState.value = SaveState.Error("خطا در ذخیره‌سازی؛ دوباره تلاش کنید")
            }
        }
    }

    fun addCategory(name: String, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.addCategory(name)
            onDone(id)
        }
    }

    class Factory(private val app: PasswordManagerApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EditPasswordViewModel(app.repository) as T
    }
}
