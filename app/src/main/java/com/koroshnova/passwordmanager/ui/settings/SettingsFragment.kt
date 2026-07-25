package com.koroshnova.passwordmanager.ui.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.core.crypto.SessionKeyHolder
import com.koroshnova.passwordmanager.data.backup.BackupCodec
import com.koroshnova.passwordmanager.data.settings.SettingsManager
import com.koroshnova.passwordmanager.domain.model.SearchFilter
import com.koroshnova.passwordmanager.domain.model.SortOption
import com.koroshnova.passwordmanager.databinding.FragmentSettingsBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * صفحه‌ی تنظیمات — شخصی‌سازی، امنیت، پشتیبان‌گیری و بازیابی.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    private val settings: SettingsManager
        get() = app.settings

    // ---------- SAF: انتخاب محل ذخیره‌ی پشتیبان توسط کاربر ----------

    private val createBackupLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri -> promptBackupPassword(uri) }
            }
        }

    private val openRestoreLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { uri -> promptRestorePassword(uri) }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindTheme()
        bindAccent()
        bindFont()
        bindView()
        bindBehavior()
        bindSecurity()
        bindBackup()
        bindAbout()
    }

    // ---------- ظاهر ----------

    private fun bindTheme() {
        val labels = listOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        binding.rowTheme.setOnClickListener {
            singleChoice(getString(R.string.pref_theme), labels, settings.themeMode) { index ->
                settings.themeMode = index
                app.applyTheme()
            }
        }
        binding.tvThemeValue.text = labels[settings.themeMode.coerceIn(0, 2)]
    }

    private fun bindAccent() {
        val labels = listOf(
            getString(R.string.color_purple),
            getString(R.string.color_blue),
            getString(R.string.color_green),
            getString(R.string.color_red),
            getString(R.string.color_rose),
            getString(R.string.color_orange)
        )
        val current = SettingsManager.ACCENT_COLORS.indexOf(settings.accentColor)
            .coerceAtLeast(0)
        binding.tvAccentValue.text = labels[current]
        binding.rowAccent.setOnClickListener {
            singleChoice(getString(R.string.pref_accent), labels, current) { index ->
                settings.accentColor = SettingsManager.ACCENT_COLORS[index]
            }
        }
    }

    private fun bindFont() {
        val labels = listOf(
            getString(R.string.font_small),
            getString(R.string.font_normal),
            getString(R.string.font_large)
        )
        binding.tvFontValue.text = labels[settings.fontScaleIndex.coerceIn(0, 2)]
        binding.rowFont.setOnClickListener {
            singleChoice(getString(R.string.pref_font_size), labels, settings.fontScaleIndex) {
                settings.fontScaleIndex = it
            }
        }
    }

    private fun bindView() {
        val labels = listOf(getString(R.string.view_list), getString(R.string.view_grid))
        binding.tvViewValue.text = labels[settings.viewMode.coerceIn(0, 1)]
        binding.rowView.setOnClickListener {
            singleChoice(getString(R.string.pref_view_mode), labels, settings.viewMode) {
                settings.viewMode = it
            }
        }

        binding.switchAnimations.isChecked = settings.animationsEnabled
        binding.switchAnimations.setOnCheckedChangeListener { _, checked ->
            if (checked != settings.animationsEnabled) settings.animationsEnabled = checked
        }
    }

    // ---------- رفتار ----------

    private fun bindBehavior() {
        val startupLabels = listOf(
            getString(R.string.startup_all),
            getString(R.string.startup_favorites),
            getString(R.string.startup_generator)
        )
        binding.tvStartupValue.text = startupLabels[settings.startupPage.coerceIn(0, 2)]
        binding.rowStartup.setOnClickListener {
            singleChoice(getString(R.string.pref_startup), startupLabels, settings.startupPage) {
                settings.startupPage = it
            }
        }

        val sortLabels = listOf(
            getString(R.string.sort_title_asc),
            getString(R.string.sort_title_desc),
            getString(R.string.sort_newest),
            getString(R.string.sort_oldest),
            getString(R.string.sort_recently_updated)
        )
        binding.tvSortValue.text = sortLabels[settings.defaultSort.ordinal]
        binding.rowSort.setOnClickListener {
            singleChoice(
                getString(R.string.pref_default_sort), sortLabels, settings.defaultSort.ordinal
            ) {
                settings.defaultSort = SortOption.entries[it]
            }
        }

        val filterLabels = listOf(
            getString(R.string.filter_all_fields),
            getString(R.string.filter_title),
            getString(R.string.filter_username),
            getString(R.string.filter_email),
            getString(R.string.filter_notes)
        )
        binding.tvFilterValue.text = filterLabels[settings.defaultSearchFilter.ordinal]
        binding.rowFilter.setOnClickListener {
            singleChoice(
                getString(R.string.pref_default_filter), filterLabels,
                settings.defaultSearchFilter.ordinal
            ) {
                settings.defaultSearchFilter = SearchFilter.entries[it]
            }
        }

        binding.rowDefaultCategory.setOnClickListener { pickDefaultCategory() }

        binding.switchConfirmDelete.isChecked = settings.confirmDelete
        binding.switchConfirmDelete.setOnCheckedChangeListener { _, checked ->
            if (checked != settings.confirmDelete) settings.confirmDelete = checked
        }
    }

    private fun pickDefaultCategory() {
        viewLifecycleOwner.lifecycleScope.launch {
            val categories = app.repository.getCategories()
            val labels = listOf(getString(R.string.category_none)) + categories.map { it.name }
            val currentIndex = categories.indexOfFirst { it.id == settings.defaultCategoryId }
                .let { if (it >= 0) it + 1 else 0 }
            singleChoice(getString(R.string.pref_default_category), labels, currentIndex) { index ->
                settings.defaultCategoryId =
                    if (index == 0) -1L else categories[index - 1].id
            }
        }
    }

    // ---------- امنیت ----------

    private fun bindSecurity() {
        val lockOptions = listOf(0, 30, 60, 300, 600, -1)
        val lockLabels = listOf(
            getString(R.string.lock_immediately),
            getString(R.string.lock_30s),
            getString(R.string.lock_1m),
            getString(R.string.lock_5m),
            getString(R.string.lock_10m),
            getString(R.string.lock_never)
        )
        val currentLock = lockOptions.indexOf(settings.autoLockTimeoutSeconds).coerceAtLeast(0)
        binding.tvAutoLockValue.text = lockLabels[currentLock]
        binding.rowAutoLock.setOnClickListener {
            singleChoice(getString(R.string.pref_auto_lock), lockLabels, currentLock) {
                settings.autoLockTimeoutSeconds = lockOptions[it]
            }
        }

        val clipOptions = listOf(10, 30, 60, 120)
        val clipLabels = clipOptions.map { getString(R.string.clip_seconds, it) }
        val currentClip = clipOptions.indexOf(settings.clipboardTimeoutSeconds).coerceAtLeast(0)
        binding.tvClipboardValue.text = clipLabels[currentClip]
        binding.rowClipboard.setOnClickListener {
            singleChoice(getString(R.string.pref_clipboard_timeout), clipLabels, currentClip) {
                settings.clipboardTimeoutSeconds = clipOptions[it]
            }
        }

        binding.rowChangeMaster.setOnClickListener { promptChangeMasterPassword() }

        binding.rowLockNow.setOnClickListener {
            app.vaultManager.lock()
            findNavController().navigate(R.id.action_global_lock)
        }
    }

    private fun promptChangeMasterPassword() {
        val container = layoutInflater.inflate(R.layout.dialog_change_master, null)
        val etCurrent = container.findViewById<TextInputEditText>(R.id.etCurrent)
        val etNew = container.findViewById<TextInputEditText>(R.id.etNew)
        val etConfirm = container.findViewById<TextInputEditText>(R.id.etConfirmNew)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.pref_change_master)
            .setView(container)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val current = etCurrent.text?.toString().orEmpty()
                val newPass = etNew.text?.toString().orEmpty()
                val confirm = etConfirm.text?.toString().orEmpty()

                when {
                    newPass.length < 8 ->
                        snack(getString(R.string.error_master_min_length))
                    newPass != confirm ->
                        snack(getString(R.string.error_passwords_mismatch))
                    else -> viewLifecycleOwner.lifecycleScope.launch {
                        val ok = withContext(Dispatchers.Default) {
                            app.vaultManager.changeMasterPassword(
                                current.toCharArray(), newPass.toCharArray()
                            )
                        }
                        snack(
                            if (ok) getString(R.string.msg_master_changed)
                            else getString(R.string.error_wrong_master_password)
                        )
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    // ---------- پشتیبان‌گیری ----------

    private fun bindBackup() {
        binding.tvBackupNameValue.text = settings.backupFileName
        binding.rowBackupName.setOnClickListener { promptBackupFileName() }

        binding.rowBackup.setOnClickListener {
            val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "${settings.backupFileName}-$timestamp.json")
            }
            createBackupLauncher.launch(intent)
        }

        binding.rowRestore.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            openRestoreLauncher.launch(intent)
        }

        binding.rowResetSettings.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.pref_reset_settings)
                .setMessage(R.string.dialog_reset_settings_message)
                .setPositiveButton(R.string.action_reset) { _, _ ->
                    settings.resetToDefaults()
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
        }
    }

    private fun promptBackupFileName() {
        val til = TextInputLayout(requireContext()).apply {
            setPadding(48, 24, 48, 0)
            hint = getString(R.string.pref_backup_name)
        }
        val input = TextInputEditText(til.context).apply {
            setText(settings.backupFileName)
        }
        til.addView(input)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.pref_backup_name)
            .setView(til)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty()
                    .replace(Regex("[^A-Za-z0-9\\-_]"), "")
                if (name.isNotEmpty()) {
                    settings.backupFileName = name
                    binding.tvBackupNameValue.text = name
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun promptBackupPassword(uri: android.net.Uri) {
        promptPassword(getString(R.string.dialog_backup_password_title)) { password ->
            performBackup(uri, password)
        }
    }

    private fun promptRestorePassword(uri: android.net.Uri) {
        promptPassword(getString(R.string.dialog_restore_password_title)) { password ->
            confirmRestore(uri, password)
        }
    }

    private fun promptPassword(title: String, onDone: (String) -> Unit) {
        val til = TextInputLayout(
            requireContext(), null,
            com.google.android.material.R.attr.textInputOutlinedStyle
        ).apply {
            setPadding(48, 24, 48, 0)
            hint = getString(R.string.hint_master_password)
            endIconMode = TextInputLayout.END_ICON_PASSWORD_TOGGLE
        }
        val input = TextInputEditText(til.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        til.addView(input)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(R.string.dialog_backup_password_message)
            .setView(til)
            .setPositiveButton(R.string.action_continue) { _, _ ->
                val password = input.text?.toString().orEmpty()
                if (password.length >= 8) onDone(password)
                else snack(getString(R.string.error_master_min_length))
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun performBackup(uri: android.net.Uri, password: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val passwords = app.repository.getAllDecrypted()
                val categories = app.repository.getCategories()
                val content = withContext(Dispatchers.Default) {
                    BackupCodec.createBackup(
                        BackupCodec.BackupData(passwords, categories),
                        password.toCharArray()
                    )
                }
                withContext(Dispatchers.IO) {
                    requireContext().contentResolver.openOutputStream(uri, "wt")?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw java.io.IOException("خروجی باز نشد")
                }
                snack(getString(R.string.msg_backup_success, passwords.size))
            } catch (e: java.io.IOException) {
                snack(getString(R.string.error_backup_io))
            } catch (e: Exception) {
                snack(getString(R.string.error_backup_failed))
            }
        }
    }

    private fun confirmRestore(uri: android.net.Uri, password: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_restore_title)
            .setMessage(R.string.dialog_restore_message)
            .setPositiveButton(R.string.action_restore) { _, _ ->
                performRestore(uri, password)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun performRestore(uri: android.net.Uri, password: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    requireContext().contentResolver.openInputStream(uri)?.use { input ->
                        // محدودیت اندازه‌ی فایل: 50MB برای جلوگیری از کمبود حافظه
                        val bytes = input.readBytes()
                        require(bytes.size <= 50 * 1024 * 1024) { "فایل بیش از حد بزرگ است" }
                        String(bytes, Charsets.UTF_8)
                    } ?: throw java.io.IOException("فایل باز نشد")
                }
                val data = withContext(Dispatchers.Default) {
                    BackupCodec.restoreBackup(content, password.toCharArray())
                }
                if (!SessionKeyHolder.isUnlocked) {
                    snack(getString(R.string.error_vault_locked))
                    return@launch
                }
                app.repository.replaceAll(data.passwords, data.categories)
                snack(getString(R.string.msg_restore_success, data.passwords.size))
            } catch (e: BackupCodec.BackupException) {
                snack(e.message ?: getString(R.string.error_restore_failed))
            } catch (e: java.io.IOException) {
                snack(getString(R.string.error_restore_io))
            } catch (e: Exception) {
                snack(getString(R.string.error_restore_failed))
            }
        }
    }

    // ---------- درباره ----------

    private fun bindAbout() {
        binding.tvVersion.text = getString(
            R.string.about_version,
            requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0).versionName
        )
    }

    // ---------- ابزار ----------

    private fun singleChoice(
        title: String,
        labels: List<String>,
        currentIndex: Int,
        onSelected: (Int) -> Unit
    ) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setSingleChoiceItems(labels.toTypedArray(), currentIndex) { dialog, index ->
                dialog.dismiss()
                onSelected(index)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun snack(message: String) {
        if (isAdded) Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
