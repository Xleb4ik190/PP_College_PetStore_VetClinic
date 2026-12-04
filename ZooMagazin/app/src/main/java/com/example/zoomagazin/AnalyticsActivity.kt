package com.example.zoomagazin

import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnalyticsActivity : BaseActivity() {

    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analytics)

        db = AppDatabase.getDatabase(this)

        findViewById<TextView>(R.id.tvTitle).text = "Аналитика"
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        loadAnalytics()
    }

    private fun loadAnalytics() {
        lifecycleScope.launch {
            // 1. Загружаем данные из БД
            val orders = withContext(Dispatchers.IO) { db.shopDao().getAllOrdersWithUserNames() }
            val usersCount = withContext(Dispatchers.IO) { db.shopDao().getUsersCount() }
            val petsCount = withContext(Dispatchers.IO) { db.shopDao().getPetsCount() }
            val warehouseItems = withContext(Dispatchers.IO) { db.shopDao().getAllWarehouseItems() }
            val products = withContext(Dispatchers.IO) { db.shopDao().getAllProducts() }

            // 2. Считаем выручку (сумма всех завершенных заказов)
            val revenue = orders.filter { it.status == "COMPLETED" }.sumOf { it.totalPrice }

            // 3. Ищем товары, которых мало (меньше 5 шт)
            val lowStockProducts = mutableListOf<String>()
            for (item in warehouseItems) {
                if (item.quantity < 5) {
                    val productName = products.find { it.id == item.productId }?.name ?: "Товар #${item.productId}"
                    lowStockProducts.add("• $productName (осталось: ${item.quantity} шт.)")
                }
            }

            // 4. Выводим данные на экран
            findViewById<TextView>(R.id.tvRevenue).text = "$revenue ₽"
            findViewById<TextView>(R.id.tvOrdersCount).text = orders.size.toString()
            findViewById<TextView>(R.id.tvClientsCount).text = usersCount.toString()
            findViewById<TextView>(R.id.tvPetsCount).text = petsCount.toString()

            val tvLowStock = findViewById<TextView>(R.id.tvLowStock)
            if (lowStockProducts.isEmpty()) {
                tvLowStock.text = "Все товары в достатке"
                tvLowStock.setTextColor(getColor(R.color.success)) // Зеленый
            } else {
                tvLowStock.text = lowStockProducts.joinToString("\n")
                tvLowStock.setTextColor(getColor(R.color.dark))
            }
        }
    }
}