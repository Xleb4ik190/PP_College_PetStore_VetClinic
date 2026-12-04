package com.example.zoomagazin

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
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

class ClientsActivity : BaseActivity(), UserAdapter.OnUserClick {

    private lateinit var db: AppDatabase
    private lateinit var adapter: UserAdapter
    private val users = mutableListOf<UserEntity>()
    private lateinit var tvTotal: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clients)

        db = AppDatabase.getDatabase(this)
        tvTotal = findViewById(R.id.tvTotal)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvClients)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = UserAdapter(users, this)
        rv.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            Log.d("CLIENT_DEBUG", "FAB clicked -> создаём нового клиента")
            startActivity(Intent(this, AddEditClientActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            var dbUsers = withContext(Dispatchers.IO) { db.shopDao().getAllUsersSorted() }

            if (dbUsers.isEmpty()) {
                withContext(Dispatchers.IO) {
                    db.shopDao().insertUser(
                        UserEntity(
                            firstName = "Иван",
                            lastName = "Иванов",
                            patronymic = "Иванович",
                            phone = "+79990000000",
                            address = "г. Москва"
                        )
                    )
                }
                dbUsers = withContext(Dispatchers.IO) { db.shopDao().getAllUsersSorted() }
            }

            users.clear()
            users.addAll(dbUsers)
            adapter.notifyDataSetChanged()
            tvTotal.text = "Всего клиентов: ${users.size}"

            // Отладочный вывод всех клиентов с их ID
            for (u in dbUsers) {
                Log.d("CLIENT_DEBUG", "Клиент в базе: id=${u.id}, name=${u.fullName}")
            }
        }
    }

    override fun onClick(c: UserEntity) {
        Log.d("CLIENT_DEBUG", "=== Нажата карточка: id=${c.id}, name=${c.fullName} ===")
        val intent = Intent(this, AddEditClientActivity::class.java)
        intent.putExtra(AddEditClientActivity.EXTRA_ID, c.id)
        startActivity(intent)
    }

    override fun onLongClick(c: UserEntity) {
        AlertDialog.Builder(this)
            .setTitle("Удалить клиента?")
            .setMessage("Удалить ${c.fullName}?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { db.shopDao().deleteUser(c) }
                    refresh()
                    Toast.makeText(this@ClientsActivity, "Клиент удален", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}