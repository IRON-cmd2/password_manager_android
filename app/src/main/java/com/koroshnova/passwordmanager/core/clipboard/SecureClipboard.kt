package com.koroshnova.passwordmanager.core.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle

/**
 * کلیپ‌بورد امن:
 * - علامت‌گذاری محتوا به عنوان حساس (Android 13+ آن را در پیش‌نمایش نمایش نمی‌دهد)
 * - پاک‌سازی خودکار پس از مهلت تعیین‌شده
 * - در اندروید ۱۰+ پاک‌سازی از پس‌زمینه ممکن نیست؛ در این حالت مهلت ذخیره شده
 *   و هنگام بازگشت به پیش‌زمینه (onAppForeground) دوباره تلاش می‌شود.
 */
class SecureClipboard(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var clearRunnable: Runnable? = null

    @Volatile
    private var pendingClearDeadline: Long = 0L

    fun copy(label: String, text: String, clearAfterSeconds: Int) {
        val clipboard =
            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                description.extras = PersistableBundle().apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    } else {
                        putBoolean("android.content.extra.IS_SENSITIVE", true)
                    }
                }
            }
        }
        clipboard.setPrimaryClip(clip)

        clearRunnable?.let { handler.removeCallbacks(it) }
        pendingClearDeadline = 0L
        if (clearAfterSeconds > 0) {
            val deadline = System.currentTimeMillis() + clearAfterSeconds * 1000L
            pendingClearDeadline = deadline
            val runnable = Runnable {
                val success = clearClipboard()
                if (!success) {
                    // در پس‌زمینه موفق نبود — مهلت نگه داشته شود تا onAppForeground
                    pendingClearDeadline = deadline
                } else {
                    pendingClearDeadline = 0L
                }
            }
            clearRunnable = runnable
            handler.postDelayed(runnable, clearAfterSeconds * 1000L)
        }
    }

    /**
     * باید هنگام بازگشت اپ به پیش‌زمینه (onStart/onAppForeground) فراخوانی شود.
     * اگر پاک‌سازی معوقی وجود داشته و مهلت آن گذشته باشد، کلیپ‌بورد پاک می‌شود.
     */
    fun onAppForeground() {
        val deadline = pendingClearDeadline
        if (deadline > 0 && System.currentTimeMillis() >= deadline) {
            if (clearClipboard()) pendingClearDeadline = 0L
        }
    }

    private fun clearClipboard(): Boolean {
        return try {
            val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            if (!clipboard.hasPrimaryClip()) {
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
