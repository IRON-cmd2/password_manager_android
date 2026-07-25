package com.koroshnova.passwordmanager

import com.koroshnova.passwordmanager.core.generator.PasswordGenerator
import com.koroshnova.passwordmanager.core.generator.PasswordStrengthMeter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست‌های تولیدکننده و سنجش قدرت رمز.
 */
class PasswordGeneratorTest {

    @Test
    fun `generated password has requested length`() {
        for (length in listOf(4, 8, 16, 32, 64, 128)) {
            val password = PasswordGenerator.generate(PasswordGenerator.Options(length = length))
            assertEquals(length, password.length)
        }
    }

    @Test
    fun `all selected charsets are present`() {
        repeat(50) {
            val password = PasswordGenerator.generate(
                PasswordGenerator.Options(
                    length = 12,
                    useLowercase = true, useUppercase = true,
                    useDigits = true, useSymbols = true
                )
            )
            assertTrue("lowercase missing: $password", password.any { it.isLowerCase() })
            assertTrue("uppercase missing: $password", password.any { it.isUpperCase() })
            assertTrue("digit missing: $password", password.any { it.isDigit() })
            assertTrue("symbol missing: $password", password.any { !it.isLetterOrDigit() })
        }
    }

    @Test
    fun `digits only option produces digits only`() {
        val password = PasswordGenerator.generate(
            PasswordGenerator.Options(
                length = 20,
                useLowercase = false, useUppercase = false,
                useDigits = true, useSymbols = false
            )
        )
        assertTrue(password.all { it.isDigit() })
    }

    @Test
    fun `ambiguous characters excluded when requested`() {
        repeat(30) {
            val password = PasswordGenerator.generate(
                PasswordGenerator.Options(length = 32, excludeAmbiguous = true)
            )
            assertTrue(password.none { it in "Il1O0o" })
        }
    }

    @Test
    fun `invalid length rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generate(PasswordGenerator.Options(length = 2))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generate(PasswordGenerator.Options(length = 500))
        }
    }

    @Test
    fun `no charset selected rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generate(
                PasswordGenerator.Options(
                    useLowercase = false, useUppercase = false,
                    useDigits = false, useSymbols = false
                )
            )
        }
    }

    @Test
    fun `generated passwords are unique`() {
        val passwords = (1..100).map {
            PasswordGenerator.generate(PasswordGenerator.Options(length = 16))
        }
        assertEquals(100, passwords.toSet().size)
    }
}

class PasswordStrengthMeterTest {

    @Test
    fun `empty password is very weak`() {
        assertEquals(
            PasswordStrengthMeter.Strength.VERY_WEAK,
            PasswordStrengthMeter.measure("")
        )
    }

    @Test
    fun `short numeric password is very weak`() {
        assertEquals(
            PasswordStrengthMeter.Strength.VERY_WEAK,
            PasswordStrengthMeter.measure("1234")
        )
    }

    @Test
    fun `long complex password is very strong`() {
        val strength = PasswordStrengthMeter.measure("Kj#9mPq\$2xVn!7Rw@5Zt")
        assertEquals(PasswordStrengthMeter.Strength.VERY_STRONG, strength)
    }

    @Test
    fun `medium password scores medium or above`() {
        val strength = PasswordStrengthMeter.measure("Passw0rd!x")
        assertTrue(strength.score >= PasswordStrengthMeter.Strength.MEDIUM.score)
    }

    @Test
    fun `repeated chars are penalized`() {
        val normal = PasswordStrengthMeter.measure("Abc9defgh")
        val repeated = PasswordStrengthMeter.measure("Aaaa99999")
        assertTrue(repeated.score <= normal.score)
    }
}
