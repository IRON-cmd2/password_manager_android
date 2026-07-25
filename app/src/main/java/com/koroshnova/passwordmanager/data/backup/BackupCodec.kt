package com.koroshnova.passwordmanager.data.backup

import org.json.JSONArray
import org.json.JSONObject
import com.koroshnova.passwordmanager.core.crypto.Base64Codec
import com.koroshnova.passwordmanager.core.crypto.CryptoEngine
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem

/**
 * سریال‌سازی/بازیابی پشتیبان رمز شده — مستقل از Android برای تست‌پذیری روی JVM.
 *
 * قالب فایل پشتیبان (JSON):
 * {
 *   "magic": "RAMZBAN_BACKUP",
 *   "version": 1,
 *   "salt": "<base64>",
 *   "iterations": 210000,
 *   "payload": "<base64(iv + AES-256-GCM(json))>"
 * }
 *
 * محتوای payload پس از رمزگشایی:
 * { "passwords": [...], "categories": [...] }
 */
object BackupCodec {

    const val MAGIC = "RAMZBAN_BACKUP"
    const val VERSION = 1

    class BackupException(message: String) : Exception(message)

    data class BackupData(
        val passwords: List<PasswordItem>,
        val categories: List<Category>
    )

    /** ساخت محتوای فایل پشتیبان رمز شده با رمز اصلی کاربر */
    fun createBackup(data: BackupData, password: CharArray): String {
        val payload = JSONObject().apply {
            put("passwords", JSONArray().apply {
                data.passwords.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("username", p.username)
                        put("email", p.email)
                        put("password", p.password)
                        put("notes", p.notes)
                        put("categoryId", p.categoryId ?: JSONObject.NULL)
                        put("isFavorite", p.isFavorite)
                        put("createdAt", p.createdAt)
                        put("updatedAt", p.updatedAt)
                    })
                }
            })
            put("categories", JSONArray().apply {
                data.categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("colorHex", c.colorHex)
                    })
                }
            })
        }

        val salt = CryptoEngine.randomSalt()
        val key = CryptoEngine.deriveKey(password, salt)
        val encrypted = CryptoEngine.encrypt(
            payload.toString().toByteArray(Charsets.UTF_8), key
        )

        return JSONObject().apply {
            put("magic", MAGIC)
            put("version", VERSION)
            put("salt", Base64Codec.encode(salt))
            put("iterations", CryptoEngine.PBKDF2_ITERATIONS)
            put("payload", Base64Codec.encode(encrypted))
        }.toString(2)
    }

    /**
     * بازیابی پشتیبان.
     * @throws BackupException در صورت خرابی فایل یا رمز نادرست
     */
    fun restoreBackup(content: String, password: CharArray): BackupData {
        val root = try {
            JSONObject(content)
        } catch (e: Exception) {
            throw BackupException("فایل پشتیبان معتبر نیست")
        }

        if (root.optString("magic") != MAGIC) {
            throw BackupException("این فایل یک پشتیبان رمزبان نیست")
        }
        if (root.optInt("version", -1) > VERSION) {
            throw BackupException("نسخه‌ی فایل پشتیبان پشتیبانی نمی‌شود")
        }

        val salt = try {
            Base64Codec.decode(root.getString("salt"))
        } catch (e: Exception) {
            throw BackupException("فایل پشتیبان خراب است")
        }
        val iterations = root.optInt("iterations", CryptoEngine.PBKDF2_ITERATIONS)

        val decrypted = try {
            val key = CryptoEngine.deriveKey(password, salt, iterations)
            val payload = Base64Codec.decode(root.getString("payload"))
            String(CryptoEngine.decrypt(payload, key), Charsets.UTF_8)
        } catch (e: Exception) {
            throw BackupException("رمز عبور نادرست است یا فایل خراب شده است")
        }

        return try {
            val payload = JSONObject(decrypted)
            val passwords = mutableListOf<PasswordItem>()
            val pArr = payload.getJSONArray("passwords")
            for (i in 0 until pArr.length()) {
                val o = pArr.getJSONObject(i)
                passwords += PasswordItem(
                    id = o.optLong("id"),
                    title = o.getString("title"),
                    username = o.optString("username"),
                    email = o.optString("email"),
                    password = o.getString("password"),
                    notes = o.optString("notes"),
                    categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                    isFavorite = o.optBoolean("isFavorite"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
            val categories = mutableListOf<Category>()
            val cArr = payload.getJSONArray("categories")
            for (i in 0 until cArr.length()) {
                val o = cArr.getJSONObject(i)
                categories += Category(
                    id = o.optLong("id"),
                    name = o.getString("name"),
                    colorHex = o.optString("colorHex", "#6750A4")
                )
            }
            BackupData(passwords, categories)
        } catch (e: Exception) {
            throw BackupException("ساختار داده‌های پشتیبان نامعتبر است")
        }
    }
}
