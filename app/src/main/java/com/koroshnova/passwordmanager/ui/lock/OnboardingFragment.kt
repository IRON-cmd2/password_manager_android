package com.koroshnova.passwordmanager.ui.lock

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.core.generator.PasswordStrengthMeter
import com.koroshnova.passwordmanager.databinding.FragmentOnboardingBinding
import com.koroshnova.passwordmanager.ui.common.StrengthUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * راه‌اندازی اولیه — تعیین رمز اصلی.
 */
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etPassword.doAfterTextChanged { text ->
            val strength = PasswordStrengthMeter.measure(text?.toString().orEmpty())
            StrengthUi.apply(binding.strengthBar, binding.tvStrength, strength)
        }

        binding.btnCreate.setOnClickListener { create() }
    }

    private fun create() {
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirm.text?.toString().orEmpty()

        binding.tilPassword.error = null
        binding.tilConfirm.error = null

        if (password.length < 8) {
            binding.tilPassword.error = getString(R.string.error_master_min_length)
            return
        }
        val strength = PasswordStrengthMeter.measure(password)
        if (strength.score < PasswordStrengthMeter.Strength.MEDIUM.score) {
            binding.tilPassword.error = getString(R.string.error_master_too_weak)
            return
        }
        if (password != confirm) {
            binding.tilConfirm.error = getString(R.string.error_passwords_mismatch)
            return
        }

        binding.btnCreate.isEnabled = false
        binding.progress.isVisible = true

        viewLifecycleOwner.lifecycleScope.launch {
            withContext(Dispatchers.Default) {
                app.vaultManager.initialize(password.toCharArray())
            }
            if (!isAdded) return@launch
            findNavController().navigate(R.id.action_onboarding_to_vault)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
