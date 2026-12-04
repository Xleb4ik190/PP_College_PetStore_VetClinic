package com.example.zoomagazin

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddEditAppointmentActivity : BaseActivity() {

    companion object {
        const val EXTRA_ID = "extra_appointment_id"
    }

    private lateinit var db: AppDatabase
    private var editId = -1
    private var petsList = listOf<PetEntity>()

    private lateinit var spinnerPetName: Spinner
    private lateinit var spinnerService: Spinner
    private lateinit var etDate: EditText
    private lateinit var spinnerStatus: Spinner
    private lateinit var btnDelete: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_appointment)

        db = AppDatabase.getDatabase(this)
        editId = intent.getIntExtra(EXTRA_ID, -1)

        spinnerPetName = findViewById(R.id.spinnerPetName)
        spinnerService = findViewById(R.id.spinnerService)
        etDate = findViewById(R.id.etDate)
        spinnerStatus = findViewById(R.id.spinnerStatus)
        btnDelete = findViewById(R.id.btnDelete)

        loadPetsToSpinner()

        val services = arrayOf("Вакцинация", "Осмотр", "Стрижка", "УЗИ")
        // Используем нашу функцию для черного текста
        spinnerService.adapter = createBlackTextAdapter(this, services)

        val statuses = arrayOf("Запланировано", "В процессе", "Завершён")
        spinnerStatus.adapter = createBlackTextAdapter(this, statuses)

        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        if (editId != -1) {
            tvTitle.text = "Редактировать запись"
            btnDelete.visibility = View.VISIBLE
            loadAppointment()
        } else {
            tvTitle.text = "Новая запись"
            btnDelete.visibility = View.GONE
            val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            etDate.setText(sdf.format(Date()))
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener { save() }
        btnDelete.setOnClickListener { showDeleteConfirmation() }
    }

    // --- ВСПОМОГАТЕЛЬНАЯ ФУНКЦИЯ ДЛЯ ЧЕРНОГО ТЕКСТА И ОТСТУПОВ ---
    private fun createBlackTextAdapter(context: Context, items: Array<String>): ArrayAdapter<String> {
        return object : ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, items) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.setTextColor(android.graphics.Color.BLACK)
                // Добавляем отступы для самого поля Spinner (сверху/снизу по 12dp)
                val density = context.resources.displayMetrics.density
                val padding = (12 * density).toInt()
                view.setPadding(view.paddingLeft, padding, view.paddingRight, padding)
                return view
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getDropDownView(position, convertView, parent) as TextView
                view.setTextColor(android.graphics.Color.BLACK)
                view.setBackgroundColor(android.graphics.Color.WHITE)

                // Добавляем отступы для элементов выпадающего списка (сверху/снизу по 16dp)
                val density = context.resources.displayMetrics.density
                val paddingVertical = (16 * density).toInt()
                val paddingHorizontal = (12 * density).toInt()
                view.setPadding(paddingHorizontal, paddingVertical, paddingHorizontal, paddingVertical)

                return view
            }
        }
    }

    private fun loadPetsToSpinner() {
        lifecycleScope.launch {
            petsList = withContext(Dispatchers.IO) { db.shopDao().getAllPetsList() }

            val petNames = if (petsList.isEmpty()) {
                arrayOf("Сначала добавьте питомца!")
            } else {
                petsList.map { it.name }.toTypedArray()
            }

            spinnerPetName.adapter = createBlackTextAdapter(this@AddEditAppointmentActivity, petNames)
        }
    }

    private fun loadAppointment() {
        lifecycleScope.launch {
            val a = withContext(Dispatchers.IO) { db.shopDao().getAppointmentById(editId) } ?: return@launch
            etDate.setText(a.date)

            val petAdapter = spinnerPetName.adapter as ArrayAdapter<String>
            val petPos = petAdapter.getPosition(a.petName)
            if (petPos >= 0) spinnerPetName.setSelection(petPos)

            val servicesAdapter = spinnerService.adapter as ArrayAdapter<String>
            spinnerService.setSelection(servicesAdapter.getPosition(a.service))

            val statusAdapter = spinnerStatus.adapter as ArrayAdapter<String>
            spinnerStatus.setSelection(statusAdapter.getPosition(a.status))
        }
    }

    private fun save() {
        if (petsList.isEmpty()) {
            Toast.makeText(this, "Добавьте хотя бы одного питомца!", Toast.LENGTH_SHORT).show()
            return
        }

        val petName = spinnerPetName.selectedItem.toString()
        val service = spinnerService.selectedItem.toString()
        var date = etDate.text.toString().trim()
        val status = spinnerStatus.selectedItem.toString()

        if (date.isEmpty()) {
            val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
            date = sdf.format(Date())
        }

        val appointment = AppointmentEntity(
            id = if (editId == -1) 0 else editId,
            petName = petName,
            service = service,
            date = date,
            status = status
        )

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                if (editId == -1) db.shopDao().insertAppointment(appointment)
                else db.shopDao().updateAppointment(appointment)
            }
            Toast.makeText(this@AddEditAppointmentActivity, "Запись сохранена", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun showDeleteConfirmation() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Удалить запись?")
            .setMessage("Это действие нельзя отменить.")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    val a = withContext(Dispatchers.IO) { db.shopDao().getAppointmentById(editId) }
                    if (a != null) withContext(Dispatchers.IO) { db.shopDao().deleteAppointment(a) }
                    Toast.makeText(this@AddEditAppointmentActivity, "Запись удалена", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}