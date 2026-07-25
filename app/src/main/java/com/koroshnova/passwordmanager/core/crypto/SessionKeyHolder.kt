package com.koroshnova.passwordmanager.core.crypto

import javax.crypto.SecretKey

/**
 * نگهدارنده‌ی کلید نشست (DEK) فقط در حافظه.
 * با قفل شدن برنامه، کلید بلافاصله از حافظه پاک می‌شود.
 */
object SessionKeyHolder {

    @Volatile
    private var dataKey: SecretKey? = null

    val isUnlocked: Boolean
        get() = dataKey != null

    fun setKey(key: SecretKey) {
        dataKey = key
    }

    fun requireKey(): SecretKey =
        dataKey ?: throw IllegalStateException("گاوصندوق قفل است")

    fun lock() {
        dataKey = null
    }
}
