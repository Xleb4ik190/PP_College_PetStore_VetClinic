package com.example.zoomagazin

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : BaseActivity() {

    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = AppDatabase.getDatabase(this)

        findViewById<MaterialButton>(R.id.btnClients).setOnClickListener {
            startActivity(Intent(this, ClientsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnPets).setOnClickListener {
            startActivity(Intent(this, PetsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnAppointments).setOnClickListener {
            startActivity(Intent(this, AppointmentsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnShop).setOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnOrders).setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnWarehouse).setOnClickListener {
            startActivity(Intent(this, WarehouseActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnAnalytics).setOnClickListener {
            startActivity(Intent(this, AnalyticsActivity::class.java))
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finishAffinity()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val clientsCount = withContext(Dispatchers.IO) { db.shopDao().getUsersCount() }
            val petsCount = withContext(Dispatchers.IO) { db.shopDao().getPetsCount() }
            findViewById<TextView>(R.id.tvClientsCount).text = clientsCount.toString()
            findViewById<TextView>(R.id.tvPetsCount).text = petsCount.toString()
        }
    }
}