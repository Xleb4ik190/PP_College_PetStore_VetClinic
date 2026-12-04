package com.example.zoomagazin

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PetsActivity : BaseActivity(), PetAdapter.OnPetClick {

    private lateinit var db: AppDatabase
    private lateinit var adapter: PetAdapter
    private val pets = mutableListOf<Pet>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pets)

        db = AppDatabase.getDatabase(this)

        findViewById<TextView>(R.id.tvTitle).text = "Питомцы"
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvPets)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = PetAdapter(pets, this)
        rv.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddEditPetActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            // Берем питомцев из Room
            val dbPets = withContext(Dispatchers.IO) { db.shopDao().getAllPetsList() }

            pets.clear()
            // Мапим PetEntity в Pet (для адаптера)
            pets.addAll(dbPets.map {
                Pet(
                    id = it.id.toLong(),
                    name = it.name,
                    type = it.species,
                    breed = it.breed,
                    ownerId = it.ownerId.toLong()
                )
            })
            adapter.notifyDataSetChanged()
        }
    }

    override fun onClick(p: Pet) {
        startActivity(Intent(this, AddEditPetActivity::class.java).apply {
            putExtra(AddEditPetActivity.EXTRA_ID, p.id.toInt())
        })
    }

    override fun onLongClick(p: Pet) {
        AlertDialog.Builder(this)
            .setTitle("Удалить питомца?")
            .setMessage("Удалить ${p.name}?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    val petEntity = withContext(Dispatchers.IO) { db.shopDao().getPetById(p.id.toInt()) }
                    if (petEntity != null) {
                        withContext(Dispatchers.IO) { db.shopDao().deletePet(petEntity) }
                    }
                    refresh()
                    Toast.makeText(this@PetsActivity, "Удалено", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}