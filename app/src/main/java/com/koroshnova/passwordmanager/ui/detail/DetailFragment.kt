package com.koroshnova.passwordmanager.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.databinding.FragmentDetailBinding
import com.koroshnova.passwordmanager.domain.model.PasswordItem
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * صفحه‌ی جزئیات رمز — نمایش، کپی امن، ویرایش و حذف.
 */
class DetailFragment : Fragment() {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    private var passwordId: Long = -1
    private var item: PasswordItem? = null
    private var passwordVisible = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        passwordId = arguments?.getLong("passwordId", -1L) ?: -1L

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnEdit.setOnClickListener {
            val args = Bundle().apply { putLong("passwordId", passwordId) }
            findNavController().navigate(R.id.action_detail_to_edit, args)
        }
        binding.btnDelete.setOnClickListener { confirmDelete() }

        binding.btnTogglePassword.setOnClickListener {
            passwordVisible = !passwordVisible
            renderPassword()
        }

        binding.btnCopyPassword.setOnClickListener { copySecure(item?.password) }
        binding.btnCopyUsername.setOnClickListener { copySecure(item?.username) }
        binding.btnCopyEmail.setOnClickListener { copySecure(item?.email) }
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        viewLifecycleOwner.lifecycleScope.launch {
            val loaded = app.repository.getPassword(passwordId)
            if (!isAdded) return@launch
            if (loaded == null) {
                findNavController().popBackStack()
                return@launch
            }
            item = loaded
            render(loaded)
        }
    }

    private fun render(item: PasswordItem) {
        binding.tvTitle.text = item.title

        binding.rowUsername.isVisible = item.username.isNotEmpty()
        binding.tvUsername.text = item.username

        binding.rowEmail.isVisible = item.email.isNotEmpty()
        binding.tvEmail.text = item.email

        binding.rowNotes.isVisible = item.notes.isNotEmpty()
        binding.tvNotes.text = item.notes

        renderPassword()

        val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        binding.tvMeta.text = getString(
            R.string.detail_meta,
            df.format(Date(item.createdAt)),
            df.format(Date(item.updatedAt))
        )
    }

    private fun renderPassword() {
        val password = item?.password.orEmpty()
        binding.tvPassword.text =
            if (passwordVisible) password else "•".repeat(password.length.coerceIn(8, 24))
        binding.btnTogglePassword.setImageResource(
            if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
        )
    }

    private fun copySecure(value: String?) {
        if (value.isNullOrEmpty()) return
        app.secureClipboard.copy(
            getString(R.string.app_name), value, app.settings.clipboardTimeoutSeconds
        )
        Snackbar.make(
            binding.root,
            getString(R.string.msg_copied_with_timeout, app.settings.clipboardTimeoutSeconds),
            Snackbar.LENGTH_SHORT
        ).show()
    }

    private fun confirmDelete() {
        if (!app.settings.confirmDelete) {
            performDelete()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_delete_title)
            .setMessage(getString(R.string.dialog_delete_message, item?.title.orEmpty()))
            .setPositiveButton(R.string.action_delete) { _, _ -> performDelete() }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun performDelete() {
        viewLifecycleOwner.lifecycleScope.launch {
            app.repository.deletePassword(passwordId)
            if (isAdded) findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
