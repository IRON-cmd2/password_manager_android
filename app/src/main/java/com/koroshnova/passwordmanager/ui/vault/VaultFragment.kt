package com.koroshnova.passwordmanager.ui.vault

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.koroshnova.passwordmanager.PasswordManagerApp
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.data.settings.SettingsManager
import com.koroshnova.passwordmanager.databinding.FragmentVaultBinding
import com.koroshnova.passwordmanager.domain.model.SearchFilter
import com.koroshnova.passwordmanager.domain.model.SortOption
import kotlinx.coroutines.launch

/**
 * صفحه‌ی اصلی گاوصندوق — فهرست رمزها با جستجو، مرتب‌سازی و فیلتر.
 */
class VaultFragment : Fragment() {

    private var _binding: FragmentVaultBinding? = null
    private val binding get() = _binding!!

    private val app: PasswordManagerApp
        get() = requireActivity().application as PasswordManagerApp

    private val viewModel: VaultViewModel by viewModels { VaultViewModel.Factory(app) }

    private lateinit var adapter: PasswordAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVaultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = PasswordAdapter(
            onClick = { /* باز/بسته کردن درون آداپتور انجام می‌شود */ },
            onCopy = { item ->
                app.secureClipboard.copy(
                    getString(R.string.app_name), item.password,
                    app.settings.clipboardTimeoutSeconds
                )
                Snackbar.make(
                    binding.root,
                    getString(R.string.msg_password_copied, app.settings.clipboardTimeoutSeconds),
                    Snackbar.LENGTH_SHORT
                ).show()
            },
            onFavorite = { item -> viewModel.toggleFavorite(item.id) },
            onEdit = { item ->
                val args = Bundle().apply { putLong("passwordId", item.id) }
                findNavController().navigate(R.id.action_vault_to_edit, args)
            },
            onDetail = { item ->
                val args = Bundle().apply { putLong("passwordId", item.id) }
                findNavController().navigate(R.id.action_vault_to_detail, args)
            }
        )

        setupLayoutManager()
        binding.recycler.adapter = adapter
        // پویانمایی‌ها همواره فعال (گزینه از تنظیمات حذف شد)
        binding.recycler.itemAnimator = binding.recycler.itemAnimator

        binding.fabAdd.setOnClickListener {
            val args = Bundle().apply { putLong("passwordId", -1L) }
            findNavController().navigate(R.id.action_vault_to_edit, args)
        }

