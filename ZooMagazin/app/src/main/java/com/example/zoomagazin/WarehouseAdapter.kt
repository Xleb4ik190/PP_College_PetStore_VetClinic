package com.example.zoomagazin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class WarehouseAdapter(
    private val items: List<WarehouseItem>,
    private val onClick: (WarehouseItem) -> Unit,
    private val onLongClick: (WarehouseItem) -> Unit // ДОБАВЛЕНО
) : RecyclerView.Adapter<WarehouseAdapter.WarehouseViewHolder>() {

    class WarehouseViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvItemName)
        val tvInfo: TextView = view.findViewById(R.id.tvItemInfo)
        val tvBadge: TextView = view.findViewById(R.id.tvQuantityBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WarehouseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_warehouse, parent, false)
        return WarehouseViewHolder(view)
    }

    override fun onBindViewHolder(holder: WarehouseViewHolder, position: Int) {
        val item = items[position]

        holder.tvName.text = item.name
        holder.tvInfo.text = "${item.category} • ${item.price} ₽"
        holder.tvBadge.text = "${item.quantity} шт."

        if (item.quantity < 5) {
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_danger)
            holder.tvBadge.setTextColor(holder.itemView.context.getColor(R.color.danger))
        } else {
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_success)
            holder.tvBadge.setTextColor(holder.itemView.context.getColor(R.color.success))
        }

        holder.itemView.setOnClickListener { onClick(item) }
        // ДОБАВЛЕНО: обработка долгого нажатия
        holder.itemView.setOnLongClickListener {
            onLongClick(item)
            true
        }
    }

    override fun getItemCount() = items.size

}