package com.koroshnova.passwordmanager.domain.model

/**
 * مدل دامنه‌ی رمز عبور — نسخه‌ی رمزگشایی‌شده که فقط در حافظه زندگی می‌کند.
 */
data class PasswordItem(
    val id: Long = 0,
    val title: String,
    val username: String,
    val email: String,
    val password: String,
    val notes: String,
    val categoryId: Long?,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Category(
    val id: Long = 0,
    val name: String,
    val colorHex: String = "#6750A4"
)

enum class SortOption {
    TITLE_ASC,
    TITLE_DESC,
    NEWEST,
    OLDEST,
    RECENTLY_UPDATED
}

enum class SearchFilter {
    ALL,
    TITLE_ONLY,
    USERNAME,
    EMAIL,
    NOTES
}
