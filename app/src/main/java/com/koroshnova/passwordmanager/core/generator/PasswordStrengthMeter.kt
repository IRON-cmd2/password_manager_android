package com.koroshnova.passwordmanager.core.generator

import kotlin.math.log2

/**
 * سنجش قدرت رمز عبور بر اساس آنتروپی و تنوع نویسه‌ها.
 */
object PasswordStrengthMeter {

    enum class Strength(val score: Int) {
        VERY_WEAK(0),
        WEAK(1),
        MEDIUM(2),
        STRONG(3),
        VERY_STRONG(4)
    }

    fun measure(password: String): Strength {
        if (password.isEmpty()) return Strength.VERY_WEAK

        var poolSize = 0
        if (password.any { it.isLowerCase() }) poolSize += 26
        if (password.any { it.isUpperCase() }) poolSize += 26
        if (password.any { it.isDigit() }) poolSize += 10
        if (password.any { !it.isLetterOrDigit() }) poolSize += 32
        if (poolSize == 0) poolSize = 10

        val entropy = password.length * log2(poolSize.toDouble())

        // جریمه برای الگوهای تکراری و متوالی
        var penalty = 0.0
        if (hasRepeatedChars(password)) penalty += 10.0
        if (hasSequentialChars(password)) penalty += 10.0

        val effective = entropy - penalty

        return when {
            effective < 28 -> Strength.VERY_WEAK
            effective < 40 -> Strength.WEAK
            effective < 60 -> Strength.MEDIUM
            effective < 80 -> Strength.STRONG
            else -> Strength.VERY_STRONG
        }
    }

    private fun hasRepeatedChars(password: String): Boolean {
        var count = 1
        for (i in 1 until password.length) {
            if (password[i] == password[i - 1]) {
                count++
                if (count >= 3) return true
            } else count = 1
        }
        return false
    }

    private fun hasSequentialChars(password: String): Boolean {
        var count = 1
        for (i in 1 until password.length) {
            if (password[i].code == password[i - 1].code + 1) {
                count++
                if (count >= 4) return true
            } else count = 1
        }
        return false
    }
}
