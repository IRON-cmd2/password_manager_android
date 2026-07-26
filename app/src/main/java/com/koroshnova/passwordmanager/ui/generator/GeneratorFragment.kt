package com.koroshnova.passwordmanager.ui.generator

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.core.generator.PasswordGenerator
import com.koroshnova.passwordmanager.core.generator.PasswordStrengthMeter
import com.koroshnova.passwordmanager.databinding.FragmentGeneratorBinding
import com.koroshnova.passwordmanager.ui.common.StrengthUi

/**
 * صفحه‌ی تولیدکننده‌ی رمز عبور امن.
 */
class GeneratorFragment : Fragment() {

    private var _binding: FragmentGeneratorBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGeneratorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val settings = app.settings

        binding.sliderLength.value = settings.genLength.toFloat().coerceIn(4f, 64f)
        binding.tvLength.text = getString(R.string.gen_length, settings.genLength)
        binding.switchLowercase.isChecked = settings.genLowercase
        binding.switchUppercase.isChecked = settings.genUppercase
        binding.switchDigits.isChecked = settings.genDigits
        binding.switchSymbols.isChecked = settings.genSymbols
        // تیک روشن = مبهم‌ها مجاز (exclude = false)؛ تیک خاموش = حذف شوند (exclude = true)
        binding.switchAmbiguous.isChecked = !settings.genExcludeAmbiguous

        binding.sliderLength.addOnChangeListener { _, value, _ ->
            settings.genLength = value.toInt()
            binding.tvLength.text = getString(R.string.gen_length, value.toInt())
        }
        binding.switchLowercase.setOnCheckedChangeListener { _, c -> settings.genLowercase = c }
        binding.switchUppercase.setOnCheckedChangeListener { _, c -> settings.genUppercase = c }
        binding.switchDigits.setOnCheckedChangeListener { _, c -> settings.genDigits = c }
        binding.switchSymbols.setOnCheckedChangeListener { _, c -> settings.genSymbols = c }
        binding.switchAmbiguous.setOnCheckedChangeListener { _, c ->
            settings.genExcludeAmbiguous = !c
        }

        binding.btnGenerate.setOnClickListener { generate() }
        binding.btnCopy.setOnClickListener { copy() }

        generate()
    }

    private fun generate() {
        try {
            val password = PasswordGenerator.generate(
                PasswordGenerator.Options(
                    length = binding.sliderLength.value.toInt(),
                    useLowercase = binding.switchLowercase.isChecked,
                    useUppercase = binding.switchUppercase.isChecked,
                    useDigits = binding.switchDigits.isChecked,
                    useSymbols = binding.switchSymbols.isChecked,
                    excludeAmbiguous = !binding.switchAmbiguous.isChecked
                )
            )
            binding.tvGenerated.text = password
            val strength = PasswordStrengthMeter.measure(password)
            StrengthUi.apply(binding.strengthBar, binding.tvStrength, strength)
        } catch (e: IllegalArgumentException) {
            Snackbar.make(
                binding.root,
                getString(R.string.error_select_charset),
                Snackbar.LENGTH_SHORT
            ).show()
        }
    }

    private fun copy() {
        val password = binding.tvGenerated.text?.toString().orEmpty()
        if (password.isEmpty()) return
        app.secureClipboard.copy(
            getString(R.string.app_name), password, app.settings.clipboardTimeoutSeconds
        )
        Snackbar.make(
            binding.root,
            getString(R.string.msg_copied_with_timeout, app.settings.clipboardTimeoutSeconds),
            Snackbar.LENGTH_SHORT
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
