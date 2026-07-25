package com.koroshnova.passwordmanager.core.crypto

import android.content.Context
import android.content.SharedPreferences
import javax.crypto.AEADBadTagException
import javax.crypto.SecretKey

/**
 * مدیر گاوصندوق: راه‌اندازی رمز اصلی، باز کردن قفل، تغییر رمز اصلی.
 *
 * معماری کلیدها (Envelope Encryption):
 * 1. DEK (کلید داده): کلید تصادفی AES-256 که همه‌ی داده‌ها با آن رمز می‌شوند.
 * 2. KEK (کلید مشتق از رمز اصلی): با PBKDF2 از رمز اصلی کاربر ساخته می‌شود.
 * 3. DEK با KEK پیچیده (wrap) شده و سپس با کلید Android Keystore دوباره رمز می‌شود.
 *
 * مزیت: با تغییر رمز اصلی فقط DEK دوباره پیچیده می‌شود و نیازی به
 * رمزگشایی/رمزنگاری مجدد کل پایگاه داده نیست.
 */
class VaultManager(context: Context) {

    companion object {
        private const val PREFS_NAME = "vault_meta"
        private const val KEY_SALT = "kdf_salt"
        private const val KEY_ITERATIONS = "kdf_iterations"
        private const val KEY_WRAPPED_DEK = "wrapped_dek"
        private const val KEY_INITIALIZED = "initialized"
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keystoreManager = KeystoreManager()

    val isInitialized: Boolean
        get() = prefs.getBoolean(KEY_INITIALIZED, false)

    /** راه‌اندازی اولیه با رمز اصلی جدید */
    fun initialize(masterPassword: CharArray) {
        val salt = CryptoEngine.randomSalt()
        val kek = CryptoEngine.deriveKey(masterPassword, salt)
        val dek = CryptoEngine.generateDataKey()

        val wrappedByKek = CryptoEngine.encrypt(dek.encoded, kek)
        val wrappedFinal = keystoreManager.encrypt(wrappedByKek)

        prefs.edit()
            .putString(KEY_SALT, Base64Codec.encode(salt))
            .putInt(KEY_ITERATIONS, CryptoEngine.PBKDF2_ITERATIONS)
            .putString(KEY_WRAPPED_DEK, wrappedFinal)
            .putBoolean(KEY_INITIALIZED, true)
            .apply()

        SessionKeyHolder.setKey(dek)
        CryptoEngine.wipe(masterPassword)
    }

    /**
     * باز کردن قفل با رمز اصلی.
     * @return true اگر رمز درست باشد
     */
    fun unlock(masterPassword: CharArray): Boolean {
        if (!isInitialized) return false
        return try {
            val salt = Base64Codec.decode(prefs.getString(KEY_SALT, null) ?: return false)
            val iterations = prefs.getInt(KEY_ITERATIONS, CryptoEngine.PBKDF2_ITERATIONS)
            val wrappedFinal = prefs.getString(KEY_WRAPPED_DEK, null) ?: return false

            val kek = CryptoEngine.deriveKey(masterPassword, salt, iterations)
            val wrappedByKek = keystoreManager.decrypt(wrappedFinal)
            val dekBytes = CryptoEngine.decrypt(wrappedByKek, kek)

            SessionKeyHolder.setKey(javax.crypto.spec.SecretKeySpec(dekBytes, "AES"))
            CryptoEngine.wipe(dekBytes)
            true
        } catch (e: AEADBadTagException) {
            false
        } catch (e: Exception) {
            false
        } finally {
            CryptoEngine.wipe(masterPassword)
        }
    }

    /** تغییر رمز اصلی — فقط DEK دوباره پیچیده می‌شود */
    fun changeMasterPassword(currentPassword: CharArray, newPassword: CharArray): Boolean {
        val currentCopy = currentPassword.copyOf()
        if (!unlock(currentCopy)) {
            CryptoEngine.wipe(newPassword)
            return false
        }
        val dek: SecretKey = SessionKeyHolder.requireKey()

        val salt = CryptoEngine.randomSalt()
        val kek = CryptoEngine.deriveKey(newPassword, salt)
        val wrappedByKek = CryptoEngine.encrypt(dek.encoded, kek)
        val wrappedFinal = keystoreManager.encrypt(wrappedByKek)

        prefs.edit()
            .putString(KEY_SALT, Base64Codec.encode(salt))
            .putInt(KEY_ITERATIONS, CryptoEngine.PBKDF2_ITERATIONS)
            .putString(KEY_WRAPPED_DEK, wrappedFinal)
            .apply()

        CryptoEngine.wipe(newPassword)
        return true
    }

    fun lock() {
        SessionKeyHolder.lock()
    }
}
