package com.koroshnova.passwordmanager

import com.koroshnova.passwordmanager.core.crypto.CryptoEngine
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

/**
 * تست‌های موتور رمزنگاری — AES-256-GCM و PBKDF2.
 */
class CryptoEngineTest {

    @Test
    fun `encrypt then decrypt returns original data`() {
        val key = CryptoEngine.generateDataKey()
        val plain = "داده‌ی محرمانه با متن فارسی و English و 1234!@#".toByteArray()
        val encrypted = CryptoEngine.encrypt(plain, key)
        val decrypted = CryptoEngine.decrypt(encrypted, key)
        assertArrayEquals(plain, decrypted)
    }

    @Test
    fun `encrypted output differs from plaintext and is randomized`() {
        val key = CryptoEngine.generateDataKey()
        val plain = "secret".toByteArray()
        val e1 = CryptoEngine.encrypt(plain, key)
        val e2 = CryptoEngine.encrypt(plain, key)
        // IV تصادفی: دو رمزنگاری از یک متن نباید یکسان باشند
        assertNotEquals(e1.toList(), e2.toList())
    }

    @Test
    fun `decrypt with wrong key fails`() {
        val key1 = CryptoEngine.generateDataKey()
        val key2 = CryptoEngine.generateDataKey()
        val encrypted = CryptoEngine.encrypt("secret".toByteArray(), key1)
        assertThrows(AEADBadTagException::class.java) {
            CryptoEngine.decrypt(encrypted, key2)
        }
    }

    @Test
    fun `tampered ciphertext fails integrity check`() {
        val key = CryptoEngine.generateDataKey()
        val encrypted = CryptoEngine.encrypt("secret".toByteArray(), key)
        encrypted[encrypted.size - 1] = (encrypted[encrypted.size - 1] + 1).toByte()
        assertThrows(AEADBadTagException::class.java) {
            CryptoEngine.decrypt(encrypted, key)
        }
    }

    @Test
    fun `derived keys are deterministic for same password and salt`() {
        val salt = CryptoEngine.randomSalt()
        // از تعداد تکرار کم در تست استفاده می‌کنیم تا سریع باشد
        val k1 = CryptoEngine.deriveKey("password123".toCharArray(), salt, 1000)
        val k2 = CryptoEngine.deriveKey("password123".toCharArray(), salt, 1000)
        assertArrayEquals(k1.encoded, k2.encoded)
    }

    @Test
    fun `different salt produces different keys`() {
        val k1 = CryptoEngine.deriveKey("password123".toCharArray(), CryptoEngine.randomSalt(), 1000)
        val k2 = CryptoEngine.deriveKey("password123".toCharArray(), CryptoEngine.randomSalt(), 1000)
        assertNotEquals(k1.encoded.toList(), k2.encoded.toList())
    }

    @Test
    fun `string round trip with unicode`() {
        val key = CryptoEngine.generateDataKey()
        val text = "رمز عبور 🔐 test ۱۲۳۴"
        assertEquals(text, CryptoEngine.decryptString(CryptoEngine.encryptString(text, key), key))
    }

    @Test
    fun `empty payload round trip`() {
        val key = CryptoEngine.generateDataKey()
        assertEquals("", CryptoEngine.decryptString(CryptoEngine.encryptString("", key), key))
    }

    @Test
    fun `invalid data throws`() {
        val key = CryptoEngine.generateDataKey()
        assertThrows(IllegalArgumentException::class.java) {
            CryptoEngine.decrypt(ByteArray(5), key)
        }
    }
}
