package com.koroshnova.passwordmanager.data.repository

import com.koroshnova.passwordmanager.core.crypto.CryptoEngine
import com.koroshnova.passwordmanager.core.crypto.SessionKeyHolder
import com.koroshnova.passwordmanager.data.db.CategoryDao
import com.koroshnova.passwordmanager.data.db.CategoryEntity
import com.koroshnova.passwordmanager.data.db.PasswordDao
import com.koroshnova.passwordmanager.data.db.PasswordEntity
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * مخزن رمزهای عبور — الگوی Repository.
 * رمزنگاری/رمزگشایی شفاف بین لایه‌ی داده و دامنه.
 */
class PasswordRepository(
    private val passwordDao: PasswordDao,
    private val categoryDao: CategoryDao
) {

    // ---------- تبدیل‌ها ----------

    private fun PasswordEntity.toDomain(): PasswordItem {
        val key = SessionKeyHolder.requireKey()
        return PasswordItem(
            id = id,
            title = title,
            username = decryptSafe(encryptedUsername),
            email = decryptSafe(encryptedEmail),
            password = CryptoEngine.decryptString(encryptedPassword, key),
            notes = decryptSafe(encryptedNotes),
            categoryId = categoryId,
            isFavorite = isFavorite,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun decryptSafe(value: String): String =
        if (value.isEmpty()) "" else CryptoEngine.decryptString(value, SessionKeyHolder.requireKey())

    private fun encryptSafe(value: String): String =
        if (value.isEmpty()) "" else CryptoEngine.encryptString(value, SessionKeyHolder.requireKey())

    private fun PasswordItem.toEntity(): PasswordEntity {
        val key = SessionKeyHolder.requireKey()
        return PasswordEntity(
            id = id,
            title = title.trim(),
            encryptedUsername = encryptSafe(username),
            encryptedEmail = encryptSafe(email),
            encryptedPassword = CryptoEngine.encryptString(password, key),
            encryptedNotes = encryptSafe(notes),
            categoryId = categoryId,
            isFavorite = isFavorite,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun CategoryEntity.toDomain() = Category(id, name, colorHex)

    // ---------- رمزها ----------

    fun observePasswords(): Flow<List<PasswordItem>> =
        passwordDao.observeAll().map { list ->
            withContext(Dispatchers.Default) {
                list.mapNotNull { entity ->
                    try {
                        entity.toDomain()
                    } catch (e: Exception) {
                        null // رکورد خراب — نادیده گرفته می‌شود تا برنامه کرش نکند
                    }
                }
            }
        }

    suspend fun getPassword(id: Long): PasswordItem? = withContext(Dispatchers.IO) {
        try {
            passwordDao.getById(id)?.toDomain()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun savePassword(item: PasswordItem): Long = withContext(Dispatchers.IO) {
        val entity = item.copy(updatedAt = System.currentTimeMillis()).toEntity()
        passwordDao.insert(entity)
    }

    suspend fun deletePassword(id: Long) = withContext(Dispatchers.IO) {
        passwordDao.deleteById(id)
    }

    suspend fun toggleFavorite(id: Long) = withContext(Dispatchers.IO) {
        passwordDao.getById(id)?.let { entity ->
            passwordDao.update(entity.copy(isFavorite = !entity.isFavorite))
        }
    }

    suspend fun getAllDecrypted(): List<PasswordItem> = withContext(Dispatchers.IO) {
        passwordDao.getAll().mapNotNull { entity ->
            try {
                entity.toDomain()
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun replaceAll(items: List<PasswordItem>, categories: List<Category>) =
        withContext(Dispatchers.IO) {
            passwordDao.deleteAll()
            categoryDao.deleteAll()
            val idMap = mutableMapOf<Long, Long>()
            categories.forEach { cat ->
                val newId = categoryDao.insert(CategoryEntity(name = cat.name, colorHex = cat.colorHex))
                if (newId > 0) idMap[cat.id] = newId
            }
            passwordDao.insertAll(items.map { item ->
                item.copy(
                    id = 0,
                    categoryId = item.categoryId?.let { idMap[it] }
                ).toEntity()
            })
        }

    suspend fun countPasswords(): Int = withContext(Dispatchers.IO) { passwordDao.count() }

    // ---------- دسته‌بندی‌ها ----------

    fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getCategories(): List<Category> = withContext(Dispatchers.IO) {
        categoryDao.getAll().map { it.toDomain() }
    }

    suspend fun addCategory(name: String, colorHex: String = "#6750A4"): Long =
        withContext(Dispatchers.IO) {
            categoryDao.insert(CategoryEntity(name = name.trim(), colorHex = colorHex))
        }

    suspend fun deleteCategory(id: Long) = withContext(Dispatchers.IO) {
        categoryDao.clearCategoryFromPasswords(id)
        categoryDao.deleteById(id)
    }
}
