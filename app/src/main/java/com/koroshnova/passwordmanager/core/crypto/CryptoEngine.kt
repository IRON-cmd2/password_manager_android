package com.koroshnova.passwordmanager.core.crypto

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * موتور رمزنگاری خالص (بدون وابستگی به Android) — قابل تست روی JVM.
 *
 * - مشتق‌سازی کلید: PBKDF2WithHmacSHA256 با 210,000 تکرار (توصیه‌ی OWASP)
 * - رمزنگاری: AES-256-GCM با IV تصادفی 12 بایتی و تگ 128 بیتی
 */
object CryptoEngine {

    const val PBKDF2_ITERATIONS = 210_000
    const val KEY_LENGTH_BITS = 256
    const val SALT_LENGTH_BYTES = 16
    const val GCM_IV_LENGTH_BYTES = 12
    const val GCM_TAG_LENGTH_BITS = 128

    private val secureRandom = SecureRandom()

    fun randomBytes(length: Int): ByteArray =
        ByteArray(length).also { secureRandom.nextBytes(it) }

    fun randomSalt(): ByteArray = randomBytes(SALT_LENGTH_BYTES)

    /** ساخت کلید تصادفی AES-256 (کلید اصلی رمزنگاری داده — DEK) */
    fun generateDataKey(): SecretKey =
        SecretKeySpec(randomBytes(KEY_LENGTH_BITS / 8), "AES")

    /** مشتق‌سازی کلید از رمز اصلی کاربر (KEK) */
    fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): SecretKey {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val keyBytes = factory.generateSecret(spec).encoded
            return SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    /** خروجی: IV (12 بایت) + متن رمز شده */
    fun encrypt(plain: ByteArray, key: SecretKey): ByteArray {
        val iv = randomBytes(GCM_IV_LENGTH_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherText = cipher.doFinal(plain)
        return iv + cipherText
    }

    /** ورودی: IV + متن رمز شده — در صورت دستکاری یا کلید نادرست، استثنا پرتاب می‌شود */
    fun decrypt(data: ByteArray, key: SecretKey): ByteArray {
        require(data.size > GCM_IV_LENGTH_BYTES) { "داده‌ی رمز شده نامعتبر است" }
        val iv = data.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val cipherText = data.copyOfRange(GCM_IV_LENGTH_BYTES, data.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    fun encryptString(plain: String, key: SecretKey): String =
        Base64Codec.encode(encrypt(plain.toByteArray(Charsets.UTF_8), key))

    fun decryptString(encoded: String, key: SecretKey): String =
        String(decrypt(Base64Codec.decode(encoded), key), Charsets.UTF_8)

    /** پاک‌سازی امن آرایه‌ی بایت از حافظه */
    fun wipe(bytes: ByteArray) {
        bytes.fill(0)
    }

    fun wipe(chars: CharArray) {
        chars.fill('\u0000')
    }
}
