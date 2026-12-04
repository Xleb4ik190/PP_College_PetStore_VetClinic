package com.example.zoomagazin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PetAdapter(
    private val items: MutableList<Pet>,
    private val listener: OnPetClick
) : RecyclerView.Adapter<PetAdapter.PetViewHolder>() {

    interface OnPetClick {
        fun onClick(p: Pet)
        fun onLongClick(p: Pet)
    }

    class PetViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvName)
        val tvType: TextView = view.findViewById(R.id.tvType)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pet, parent, false)
        return PetViewHolder(view)
    }

    override fun onBindViewHolder(holder: PetViewHolder, position: Int) {
        val p = items[position]
        holder.tvName.text = "🐾 ${p.name}"
        holder.tvType.text = "${p.type} • ${p.breed ?: "Порода не указана"}"

        holder.itemView.setOnClickListener { listener.onClick(p) }
        holder.itemView.setOnLongClickListener {
            listener.onLongClick(p)
            true
        }
    }

    override fun getItemCount() = items.size
}