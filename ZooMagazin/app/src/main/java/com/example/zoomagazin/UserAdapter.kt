package com.example.zoomagazin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class UserAdapter(
    private val items: MutableList<UserEntity>,
    private val listener: OnUserClick
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    interface OnUserClick {
        fun onClick(c: UserEntity)
        fun onLongClick(c: UserEntity)
    }

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvPhone: TextView = view.findViewById(R.id.tvPhone)
        val tvAddress: TextView = view.findViewById(R.id.tvAddress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_client, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val c = items[position]
        holder.tvName.text = c.fullName
        holder.tvPhone.text = c.phone
        holder.tvAddress.text = c.address ?: ""
        holder.tvAddress.visibility = if (c.address.isNullOrEmpty()) View.GONE else View.VISIBLE

        holder.itemView.setOnClickListener { listener.onClick(c) }
        holder.itemView.setOnLongClickListener {
            listener.onLongClick(c)
            true
        }
    }

    override fun getItemCount() = items.size
}