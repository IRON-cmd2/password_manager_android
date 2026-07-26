package com.koroshnova.passwordmanager.ui

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.core.crypto.SessionKeyHolder
import com.koroshnova.passwordmanager.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    private val app: PasswordManagerApp
        get() = application as PasswordManagerApp

    private val inactivityHandler = Handler(Looper.getMainLooper())
    private var inactivityRunnable: Runnable? = null

    override fun attachBaseContext(newBase: Context) {
        // اعمال اندازه‌ی قلم سفارشی
        val settings = com.koroshnova.passwordmanager.data.settings.SettingsManager(newBase)
        val config = Configuration(newBase.resources.configuration)
        config.fontScale = config.fontScale.coerceIn(0.5f, 2f) * settings.fontScale
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // FLAG_SECURE: جلوگیری از اسکرین‌شات و نمایش در «برنامه‌های اخیر»
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        // اعمال رنگ اصلی انتخابی کاربر
        theme.applyStyle(accentOverlayFor(app.settings.accentColor), true)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost =
            supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        navController = navHost.navController

        binding.bottomNav.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val topLevel = destination.id in setOf(
                R.id.vaultFragment, R.id.generatorFragment, R.id.settingsFragment
            )
            binding.bottomNav.isVisible = topLevel && SessionKeyHolder.isUnlocked
        }

        // با تغییر تنظیمات (رنگ/قلم) اکتیویتی بازسازی می‌شود
        lifecycleScope.launch {
            app.settings.changes.drop(1).collect {
                recreate()
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!navController.popBackStack()) {
                    finish()
                }
            }
        })

        resetInactivityTimer()
    }

    /** هرگونه تعامل کاربر (لمس/کلید) تایمر عدم فعالیت را ریست می‌کند. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        resetInactivityTimer()
    }

    private fun resetInactivityTimer() {
        inactivityRunnable?.let { inactivityHandler.removeCallbacks(it) }
        val timeout = app.settings.autoLockTimeoutSeconds
        if (timeout <= 0 || !SessionKeyHolder.isUnlocked) return
        val runnable = Runnable {
            if (SessionKeyHolder.isUnlocked) {
                SessionKeyHolder.lock()
                app.vaultManager.lock()
                if (::navController.isInitialized) {
                    runCatching { navController.navigate(R.id.action_global_lock) }
                }
            }
        }
        inactivityRunnable = runnable
        inactivityHandler.postDelayed(runnable, timeout * 1000L)
    }

    override fun onResume() {
        super.onResume()
        // تلاش برای پاک‌سازی معوق کلیپ‌بورد هنگام بازگشت به پیش‌زمینه
        app.secureClipboard.onAppForeground()
        resetInactivityTimer()
        // اگر گاوصندوق قفل شده و کاربر در صفحه‌ی قفل نیست، به صفحه‌ی قفل هدایت شود
        if (!SessionKeyHolder.isUnlocked) {
            val current = navController.currentDestination?.id
            if (current != null && current != R.id.lockFragment && current != R.id.onboardingFragment) {
                navController.navigate(R.id.action_global_lock)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        inactivityRunnable?.let { inactivityHandler.removeCallbacks(it) }
    }

    private fun accentOverlayFor(colorHex: String): Int = when (colorHex) {
        "#0B57D0", "#6092E0" -> R.style.ThemeOverlay_Ramzban_Blue
        "#146C2E", "#669F77" -> R.style.ThemeOverlay_Ramzban_Green
        "#B3261E", "#CE726D" -> R.style.ThemeOverlay_Ramzban_Red
        "#7D5260", "#AA8F98" -> R.style.ThemeOverlay_Ramzban_Rose
        "#E8710A", "#F0A360" -> R.style.ThemeOverlay_Ramzban_Orange
        else -> R.style.ThemeOverlay_Ramzban_Purple
    }
}
