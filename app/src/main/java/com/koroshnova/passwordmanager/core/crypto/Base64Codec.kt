package com.koroshnova.passwordmanager.core.crypto

/**
 * کدک Base64 مستقل از Android (java.util.Base64) برای قابلیت تست روی JVM.
 */
object Base64Codec {
    fun encode(data: ByteArray): String =
        java.util.Base64.getEncoder().encodeToString(data)

    fun decode(text: String): ByteArray =
        java.util.Base64.getDecoder().decode(text)
}
