package com.koroshnova.passwordmanager.ui.lock

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.databinding.FragmentLockBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * صفحه‌ی قفل — ورود با رمز اصلی.
 * محافظت در برابر حدس زدن: تأخیر فزاینده پس از تلاش‌های ناموفق.
 */
class LockFragment : Fragment() {

    private var _binding: FragmentLockBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    private var failedAttempts = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLockBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (!app.vaultManager.isInitialized) {
            findNavController().navigate(R.id.action_lock_to_onboarding)
            return
        }

        binding.btnUnlock.setOnClickListener { attemptUnlock() }
        binding.etPassword.setOnEditorActionListener { _, _, _ ->
            attemptUnlock(); true
        }
    }

    private fun attemptUnlock() {
        val password = binding.etPassword.text?.toString().orEmpty()
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_enter_master_password)
            return
        }
        binding.tilPassword.error = null
        setLoading(true)

        viewLifecycleOwner.lifecycleScope.launch {
            // تأخیر فزاینده در برابر حملات حدس رمز
            if (failedAttempts >= 3) {
                delay((failedAttempts - 2) * 1500L)
            }
            val ok = withContext(Dispatchers.Default) {
                app.vaultManager.unlock(password.toCharArray())
            }
            if (!isAdded) return@launch
            setLoading(false)
            if (ok) {
                failedAttempts = 0
                binding.etPassword.text?.clear()
                // صفحه‌ی شروع بر اساس تنظیمات کاربر
                if (app.settings.startupPage ==
                    com.koroshnova.passwordmanager.data.settings.SettingsManager.STARTUP_GENERATOR
                ) {
                    findNavController().navigate(R.id.action_lock_to_generator)
                } else {
                    findNavController().navigate(R.id.action_lock_to_vault)
                }
            } else {
                failedAttempts++
                binding.tilPassword.error = getString(R.string.error_wrong_master_password)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.isVisible = loading
        binding.btnUnlock.isEnabled = !loading
        binding.etPassword.isEnabled = !loading
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
