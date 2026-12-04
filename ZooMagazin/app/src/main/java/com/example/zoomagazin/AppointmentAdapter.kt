package com.example.zoomagazin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class AppointmentAdapter(
    private val items: MutableList<Appointment>,
    private val listener: OnAppointmentClick
) : RecyclerView.Adapter<AppointmentAdapter.ViewHolder>() {

    interface OnAppointmentClick {
        fun onClick(a: Appointment)
        fun onLongClick(a: Appointment)
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvPetName: TextView = view.findViewById(R.id.tvPetName)
        val tvServiceAndDate: TextView = view.findViewById(R.id.tvServiceAndDate)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_appointment, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val a = items[position]
        holder.tvPetName.text = a.petName
        holder.tvServiceAndDate.text = "${a.service} • ${a.date}"
        holder.tvStatus.text = a.status

        // Красим бейдж в зависимости от статуса
        val context = holder.itemView.context
        when (a.status) {
            "Завершён" -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_success)
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.success))
            }
            "В процессе" -> {
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_warning)
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.warning))
            }
            else -> { // Запланировано
                holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_info)
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.badge_info_text))
            }
        }

        holder.itemView.setOnClickListener { listener.onClick(a) }
        holder.itemView.setOnLongClickListener {
            listener.onLongClick(a)
            true
        }
    }

    override fun getItemCount() = items.size
}