        binding.etSearch.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }

        binding.btnSort.setOnClickListener { showSortMenu() }
        binding.btnFilter.setOnClickListener { showFilterMenu() }

        binding.chipFavorites.setOnCheckedChangeListener { _, checked ->
            viewModel.setFavoritesOnly(checked)
            if (checked) {
                viewModel.setCategory(null)
                binding.chipAll.isChecked = false
                val group = binding.chipGroupCategories
                for (i in 0 until group.childCount) {
                    val child = group.getChildAt(i)
                    if (child is Chip && child.id != binding.chipFavorites.id && child.id != binding.chipAll.id) {
                        child.isChecked = false
                    }
                }
            } else {
                val group = binding.chipGroupCategories
                val anyCat = (0 until group.childCount).any { idx ->
                    val c = group.getChildAt(idx)
                    c is Chip && c.id != binding.chipAll.id && c.id != binding.chipFavorites.id && c.isChecked
                }
                if (!anyCat) binding.chipAll.isChecked = true
            }
        }
        binding.chipFavorites.isChecked = viewModel.isFavoritesOnly.value

        observe()
    }

    private fun setupLayoutManager() {
        binding.recycler.layoutManager =
            if (app.settings.viewMode == SettingsManager.VIEW_GRID) {
                GridLayoutManager(requireContext(), 2)
            } else {
                LinearLayoutManager(requireContext())
            }
    }

    private fun observe() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.items.collect { list ->
                        adapter.submitList(list)
                        binding.emptyState.isVisible = list.isEmpty()
                    }
                }
                launch {
                    viewModel.categories.collect { cats ->
                        adapter.categories = cats.associateBy { it.id }
                        rebuildCategoryChips(cats)
                    }
                }
            }
        }
    }

    private fun rebuildCategoryChips(categories: List<com.koroshnova.passwordmanager.domain.model.Category>) {
        val group = binding.chipGroupCategories
        // حذف چیپ‌های دسته‌بندی قبلی (به‌جز چیپ علاقه‌مندی‌ها و «همه»)
        val keep = setOf(binding.chipFavorites.id, binding.chipAll.id)
        for (i in group.childCount - 1 downTo 0) {
            val child = group.getChildAt(i)
            if (child.id !in keep) group.removeViewAt(i)
        }
        binding.chipAll.setOnClickListener {
            // پاک کردن همه‌ی فیلترها
            viewModel.setCategory(null)
            viewModel.setFavoritesOnly(false)
            binding.chipFavorites.isChecked = false
            // برداشتن تیک بقیه چیپ‌ها (دسته‌بندی‌ها)
            for (i in 0 until group.childCount) {
                val child = group.getChildAt(i)
                if (child is Chip && child.id != binding.chipAll.id && child.id != binding.chipFavorites.id) {
                    child.isChecked = false
                }
            }
            binding.chipAll.isChecked = true
        }
        categories.forEach { cat ->
            val chip = Chip(requireContext()).apply {
                text = cat.name
                isCheckable = true
                isChecked = viewModel.currentCategory.value == cat.id
                setOnClickListener {
                    // انتخاب تک‌انتخابی دسته‌بندی‌ها
                    for (i in 0 until group.childCount) {
                        val child = group.getChildAt(i)
                        if (child is Chip && child != this && child.id != binding.chipFavorites.id) {
                            child.isChecked = false
                        }
                    }
                    viewModel.setCategory(if (isChecked) cat.id else null)
                    if (isChecked) binding.chipAll.isChecked = false
                    else {
                        // اگر هیچ دسته‌بندی‌ای انتخاب نشده و علاقه‌مندی‌ها هم تیک نخورده، «همه» انتخاب شود
                        val anyCat = (0 until group.childCount).any { idx ->
                            val c = group.getChildAt(idx)
                            c is Chip && c.id != binding.chipAll.id && c.id != binding.chipFavorites.id && c.isChecked
                        }
                        if (!anyCat && !binding.chipFavorites.isChecked) {
                            binding.chipAll.isChecked = true
                        }
                    }
                }
            }
            group.addView(chip)
        }
        // تیک اولیه «همه»
        val anyCat = viewModel.currentCategory.value != null
        binding.chipAll.isChecked = !anyCat && !viewModel.isFavoritesOnly.value
    }

    private fun showSortMenu() {
        val popup = PopupMenu(requireContext(), binding.btnSort)
        val options = listOf(
            SortOption.TITLE_ASC to getString(R.string.sort_title_asc),
            SortOption.TITLE_DESC to getString(R.string.sort_title_desc),
            SortOption.NEWEST to getString(R.string.sort_newest),
            SortOption.OLDEST to getString(R.string.sort_oldest),
            SortOption.RECENTLY_UPDATED to getString(R.string.sort_recently_updated)
        )
        options.forEachIndexed { index, (_, title) ->
            popup.menu.add(0, index, index, title)
        }
        popup.setOnMenuItemClickListener { menuItem ->
            viewModel.setSort(options[menuItem.itemId].first)
            true
        }
        popup.show()
    }

    private fun showFilterMenu() {
        val popup = PopupMenu(requireContext(), binding.btnFilter)
        val options = listOf(
            SearchFilter.ALL to getString(R.string.filter_all_fields),
            SearchFilter.TITLE_ONLY to getString(R.string.filter_title),
            SearchFilter.USERNAME to getString(R.string.filter_username),
            SearchFilter.EMAIL to getString(R.string.filter_email),
            SearchFilter.NOTES to getString(R.string.filter_notes)
        )
        options.forEachIndexed { index, (_, title) ->
            popup.menu.add(0, index, index, title)
        }
        popup.setOnMenuItemClickListener { menuItem ->
            viewModel.setSearchFilter(options[menuItem.itemId].first)
            true
        }
        popup.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.recycler.adapter = null
        _binding = null
    }
}
