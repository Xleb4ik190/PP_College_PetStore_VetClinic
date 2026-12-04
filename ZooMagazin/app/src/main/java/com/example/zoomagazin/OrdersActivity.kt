package com.example.zoomagazin

import android.app.AlertDialog
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OrdersActivity : BaseActivity() {

    private lateinit var db: AppDatabase
    private val orders = mutableListOf<Order>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_orders)

        db = AppDatabase.getDatabase(this)
        findViewById<TextView>(R.id.tvTitle).text = "Заказы"
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rvOrders)
        rv.layoutManager = LinearLayoutManager(this)
    }

    override fun onResume() {
        super.onResume()
        loadOrdersFromDb()
    }

    private fun loadOrdersFromDb() {
        lifecycleScope.launch {
            val dbOrders = withContext(Dispatchers.IO) { db.shopDao().getAllOrdersWithUserNames() }

            orders.clear()
            for (o in dbOrders) {
                val statusEnum = try { OrderStatus.valueOf(o.status) } catch (e: Exception) { OrderStatus.PROCESSING }
                // Передаем состав заказа (itemsDescription)
                orders.add(Order(o.id, o.userName, o.totalPrice, statusEnum, o.itemsDescription))
            }

            // Создаем адаптер с обработчиками клика и долгого клика
            val adapter = OrderAdapter(
                orders,
                onClick = { order -> showOrderDetails(order) },
                onLongClick = { order -> showDeleteConfirmation(order) } // <-- ДОБАВЛЕНО
            )
            findViewById<RecyclerView>(R.id.rvOrders).adapter = adapter
        }
    }

    private fun showOrderDetails(order: Order) {
        // Добавляем вывод состава заказа
        val message = """
            Клиент: ${order.customerName}
            Сумма: ${order.totalPrice} ₽
            Статус: ${order.status.title}
            
            Состав заказа:
            ${order.itemsDescription}
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("Заказ #${order.id}")
            .setMessage(message)
            .setPositiveButton("Завершить") { _, _ ->
                updateStatusInDb(order.id, OrderStatus.COMPLETED)
            }
            .setNegativeButton("Отменить") { _, _ ->
                updateStatusInDb(order.id, OrderStatus.CANCELLED)
            }
            .setNeutralButton("Закрыть", null)
            .show()
    }

    // --- НОВЫЙ МЕТОД: Подтверждение удаления ---
    private fun showDeleteConfirmation(order: Order) {
        AlertDialog.Builder(this)
            .setTitle("Удалить заказ?")
            .setMessage("Вы действительно хотите удалить заказ #${order.id} от ${order.customerName}?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        // Находим заказ в базе, чтобы удалить его по ID
                        val orderToDelete = db.shopDao().getAllOrdersWithUserNames().find { it.id == order.id }
                        if (orderToDelete != null) {
                            // Создаем сущность для удаления
                            db.shopDao().deleteOrder(
                                OrderEntity(
                                    id = orderToDelete.id,
                                    userId = orderToDelete.userId,
                                    totalPrice = orderToDelete.totalPrice,
                                    status = orderToDelete.status,
                                    date = orderToDelete.date
                                    // itemsDescription можно не передавать, так как удаление идет по ID
                                )
                            )
                        }
                    }
                    Toast.makeText(this@OrdersActivity, "Заказ удален", Toast.LENGTH_SHORT).show()
                    loadOrdersFromDb() // Обновляем список
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateStatusInDb(orderId: Int, status: OrderStatus) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { db.shopDao().updateOrderStatus(orderId, status.name) }
            Toast.makeText(this@OrdersActivity, "Статус обновлен", Toast.LENGTH_SHORT).show()
            loadOrdersFromDb()
        }
    }
}