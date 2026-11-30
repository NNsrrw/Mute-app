package com.example.mutemessengers

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.mutemessengers.databinding.ItemAppBinding

class AppAdapter(
    private val items: List<AppInfo>,
    private val selected: MutableSet<String>,
    private val onChanged: () -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    inner class VH(val binding: ItemAppBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.binding.icon.setImageDrawable(item.icon)
        holder.binding.label.text = item.label
        holder.binding.pkg.text = item.packageName
        holder.binding.checkBox.isChecked = item.packageName in selected

        holder.binding.root.setOnClickListener {
            if (item.packageName in selected) selected.remove(item.packageName)
            else selected.add(item.packageName)
            notifyItemChanged(position)
            onChanged()
        }
    }
}
