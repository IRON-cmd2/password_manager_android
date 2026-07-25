package com.koroshnova.passwordmanager.core.generator

import java.security.SecureRandom

/**
 * تولیدکننده‌ی رمز عبور امن با SecureRandom.
 */
object PasswordGenerator {

    const val LOWERCASE = "abcdefghijklmnopqrstuvwxyz"
    const val UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    const val DIGITS = "0123456789"
    const val SYMBOLS = "!@#\$%^&*()-_=+[]{};:,.<>?/~"
    private const val AMBIGUOUS = "Il1O0o"

    private val random = SecureRandom()

    data class Options(
        val length: Int = 16,
        val useLowercase: Boolean = true,
        val useUppercase: Boolean = true,
        val useDigits: Boolean = true,
        val useSymbols: Boolean = true,
        val excludeAmbiguous: Boolean = false
    )

    fun generate(options: Options): String {
        require(options.length in 4..128) { "طول رمز باید بین ۴ تا ۱۲۸ باشد" }

        val pools = mutableListOf<String>()
        if (options.useLowercase) pools += filterPool(LOWERCASE, options.excludeAmbiguous)
        if (options.useUppercase) pools += filterPool(UPPERCASE, options.excludeAmbiguous)
        if (options.useDigits) pools += filterPool(DIGITS, options.excludeAmbiguous)
        if (options.useSymbols) pools += filterPool(SYMBOLS, options.excludeAmbiguous)
        require(pools.isNotEmpty()) { "حداقل یک نوع نویسه باید انتخاب شود" }

        val allChars = pools.joinToString("")
        val result = CharArray(options.length)

        // تضمین حضور حداقل یک نویسه از هر گروه انتخاب‌شده
        val positions = (0 until options.length).shuffled(random.asKotlinRandom()).toMutableList()
        pools.forEach { pool ->
            if (positions.isNotEmpty()) {
                val pos = positions.removeAt(0)
                result[pos] = pool[random.nextInt(pool.length)]
            }
        }
        positions.forEach { pos ->
            result[pos] = allChars[random.nextInt(allChars.length)]
        }
        return String(result)
    }

    private fun filterPool(pool: String, excludeAmbiguous: Boolean): String =
        if (excludeAmbiguous) pool.filterNot { it in AMBIGUOUS } else pool

    private fun SecureRandom.asKotlinRandom(): kotlin.random.Random {
        val sr = this
        return object : kotlin.random.Random() {
            override fun nextBits(bitCount: Int): Int =
                sr.nextInt() ushr (32 - bitCount)
        }
    }
}
