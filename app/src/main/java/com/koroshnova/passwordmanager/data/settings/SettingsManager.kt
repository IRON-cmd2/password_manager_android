package com.koroshnova.passwordmanager.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.koroshnova.passwordmanager.domain.model.SearchFilter
import com.koroshnova.passwordmanager.domain.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * مدیریت تنظیمات و شخصی‌سازی برنامه.
 */
class SettingsManager(context: Context) {

    companion object {
        private const val PREFS = "app_settings"

        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2

        const val VIEW_LIST = 0
        const val VIEW_GRID = 1

        const val STARTUP_ALL = 0
        const val STARTUP_FAVORITES = 1
        const val STARTUP_GENERATOR = 2

        val ACCENT_COLORS = listOf(
            "#6750A4", // بنفش (پیش‌فرض متریال ۳)
            "#0B57D0", // آبی
            "#146C2E", // سبز
            "#B3261E", // قرمز
            "#7D5260", // صورتی تیره
            "#E8710A"  // نارنجی
        )
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes

    private fun notifyChanged() {
        _changes.value = System.nanoTime()
    }

    // ---------- ظاهر ----------

    var themeMode: Int
        get() = prefs.getInt("theme_mode", THEME_SYSTEM)
        set(value) { prefs.edit().putInt("theme_mode", value).apply(); notifyChanged() }

    var accentColor: String
        get() = prefs.getString("accent_color", ACCENT_COLORS[0]) ?: ACCENT_COLORS[0]
        set(value) { prefs.edit().putString("accent_color", value).apply(); notifyChanged() }

    /** 0 = کوچک، 1 = معمولی، 2 = بزرگ */
    var fontScaleIndex: Int
        get() = prefs.getInt("font_scale", 1)
        set(value) { prefs.edit().putInt("font_scale", value).apply(); notifyChanged() }

    val fontScale: Float
        get() = when (fontScaleIndex) {
            0 -> 0.85f
            2 -> 1.2f
            else -> 1.0f
        }

    var viewMode: Int
        get() = prefs.getInt("view_mode", VIEW_LIST)
        set(value) { prefs.edit().putInt("view_mode", value).apply(); notifyChanged() }

    var animationsEnabled: Boolean
        get() = prefs.getBoolean("animations", true)
        set(value) { prefs.edit().putBoolean("animations", value).apply(); notifyChanged() }

    // ---------- رفتار ----------

    var startupPage: Int
        get() = prefs.getInt("startup_page", STARTUP_ALL)
        set(value) { prefs.edit().putInt("startup_page", value).apply(); notifyChanged() }

    var defaultCategoryId: Long
        get() = prefs.getLong("default_category", -1L)
        set(value) { prefs.edit().putLong("default_category", value).apply(); notifyChanged() }

    var defaultSort: SortOption
        get() = SortOption.entries.getOrElse(prefs.getInt("default_sort", 0)) { SortOption.TITLE_ASC }
        set(value) { prefs.edit().putInt("default_sort", value.ordinal).apply(); notifyChanged() }

    var defaultSearchFilter: SearchFilter
        get() = SearchFilter.entries.getOrElse(prefs.getInt("search_filter", 0)) { SearchFilter.ALL }
        set(value) { prefs.edit().putInt("search_filter", value.ordinal).apply(); notifyChanged() }

    var confirmDelete: Boolean
        get() = prefs.getBoolean("confirm_delete", true)
        set(value) { prefs.edit().putBoolean("confirm_delete", value).apply(); notifyChanged() }

    // ---------- امنیت ----------

    /** زمان قفل خودکار به ثانیه؛ 0 یعنی بلافاصله، -1 یعنی غیرفعال */
    var autoLockTimeoutSeconds: Int
        get() = prefs.getInt("auto_lock_timeout", 60)
        set(value) { prefs.edit().putInt("auto_lock_timeout", value).apply(); notifyChanged() }

    /** زمان پاک‌سازی کلیپ‌بورد به ثانیه */
    var clipboardTimeoutSeconds: Int
        get() = prefs.getInt("clipboard_timeout", 30)
        set(value) { prefs.edit().putInt("clipboard_timeout", value).apply(); notifyChanged() }

    // ---------- پشتیبان ----------

    var backupFileName: String
        get() = prefs.getString("backup_file_name", "ramzban-backup") ?: "ramzban-backup"
        set(value) { prefs.edit().putString("backup_file_name", value).apply(); notifyChanged() }

    // ---------- تولیدکننده رمز ----------

    var genLength: Int
        get() = prefs.getInt("gen_length", 16)
        set(value) { prefs.edit().putInt("gen_length", value).apply(); notifyChanged() }

    var genLowercase: Boolean
        get() = prefs.getBoolean("gen_lower", true)
        set(value) { prefs.edit().putBoolean("gen_lower", value).apply(); notifyChanged() }

    var genUppercase: Boolean
        get() = prefs.getBoolean("gen_upper", true)
        set(value) { prefs.edit().putBoolean("gen_upper", value).apply(); notifyChanged() }

    var genDigits: Boolean
        get() = prefs.getBoolean("gen_digits", true)
        set(value) { prefs.edit().putBoolean("gen_digits", value).apply(); notifyChanged() }

    var genSymbols: Boolean
        get() = prefs.getBoolean("gen_symbols", true)
        set(value) { prefs.edit().putBoolean("gen_symbols", value).apply(); notifyChanged() }

    var genExcludeAmbiguous: Boolean
        get() = prefs.getBoolean("gen_no_ambiguous", false)
        set(value) { prefs.edit().putBoolean("gen_no_ambiguous", value).apply(); notifyChanged() }

    // ---------- بازنشانی ----------

    fun resetToDefaults() {
        prefs.edit().clear().apply()
        notifyChanged()
    }
}
