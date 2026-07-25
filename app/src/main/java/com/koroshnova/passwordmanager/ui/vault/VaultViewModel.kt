package com.koroshnova.passwordmanager.ui.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.data.repository.PasswordRepository
import com.koroshnova.passwordmanager.data.settings.SettingsManager
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem
import com.koroshnova.passwordmanager.domain.model.SearchFilter
import com.koroshnova.passwordmanager.domain.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ویومدل فهرست رمزها — جستجو، مرتب‌سازی، فیلتر دسته‌بندی و علاقه‌مندی‌ها.
 */
class VaultViewModel(
    private val repository: PasswordRepository,
    settings: SettingsManager
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val searchFilter = MutableStateFlow(settings.defaultSearchFilter)
    private val sortOption = MutableStateFlow(settings.defaultSort)
    private val categoryFilter = MutableStateFlow<Long?>(null)
    private val favoritesOnly =
        MutableStateFlow(settings.startupPage == SettingsManager.STARTUP_FAVORITES)

    val categories: StateFlow<List<Category>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentSort: StateFlow<SortOption> = sortOption
    val currentFilter: StateFlow<SearchFilter> = searchFilter
    val currentCategory: StateFlow<Long?> = categoryFilter
    val isFavoritesOnly: StateFlow<Boolean> = favoritesOnly

    val items: StateFlow<List<PasswordItem>> = combine(
        repository.observePasswords(), query, searchFilter, sortOption,
        combine(categoryFilter, favoritesOnly) { c, f -> c to f }
    ) { list, q, filter, sort, (catId, favOnly) ->
        var result = list
        if (favOnly) result = result.filter { it.isFavorite }
        if (catId != null) result = result.filter { it.categoryId == catId }
        if (q.isNotBlank()) {
            val needle = q.trim()
            result = result.filter { item ->
                when (filter) {
                    SearchFilter.ALL ->
                        item.title.contains(needle, true) ||
                            item.username.contains(needle, true) ||
                            item.email.contains(needle, true) ||
                            item.notes.contains(needle, true)
                    SearchFilter.TITLE_ONLY -> item.title.contains(needle, true)
                    SearchFilter.USERNAME -> item.username.contains(needle, true)
                    SearchFilter.EMAIL -> item.email.contains(needle, true)
                    SearchFilter.NOTES -> item.notes.contains(needle, true)
                }
            }
        }
        when (sort) {
            SortOption.TITLE_ASC -> result.sortedBy { it.title.lowercase() }
            SortOption.TITLE_DESC -> result.sortedByDescending { it.title.lowercase() }
            SortOption.NEWEST -> result.sortedByDescending { it.createdAt }
            SortOption.OLDEST -> result.sortedBy { it.createdAt }
            SortOption.RECENTLY_UPDATED -> result.sortedByDescending { it.updatedAt }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(value: String) { query.value = value }
    fun setSearchFilter(value: SearchFilter) { searchFilter.value = value }
    fun setSort(value: SortOption) { sortOption.value = value }
    fun setCategory(id: Long?) { categoryFilter.value = id }
    fun setFavoritesOnly(value: Boolean) { favoritesOnly.value = value }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch { repository.toggleFavorite(id) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deletePassword(id) }
    }

    class Factory(private val app: PasswordManagerApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            VaultViewModel(app.repository, app.settings) as T
    }
}
