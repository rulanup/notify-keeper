package com.dsh.notifykeeper.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dsh.notifykeeper.core.BriefAction
import com.dsh.notifykeeper.core.BriefFreebie
import com.dsh.notifykeeper.databinding.ItemFreebieBinding
import com.google.android.material.button.MaterialButton

/**
 * 免费资源列表：按接入文档渲染按钮。
 *
 * 未知 type 与非 http/https 地址的按钮直接丢弃；actions 为空时不渲染按钮区；
 * 按钮按数组顺序排列，label 原样显示，style 只影响配色。
 */
class FreebieAdapter(
    private val onAction: (BriefAction) -> Unit,
) : ListAdapter<BriefFreebie, FreebieAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemFreebieBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFreebieBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val freebie = getItem(position)
        val binding = holder.binding
        binding.no.text = freebie.no.toString()
        binding.title.text = freebie.title
        binding.source.text = freebie.source
        binding.source.visibility = if (freebie.source.isBlank()) View.GONE else View.VISIBLE

        val actions = freebie.renderableActions
        binding.actionContainer.removeAllViews()
        binding.actionContainer.visibility = if (actions.isEmpty()) View.GONE else View.VISIBLE
        actions.forEach { action ->
            binding.actionContainer.addView(createButton(binding, action))
        }
    }

    /** 按 style 生成按钮：primary 蓝底白字，danger 红底白字，其余为默认描边。 */
    private fun createButton(binding: ItemFreebieBinding, action: BriefAction): MaterialButton {
        val context = binding.root.context
        val button = MaterialButton(
            context,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle,
        ).apply {
            text = action.label
            isAllCaps = false
            setOnClickListener { onAction(action) }
        }
        when (action.styleName) {
            "primary" -> {
                button.setBackgroundColor(PRIMARY_COLOR)
                button.setTextColor(android.graphics.Color.WHITE)
                button.strokeWidth = 0
            }

            "danger" -> {
                button.setBackgroundColor(DANGER_COLOR)
                button.setTextColor(android.graphics.Color.WHITE)
                button.strokeWidth = 0
            }

            else -> {
                button.setTextColor(PRIMARY_COLOR)
            }
        }
        return button
    }

    override fun onViewRecycled(holder: ViewHolder) {
        holder.binding.actionContainer.removeAllViews()
        super.onViewRecycled(holder)
    }

    companion object {
        private const val PRIMARY_COLOR = 0xFF2E6BE6.toInt()
        private const val DANGER_COLOR = 0xFFD32F2F.toInt()

        private val DIFF = object : DiffUtil.ItemCallback<BriefFreebie>() {
            override fun areItemsTheSame(oldItem: BriefFreebie, newItem: BriefFreebie) = oldItem.no == newItem.no
            override fun areContentsTheSame(oldItem: BriefFreebie, newItem: BriefFreebie) = oldItem == newItem
        }
    }
}
