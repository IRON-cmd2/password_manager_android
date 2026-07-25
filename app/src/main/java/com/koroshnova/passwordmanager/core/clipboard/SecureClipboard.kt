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
 */
class SecureClipboard(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private var clearRunnable: Runnable? = null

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
        if (clearAfterSeconds > 0) {
            val runnable = Runnable { clearClipboard() }
            clearRunnable = runnable
            handler.postDelayed(runnable, clearAfterSeconds * 1000L)
        }
    }

    private fun clearClipboard() {
        try {
            val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (e: Exception) {
            // برخی دستگاه‌ها اجازه‌ی پاک‌سازی در پس‌زمینه را نمی‌دهند — بی‌خطر است
        }
    }
}
