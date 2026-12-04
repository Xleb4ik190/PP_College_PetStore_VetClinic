package com.example.zoomagazin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class OrderAdapter(
    private val orders: List<Order>,
    private val onClick: (Order) -> Unit,
    private val onLongClick: (Order) -> Unit // <-- ДОБАВЛЕНО
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    class OrderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvId: TextView = view.findViewById(R.id.tvOrderId)
        val tvStatus: TextView = view.findViewById(R.id.tvOrderStatus)
        val tvInfo: TextView = view.findViewById(R.id.tvOrderInfo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]

        holder.tvId.text = "Заказ #${order.id}"
        holder.tvInfo.text = "${order.customerName} • ${order.totalPrice} ₽"

        holder.tvStatus.text = order.status.title
        when (order.status) {
            OrderStatus.PROCESSING -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_warning)
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.warning))
            }
            OrderStatus.COMPLETED -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_success)
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.success))
            }
            OrderStatus.CANCELLED -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_danger)
                holder.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.danger))
            }
        }

        holder.itemView.setOnClickListener { onClick(order) }

        // ДОБАВЛЕНО: обработка долгого нажатия
        holder.itemView.setOnLongClickListener {
            onLongClick(order)
            true
        }
    }

    override fun getItemCount() = orders.size
}