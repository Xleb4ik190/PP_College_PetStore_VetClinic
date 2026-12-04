package com.example.zoomagazin

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AddEditPetActivity : BaseActivity() {

    private lateinit var db: AppDatabase
    private var usersList = listOf<UserEntity>()
    private var selectedUserId: Int = -1
    private var petId: Int = -1
    private var isDirty = false

    private lateinit var etName: TextInputEditText
    private lateinit var etSpecies: TextInputEditText
    private lateinit var etBreed: TextInputEditText
    private lateinit var actvOwner: AutoCompleteTextView
    private lateinit var btnDelete: MaterialButton

    companion object {
        const val EXTRA_ID = "extra_pet_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit_pet)

        db = AppDatabase.getDatabase(this)
        petId = intent.getIntExtra(EXTRA_ID, -1)

        etName = findViewById(R.id.etName)
        etSpecies = findViewById(R.id.etSpecies)
        etBreed = findViewById(R.id.etBreed)
        actvOwner = findViewById(R.id.actvOwner)
        btnDelete = findViewById(R.id.btnDelete)
        val tvTitle = findViewById<TextView>(R.id.tvTitle)

        if (petId != -1) {
            tvTitle.text = "Редактировать питомца"
            btnDelete.visibility = View.VISIBLE
            loadPetData(petId)
        } else {
            tvTitle.text = "Новый питомец"
            btnDelete.visibility = View.GONE
        }

        setupDirtyTracking()
        loadUsers()

        actvOwner.setOnItemClickListener { _, _, position, _ ->
            if (position < usersList.size) {
                selectedUserId = usersList[position].id
            }
        }

        actvOwner.setOnClickListener {
            actvOwner.showDropDown()
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { confirmExit() }
        findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener { confirmExit() }
        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener { save() }
        btnDelete.setOnClickListener { showDeleteConfirmation() }
    }

    private fun setupDirtyTracking() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { isDirty = true }
            override fun afterTextChanged(s: Editable?) {}
        }
        etName.addTextChangedListener(watcher)
        etSpecies.addTextChangedListener(watcher)
        etBreed.addTextChangedListener(watcher)
        actvOwner.addTextChangedListener(watcher)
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

    private fun loadUsers() {
        lifecycleScope.launch {
            usersList = withContext(Dispatchers.IO) { db.shopDao().getAllUsers() }

            val userNames = usersList.map { it.fullName }
            val adapter = ArrayAdapter(this@AddEditPetActivity, android.R.layout.simple_dropdown_item_1line, userNames)
            actvOwner.setAdapter(adapter)
            actvOwner.threshold = 0
        }
    }

    private fun loadPetData(id: Int) {
        lifecycleScope.launch {
            val pet = withContext(Dispatchers.IO) { db.shopDao().getPetById(id) }
            if (pet != null) {
                etName.setText(pet.name)
                etSpecies.setText(pet.species)
                etBreed.setText(pet.breed ?: "")

                selectedUserId = pet.ownerId
                val ownerName = usersList.find { it.id == pet.ownerId }?.fullName ?: ""
                actvOwner.setText(ownerName, false)
                isDirty = false
            }
        }
    }

    private fun save() {
        val name = etName.text.toString().trim()
        val species = etSpecies.text.toString().trim()
        val breed = etBreed.text.toString().trim()
        val ownerInput = actvOwner.text.toString().trim()

        if (name.isEmpty() || species.isEmpty() || ownerInput.isEmpty()) {
            Toast.makeText(this, "Заполните все поля", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedUserId != -1) {
            savePetToDb(name, species, breed, selectedUserId)
        } else {
            lifecycleScope.launch {
                val existingUser = withContext(Dispatchers.IO) {
                    db.shopDao().getAllUsers().find { it.fullName.equals(ownerInput, ignoreCase = true) }
                }

                if (existingUser != null) {
                    savePetToDb(name, species, breed, existingUser.id)
                } else {
                    val newUserId = withContext(Dispatchers.IO) {
                        val parts = ownerInput.split(" ")
                        db.shopDao().insertUser(
                            UserEntity(
                                lastName = parts.getOrElse(0) { "" },
                                firstName = parts.getOrElse(1) { "Клиент" },
                                phone = ""
                            )
                        )
                    }
                    savePetToDb(name, species, breed, newUserId.toInt())
                }
            }
        }
    }

    private fun savePetToDb(name: String, species: String, breed: String, ownerId: Int) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                if (petId == -1) {
                    db.shopDao().insertPet(
                        PetEntity(name = name, species = species, breed = breed.ifEmpty { null }, ownerId = ownerId)
                    )
                } else {
                    db.shopDao().updatePet(
                        PetEntity(id = petId, name = name, species = species, breed = breed.ifEmpty { null }, ownerId = ownerId)
                    )
                }
            }
            Toast.makeText(this@AddEditPetActivity, "Сохранено", Toast.LENGTH_SHORT).show()
            isDirty = false
            finish()
        }
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Удалить питомца?")
            .setMessage("Вы уверены, что хотите удалить этого питомца?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    val pet = withContext(Dispatchers.IO) { db.shopDao().getPetById(petId) }
                    if (pet != null) {
                        withContext(Dispatchers.IO) { db.shopDao().deletePet(pet) }
                    }
                    Toast.makeText(this@AddEditPetActivity, "Удалено", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}