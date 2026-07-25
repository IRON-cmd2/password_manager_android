package com.koroshnova.passwordmanager.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * موجودیت رمز عبور — همه‌ی فیلدهای حساس به صورت رمز شده (AES-256-GCM) ذخیره می‌شوند.
 * فیلد title برای جستجو به صورت متن ساده نگهداری می‌شود (غیر حساس).
 */
@Entity(tableName = "passwords", indices = [Index("categoryId"), Index("title")])
data class PasswordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val encryptedUsername: String,
    val encryptedEmail: String,
    val encryptedPassword: String,
    val encryptedNotes: String,
    val categoryId: Long?,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories", indices = [Index(value = ["name"], unique = true)])
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#6750A4"
)
