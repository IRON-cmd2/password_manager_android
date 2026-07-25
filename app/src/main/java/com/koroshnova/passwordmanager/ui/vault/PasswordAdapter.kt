package com.koroshnova.passwordmanager.ui.vault

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.koroshnova.passwordmanager.R
import com.koroshnova.passwordmanager.databinding.ItemPasswordBinding
import com.koroshnova.passwordmanager.domain.model.Category
import com.koroshnova.passwordmanager.domain.model.PasswordItem

/**
 * آداپتور فهرست رمزها (لیست/شبکه‌ای).
 */
class PasswordAdapter(
    private val onClick: (PasswordItem) -> Unit,
    private val onCopy: (PasswordItem) -> Unit,
    private val onFavorite: (PasswordItem) -> Unit
) : ListAdapter<PasswordItem, PasswordAdapter.Holder>(Diff) {

    var categories: Map<Long, Category> = emptyMap()

    object Diff : DiffUtil.ItemCallback<PasswordItem>() {
        override fun areItemsTheSame(oldItem: PasswordItem, newItem: PasswordItem) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: PasswordItem, newItem: PasswordItem) =
            oldItem == newItem
    }

    inner class Holder(private val binding: ItemPasswordBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PasswordItem) {
            binding.tvTitle.text = item.title
            val subtitle = item.username.ifEmpty { item.email }
            binding.tvSubtitle.text = subtitle
            binding.tvSubtitle.isVisible = subtitle.isNotEmpty()

            val letter = item.title.firstOrNull()?.uppercase() ?: "؟"
            binding.tvAvatar.text = letter

            val category = item.categoryId?.let { categories[it] }
            binding.tvCategory.isVisible = category != null
            binding.tvCategory.text = category?.name

            binding.btnFavorite.setImageResource(
                if (item.isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star_outline
            )

            binding.root.setOnClickListener { onClick(item) }
            binding.btnCopy.setOnClickListener { onCopy(item) }
            binding.btnFavorite.setOnClickListener { onFavorite(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemPasswordBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }
}
