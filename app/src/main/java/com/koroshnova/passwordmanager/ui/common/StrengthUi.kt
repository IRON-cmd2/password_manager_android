package com.koroshnova.passwordmanager.ui.common

import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.core.generator.PasswordStrengthMeter

/**
 * نمایش یکپارچه‌ی قدرت رمز در نوار پیشرفت و برچسب.
 */
object StrengthUi {

    fun apply(
        bar: ProgressBar,
        label: TextView,
        strength: PasswordStrengthMeter.Strength
    ) {
        val context = bar.context
        bar.max = 4
        bar.progress = (strength.score + 1).coerceAtMost(4)

        val (textRes, colorRes) = when (strength) {
            PasswordStrengthMeter.Strength.VERY_WEAK ->
                R.string.strength_very_weak to R.color.strength_very_weak
            PasswordStrengthMeter.Strength.WEAK ->
                R.string.strength_weak to R.color.strength_weak
            PasswordStrengthMeter.Strength.MEDIUM ->
                R.string.strength_medium to R.color.strength_medium
            PasswordStrengthMeter.Strength.STRONG ->
                R.string.strength_strong to R.color.strength_strong
            PasswordStrengthMeter.Strength.VERY_STRONG ->
                R.string.strength_very_strong to R.color.strength_very_strong
        }
        val color = ContextCompat.getColor(context, colorRes)
        label.setText(textRes)
        label.setTextColor(color)
        bar.progressTintList = android.content.res.ColorStateList.valueOf(color)
    }
}
