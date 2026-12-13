package com.dsh.notifykeeper.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dsh.notifykeeper.core.BriefPoint
import com.dsh.notifykeeper.databinding.ItemPointBinding

/** 编号要点列表；按 no 升序渲染，不重排。 */
class PointAdapter : ListAdapter<BriefPoint, PointAdapter.ViewHolder>(DIFF) {

    class ViewHolder(val binding: ItemPointBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPointBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val point = getItem(position)
        holder.binding.no.text = point.no.toString()
        holder.binding.text.text = point.text
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<BriefPoint>() {
            override fun areItemsTheSame(oldItem: BriefPoint, newItem: BriefPoint) = oldItem.no == newItem.no
            override fun areContentsTheSame(oldItem: BriefPoint, newItem: BriefPoint) = oldItem == newItem
        }
    }
}
