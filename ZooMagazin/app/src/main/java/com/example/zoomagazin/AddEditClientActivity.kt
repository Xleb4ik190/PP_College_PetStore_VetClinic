package com.example.zoomagazin

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddEditClientActivity : BaseActivity() {

    companion object {
        const val EXTRA_ID = "extra_id"
        private const val STATE_EDIT_ID = "state_edit_id"
        private const val STATE_DIRTY = "state_dirty"
        private const val TAG = "CLIENT_DEBUG"
    }

    private lateinit var db: AppDatabase
    private lateinit var etFirstName: TextInputEditText
    private lateinit var etLastName: TextInputEditText
    private lateinit var etPatronymic: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etAddress: TextInputEditText
    private lateinit var btnDelete: MaterialButton
    private var editId = -1
    private var isDirty = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_client)

        db = AppDatabase.getDatabase(this)

        etFirstName = findViewById(R.id.etFirstName)
        etLastName = findViewById(R.id.etLastName)
        etPatronymic = findViewById(R.id.etPatronymic)
        etPhone = findViewById(R.id.etPhone)
        etAddress = findViewById(R.id.etAddress)
        btnDelete = findViewById(R.id.btnDelete)

        // ВАЖНО: читаем ID ТОЛЬКО из intent. Восстановление из savedInstanceState
        // нужно только при повороте экрана.
        editId = if (savedInstanceState != null) {
            savedInstanceState.getInt(STATE_EDIT_ID, -1)
        } else {
            intent.getIntExtra(EXTRA_ID, -1)
        }
        Log.d(TAG, "onCreate: editId = $editId (из ${if (savedInstanceState != null) "savedState" else "intent"})")

        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        if (editId != -1) {
            tvTitle.setText("Редактировать клиента")
            btnDelete.visibility = View.VISIBLE
            if (savedInstanceState == null) {
                loadUser(editId)
            }
        } else {
            tvTitle.setText("Новый клиент")
            btnDelete.visibility = View.GONE
        }

        setupDirtyTracking()
        setupBackConfirmation()
        isDirty = savedInstanceState?.getBoolean(STATE_DIRTY) ?: false

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { confirmExit() }
        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener { save() }
        findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener { confirmExit() }
        btnDelete.setOnClickListener { showDeleteConfirmation() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_EDIT_ID, editId)
        outState.putBoolean(STATE_DIRTY, isDirty)
    }

    private fun setupDirtyTracking() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { isDirty = true }
            override fun afterTextChanged(s: Editable?) {}
        }
        etFirstName.addTextChangedListener(watcher)
        etLastName.addTextChangedListener(watcher)
        etPatronymic.addTextChangedListener(watcher)
        etPhone.addTextChangedListener(watcher)
        etAddress.addTextChangedListener(watcher)
    }

    private fun setupBackConfirmation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { confirmExit() }
        })
    }

    private fun confirmExit() {
        if (!isDirty) { finish(); return }
        AlertDialog.Builder(this)
            .setTitle("Выйти без сохранения?")
            .setMessage("Изменения не сохранятся.")
            .setPositiveButton("Выйти") { _, _ -> finish() }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun loadUser(id: Int) {
        lifecycleScope.launch {
            val u = withContext(Dispatchers.IO) { db.shopDao().getUserById(id) }
            if (u == null) {
                Log.w(TAG, "loadUser: клиент с id=$id НЕ НАЙДЕН в базе!")
                Toast.makeText(this@AddEditClientActivity, "Клиент не найден", Toast.LENGTH_SHORT).show()
                return@launch
            }
            Log.d(TAG, "loadUser: загружен ${u.fullName} (id=${u.id})")
            etFirstName.setText(u.firstName)
            etLastName.setText(u.lastName)
            etPatronymic.setText(u.patronymic ?: "")
            etPhone.setText(u.phone)
            etAddress.setText(u.address ?: "")
            isDirty = false
        }
    }

    private fun save() {
        val firstName = etFirstName.text.toString().trim()
        val lastName = etLastName.text.toString().trim()
        val patronymic = etPatronymic.text.toString().trim().ifEmpty { null }
        val phone = etPhone.text.toString().trim()
        val address = etAddress.text.toString().trim().ifEmpty { null }

        if (lastName.isEmpty()) { etLastName.error = "Введите фамилию"; return }
        if (firstName.isEmpty()) { etFirstName.error = "Введите имя"; return }
        if (phone.isEmpty()) { etPhone.error = "Введите телефон"; return }

        val u = UserEntity(
            id = if (editId != -1) editId else 0,
            firstName = firstName,
            lastName = lastName,
            patronymic = patronymic,
            phone = phone,
            address = address
        )

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                if (editId != -1) {
                    Log.d(TAG, "save: обновляем клиента id=$editId")
                    db.shopDao().updateUser(u)
                } else {
                    Log.d(TAG, "save: создаём нового клиента")
                    db.shopDao().insertUser(u)
                }
            }
            Toast.makeText(this@AddEditClientActivity, "Сохранено", Toast.LENGTH_SHORT).show()
            isDirty = false
            finish()
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Удалить клиента?")
            .setMessage("Вы уверены?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    val u = withContext(Dispatchers.IO) { db.shopDao().getUserById(editId) }
                    if (u != null) withContext(Dispatchers.IO) { db.shopDao().deleteUser(u) }
                    Toast.makeText(this@AddEditClientActivity, "Удалено", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}