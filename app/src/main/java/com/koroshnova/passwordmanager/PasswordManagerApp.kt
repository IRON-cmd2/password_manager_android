package com.koroshnova.passwordmanager

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.koroshnova.passwordmanager.core.clipboard.SecureClipboard
import com.koroshnova.passwordmanager.core.crypto.SessionKeyHolder
import com.koroshnova.passwordmanager.core.crypto.VaultManager
import com.koroshnova.passwordmanager.data.db.AppDatabase
import com.koroshnova.passwordmanager.data.repository.PasswordRepository
import com.koroshnova.passwordmanager.data.settings.SettingsManager

/**
 * کلاس Application — تزریق وابستگی دستی سبک (بدون کتابخانه‌ی اضافی برای کاهش حجم APK).
 * قفل خودکار بر اساس چرخه‌ی حیات فرایند مدیریت می‌شود.
 */
class PasswordManagerApp : Application() {

    lateinit var settings: SettingsManager
        private set
    lateinit var vaultManager: VaultManager
        private set
    lateinit var repository: PasswordRepository
        private set
    lateinit var secureClipboard: SecureClipboard
        private set

    /** زمان رفتن برنامه به پس‌زمینه (برای قفل خودکار) */
    @Volatile
    var backgroundedAt: Long = 0L

    override fun onCreate() {
        super.onCreate()
        settings = SettingsManager(this)
        vaultManager = VaultManager(this)
        val db = AppDatabase.get(this)
        repository = PasswordRepository(db.passwordDao(), db.categoryDao())
        secureClipboard = SecureClipboard(this)

        applyTheme()

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                backgroundedAt = System.currentTimeMillis()
                val timeout = settings.autoLockTimeoutSeconds
                if (timeout == 0) {
                    // قفل فوری
                    SessionKeyHolder.lock()
                }
            }

            override fun onStart(owner: LifecycleOwner) {
                val timeout = settings.autoLockTimeoutSeconds
                if (timeout > 0 && backgroundedAt > 0 && SessionKeyHolder.isUnlocked) {
                    val elapsed = (System.currentTimeMillis() - backgroundedAt) / 1000
                    if (elapsed >= timeout) {
                        SessionKeyHolder.lock()
                    }
                }
            }
        })
    }

    fun applyTheme() {
        AppCompatDelegate.setDefaultNightMode(
            when (settings.themeMode) {
                SettingsManager.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                SettingsManager.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }
}
