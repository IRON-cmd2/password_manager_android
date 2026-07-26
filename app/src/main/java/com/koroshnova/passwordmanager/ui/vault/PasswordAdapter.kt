package com.koroshnova.passwordmanager.ui.vault

import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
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
 *
 * رفتار جدید (باگ ۹):
 * - لمس روی کارت یک بخش بازشونده‌ی داخل همان کارت را باز/بسته می‌کند
 *   که شامل رمز با دکمه‌ی چشم، نام کاربری، ایمیل و دو دکمه‌ی ویرایش/جزئیات کامل است.
 * - فقط یک کارت در هر لحظه باز است.
 */
class PasswordAdapter(
    private val onClick: (PasswordItem) -> Unit,
    private val onCopy: (PasswordItem) -> Unit,
    private val onFavorite: (PasswordItem) -> Unit,
    private val onEdit: (PasswordItem) -> Unit = {},
    private val onDetail: (PasswordItem) -> Unit = {}
) : ListAdapter<PasswordItem, PasswordAdapter.Holder>(Diff) {

    var categories: Map<Long, Category> = emptyMap()

    /** شناسه‌ی کارت باز شده (-1 یعنی هیچ‌کدام) */
    private var expandedId: Long = -1L

    object Diff : DiffUtil.ItemCallback<PasswordItem>() {
        override fun areItemsTheSame(oldItem: PasswordItem, newItem: PasswordItem) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: PasswordItem, newItem: PasswordItem) =
            oldItem == newItem
    }

    inner class Holder(private val binding: ItemPasswordBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private var passwordVisible: Boolean = false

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

            // ستاره‌ی زرد در صورت علاقه‌مندی
            val starRes = if (item.isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star_outline
            binding.btnFavorite.setImageResource(starRes)
            if (item.isFavorite) {
                binding.btnFavorite.colorFilter = PorterDuffColorFilter(
                    0xFFFFC107.toInt(), PorterDuff.Mode.SRC_IN
                )
            } else {
                binding.btnFavorite.clearColorFilter()
            }

            // نمایش/عدم نمایش بخش بازشونده
            val isExpanded = expandedId == item.id
            binding.expandSection.isVisible = isExpanded
            if (isExpanded) {
                passwordVisible = false
                updatePasswordVisibility(item)
                binding.tvExpandUsername.text = item.username
                binding.tvExpandUsername.isVisible = item.username.isNotEmpty()
                binding.tvExpandEmail.text = item.email
                binding.tvExpandEmail.isVisible = item.email.isNotEmpty()
                binding.labelUsername.isVisible = item.username.isNotEmpty()
                binding.labelEmail.isVisible = item.email.isNotEmpty()

                binding.btnTogglePassword.setOnClickListener {
                    passwordVisible = !passwordVisible
                    updatePasswordVisibility(item)
                }
                binding.btnEditExpanded.setOnClickListener { onEdit(item) }
                binding.btnDetailExpanded.setOnClickListener { onDetail(item) }
                // کپی رمز از داخل کارت هم در دسترس باشد
                binding.btnCopyExpanded.setOnClickListener { onCopy(item) }
            }

            // کلیک روی کارت = باز/بسته کردن بخش بازشونده
            binding.root.setOnClickListener {
                val newExpanded = if (expandedId == item.id) -1L else item.id
                val oldExpanded = expandedId
                expandedId = newExpanded
                if (oldExpanded != -1L) notifyItemChangedById(oldExpanded)
                if (newExpanded != -1L) notifyItemChangedById(newExpanded)
            }
            // جلوگیری از انتشار کلیک از بخش بازشونده به کارت
            binding.expandSection.setOnClickListener { /* مصرف رویداد */ }
            binding.btnCopy.setOnClickListener { onCopy(item) }
            binding.btnFavorite.setOnClickListener { onFavorite(item) }
        }

        private fun updatePasswordVisibility(item: PasswordItem) {
            binding.tvExpandPassword.text = if (passwordVisible) {
                item.password
            } else {
                "•".repeat(item.password.length.coerceAtMost(16))
            }
            binding.btnTogglePassword.setImageResource(
                if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
            )
        }
    }

    private fun notifyItemChangedById(id: Long) {
        for (i in 0 until itemCount) {
            if (getItem(i).id == id) {
                notifyItemChanged(i)
                break
            }
        }
    }

    fun collapseAll() {
        if (expandedId != -1L) {
            val old = expandedId
            expandedId = -1L
            notifyItemChangedById(old)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemPasswordBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position))
    }
}
