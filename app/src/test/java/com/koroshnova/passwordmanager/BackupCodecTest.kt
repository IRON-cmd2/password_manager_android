package com.koroshnova.passwordmanager

import com.koroshnova.passwordmanager.data.backup.BackupCodec
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تست‌های پشتیبان‌گیری و بازیابی — شامل سناریوهای خرابی فایل و رمز نادرست.
 */
class BackupCodecTest {

    private fun sampleData() = BackupCodec.BackupData(
        passwords = listOf(
            PasswordItem(
                id = 1, title = "جیمیل", username = "user1",
                email = "user@example.com", password = "P@ssw0rd!",
                notes = "یادداشت تست", categoryId = 10, isFavorite = true
            ),
            PasswordItem(
                id = 2, title = "بانک", username = "",
                email = "", password = "کلمه‌عبور فارسی ۱۲۳",
                notes = "", categoryId = null, isFavorite = false
            )
        ),
        categories = listOf(Category(id = 10, name = "شخصی", colorHex = "#0B57D0"))
    )

    @Test
    fun `backup and restore round trip`() {
        val data = sampleData()
        val content = BackupCodec.createBackup(data, "MasterPass123!".toCharArray())
        val restored = BackupCodec.restoreBackup(content, "MasterPass123!".toCharArray())

        assertEquals(2, restored.passwords.size)
        assertEquals("جیمیل", restored.passwords[0].title)
        assertEquals("P@ssw0rd!", restored.passwords[0].password)
        assertEquals("کلمه‌عبور فارسی ۱۲۳", restored.passwords[1].password)
        assertEquals(1, restored.categories.size)
        assertEquals("شخصی", restored.categories[0].name)
    }

    @Test
    fun `backup content is encrypted - no plaintext leakage`() {
        val content = BackupCodec.createBackup(sampleData(), "MasterPass123!".toCharArray())
        assertTrue(!content.contains("P@ssw0rd!"))
        assertTrue(!content.contains("user@example.com"))
        assertTrue(!content.contains("جیمیل"))
    }

    @Test
    fun `wrong password fails restore`() {
        val content = BackupCodec.createBackup(sampleData(), "CorrectPass1!".toCharArray())
        assertThrows(BackupCodec.BackupException::class.java) {
            BackupCodec.restoreBackup(content, "WrongPass1!".toCharArray())
        }
    }

    @Test
    fun `corrupted payload fails gracefully`() {
        val content = BackupCodec.createBackup(sampleData(), "MasterPass123!".toCharArray())
        val corrupted = content.replace(
            Regex("\"payload\": \"[A-Za-z0-9+/=]{20}"),
            "\"payload\": \"AAAAAAAAAAAAAAAAAAAA"
        )
        assertThrows(BackupCodec.BackupException::class.java) {
            BackupCodec.restoreBackup(corrupted, "MasterPass123!".toCharArray())
        }
    }

    @Test
    fun `garbage input fails gracefully`() {
        assertThrows(BackupCodec.BackupException::class.java) {
            BackupCodec.restoreBackup("this is not json at all", "pass".toCharArray())
        }
    }

    @Test
    fun `non-backup json fails with clear error`() {
        assertThrows(BackupCodec.BackupException::class.java) {
            BackupCodec.restoreBackup("""{"foo": "bar"}""", "pass".toCharArray())
        }
    }

    @Test
    fun `empty database backup works`() {
        val data = BackupCodec.BackupData(emptyList(), emptyList())
        val content = BackupCodec.createBackup(data, "MasterPass123!".toCharArray())
        val restored = BackupCodec.restoreBackup(content, "MasterPass123!".toCharArray())
        assertEquals(0, restored.passwords.size)
        assertEquals(0, restored.categories.size)
    }

    @Test
    fun `large database backup round trip`() {
        val passwords = (1..2000).map { i ->
            PasswordItem(
                id = i.toLong(), title = "سرویس $i", username = "user$i",
                email = "user$i@test.com", password = "Pass$i!xYz",
                notes = "یادداشت شماره $i", categoryId = null
            )
        }
        val data = BackupCodec.BackupData(passwords, emptyList())
        val content = BackupCodec.createBackup(data, "MasterPass123!".toCharArray())
        val restored = BackupCodec.restoreBackup(content, "MasterPass123!".toCharArray())
        assertEquals(2000, restored.passwords.size)
        assertEquals("Pass2000!xYz", restored.passwords[1999].password)
    }
}
