package com.koroshnova.passwordmanager.ui.edit

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.core.generator.PasswordGenerator
import com.koroshnova.passwordmanager.core.generator.PasswordStrengthMeter
import com.koroshnova.passwordmanager.databinding.FragmentEditBinding
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem
import com.koroshnova.passwordmanager.ui.common.StrengthUi
import kotlinx.coroutines.launch

/**
 * صفحه‌ی افزودن/ویرایش رمز عبور.
 */
class EditFragment : Fragment() {

    private var _binding: FragmentEditBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    private val viewModel: EditPasswordViewModel by viewModels {
        EditPasswordViewModel.Factory(app)
    }

    private var passwordId: Long = -1
    private var existing: PasswordItem? = null
    private var categories: List<Category> = emptyList()
    private var selectedCategoryId: Long? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        passwordId = arguments?.getLong("passwordId", -1L) ?: -1L

        binding.tvHeader.setText(
            if (passwordId > 0) R.string.title_edit_password else R.string.title_add_password
        )

        if (passwordId > 0) viewModel.load(passwordId)
        if (passwordId <= 0 && app.settings.defaultCategoryId > 0) {
            selectedCategoryId = app.settings.defaultCategoryId
        }

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnSave.setOnClickListener { save() }
        binding.btnGenerate.setOnClickListener { generatePassword() }
        binding.btnAddCategory.setOnClickListener { promptNewCategory() }

        binding.etPassword.doAfterTextChanged { text ->
            val strength = PasswordStrengthMeter.measure(text?.toString().orEmpty())
            StrengthUi.apply(binding.strengthBar, binding.tvStrength, strength)
        }

        observe()
    }

    private fun observe() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.loaded.collect { item ->
                        if (item != null && existing == null) {
                            existing = item
                            fill(item)
                        }
                    }
                }
                launch {
                    viewModel.categories.collect { cats ->
                        categories = cats
                        setupCategoryDropdown()
                    }
                }
                launch {
                    viewModel.saveState.collect { state ->
                        when (state) {
                            is EditPasswordViewModel.SaveState.Saved -> {
                                if (isAdded) findNavController().popBackStack()
                            }
                            is EditPasswordViewModel.SaveState.Error -> {
                                Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG)
                                    .show()
                                binding.btnSave.isEnabled = true
                            }
                            is EditPasswordViewModel.SaveState.Saving -> {
                                binding.btnSave.isEnabled = false
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun fill(item: PasswordItem) {
        binding.etTitle.setText(item.title)
        binding.etUsername.setText(item.username)
        binding.etEmail.setText(item.email)
        binding.etPassword.setText(item.password)
        binding.etNotes.setText(item.notes)
        binding.switchFavorite.isChecked = item.isFavorite
        selectedCategoryId = item.categoryId
        setupCategoryDropdown()
    }

    private fun setupCategoryDropdown() {
        val noneLabel = getString(R.string.category_none)
        val names = listOf(noneLabel) + categories.map { it.name }
        val adapter = ArrayAdapter(requireContext(), R.layout.item_dropdown, names)
        binding.dropdownCategory.setAdapter(adapter)

        val selected = categories.find { it.id == selectedCategoryId }
        binding.dropdownCategory.setText(selected?.name ?: noneLabel, false)

        binding.dropdownCategory.setOnItemClickListener { _, _, position, _ ->
            selectedCategoryId = if (position == 0) null else categories[position - 1].id
        }
    }

    private fun generatePassword() {
        val settings = app.settings
        try {
            val password = PasswordGenerator.generate(
                PasswordGenerator.Options(
                    length = settings.genLength,
                    useLowercase = settings.genLowercase,
                    useUppercase = settings.genUppercase,
                    useDigits = settings.genDigits,
                    useSymbols = settings.genSymbols,
                    excludeAmbiguous = settings.genExcludeAmbiguous
                )
            )
            binding.etPassword.setText(password)
        } catch (e: IllegalArgumentException) {
            Snackbar.make(binding.root, e.message.orEmpty(), Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun promptNewCategory() {
        val til = TextInputLayout(requireContext()).apply {
            setPadding(48, 24, 48, 0)
            hint = getString(R.string.hint_category_name)
        }
        val input = TextInputEditText(til.context)
        til.addView(input)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.action_add_category)
            .setView(til)
            .setPositiveButton(R.string.action_save) { _, _ ->
                val name = input.text?.toString()?.trim().orEmpty()
                if (name.isNotEmpty()) {
                    viewModel.addCategory(name) { id ->
                        if (id > 0) selectedCategoryId = id
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun save() {
        val title = binding.etTitle.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        binding.tilTitle.error = null
        binding.tilPassword.error = null

        if (title.isEmpty()) {
            binding.tilTitle.error = getString(R.string.error_title_required)
            return
        }
        if (title.length > 200) {
            binding.tilTitle.error = getString(R.string.error_title_too_long)
            return
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_password_required)
            return
        }

        val base = existing
        val item = PasswordItem(
            id = base?.id ?: 0,
            title = title,
            username = binding.etUsername.text?.toString()?.trim().orEmpty(),
            email = binding.etEmail.text?.toString()?.trim().orEmpty(),
            password = password,
            notes = binding.etNotes.text?.toString().orEmpty(),
            categoryId = selectedCategoryId,
            isFavorite = binding.switchFavorite.isChecked,
            createdAt = base?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModel.save(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
