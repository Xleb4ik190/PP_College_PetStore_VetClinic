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

class AppointmentsActivity : BaseActivity(), AppointmentAdapter.OnAppointmentClick {

    private lateinit var db: AppDatabase
    private lateinit var adapter: AppointmentAdapter
    private val appointments = mutableListOf<Appointment>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appointments)

        db = AppDatabase.getDatabase(this)

        findViewById<TextView>(R.id.tvTitle).text = "Записи на приём"
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvAppointments)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = AppointmentAdapter(appointments, this)
        rv.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, AddEditAppointmentActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            val dbApps = withContext(Dispatchers.IO) { db.shopDao().getAllAppointments() }

            appointments.clear()
            // Преобразуем AppointmentEntity в Appointment для старого адаптера
            appointments.addAll(dbApps.map {
                Appointment(
                    id = it.id.toLong(),
                    petName = it.petName,
                    service = it.service,
                    date = it.date,
                    status = it.status
                )
            })
            adapter.notifyDataSetChanged()
        }
    }

    override fun onClick(a: Appointment) {
        startActivity(Intent(this, AddEditAppointmentActivity::class.java).apply {
            putExtra(AddEditAppointmentActivity.EXTRA_ID, a.id.toInt())
        })
    }

    override fun onLongClick(a: Appointment) {
        AlertDialog.Builder(this)
            .setTitle("Удалить запись?")
            .setMessage("Удалить запись для ${a.petName}?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    val appEntity = withContext(Dispatchers.IO) { db.shopDao().getAppointmentById(a.id.toInt()) }
                    if (appEntity != null) {
                        withContext(Dispatchers.IO) { db.shopDao().deleteAppointment(appEntity) }
                    }
                    refresh()
                    Toast.makeText(this@AppointmentsActivity, "Удалено", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}