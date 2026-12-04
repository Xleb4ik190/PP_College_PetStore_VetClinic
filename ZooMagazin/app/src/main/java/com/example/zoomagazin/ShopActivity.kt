package com.example.zoomagazin

import android.app.AlertDialog
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ShopActivity : BaseActivity() {

    private lateinit var db: AppDatabase
    private lateinit var adapter: ProductAdapter
    private val products = mutableListOf<Product>()
    private val cartItems = mutableListOf<CartItem>()
    private lateinit var btnOpenCart: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)

        db = AppDatabase.getDatabase(this)

        findViewById<TextView>(R.id.tvTitle).text = "Магазин"
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        btnOpenCart = findViewById(R.id.btnOpenCart)
        val rv = findViewById<RecyclerView>(R.id.rvProducts)
        rv.layoutManager = LinearLayoutManager(this)

        adapter = ProductAdapter(products) { addToCart(it) }
        rv.adapter = adapter

        // Загружаем товары из БД
        loadProducts()

        btnOpenCart.setOnClickListener { showCartDialog() }
        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCheckoutBottom).setOnClickListener { checkout() }
    }

    private fun loadProducts() {
        lifecycleScope.launch {
            val dbProducts = withContext(Dispatchers.IO) { db.shopDao().getAllProducts() }

            if (dbProducts.isEmpty()) {
                withContext(Dispatchers.IO) {
                    val p1 = db.shopDao().insertProduct(ProductEntity(name = "Корм Royal Canin", description = "2 кг", price = 1200))
                    val p2 = db.shopDao().insertProduct(ProductEntity(name = "Игрушка \"Мяч\"", description = "Резиновый", price = 450))
                    db.shopDao().insertWarehouseItem(WarehouseEntity(p1.toInt(), 10))
                    db.shopDao().insertWarehouseItem(WarehouseEntity(p2.toInt(), 5))
                }
                val newProducts = withContext(Dispatchers.IO) { db.shopDao().getAllProducts() }
                updateProductList(newProducts)
            } else {
                updateProductList(dbProducts)
            }
        }
    }

    private fun updateProductList(dbProducts: List<ProductEntity>) {
        products.clear()
        products.addAll(dbProducts.map { Product(it.id, it.name, it.description, it.price) })
        adapter.notifyDataSetChanged()
    }

    private fun addToCart(product: Product) {
        val existing = cartItems.find { it.product.id == product.id }
        if (existing != null) existing.quantity++ else cartItems.add(CartItem(product, 1))
        updateCartText()
    }

    private fun updateCartText() {
        btnOpenCart.text = "Корзина (${cartItems.sumOf { it.quantity }})"
    }

    private fun showCartDialog() {
        if (cartItems.isEmpty()) return
        val itemsText = StringBuilder()
        var total = 0
        for (item in cartItems) {
            val sum = item.product.price * item.quantity
            total += sum
            itemsText.append("${item.product.name} x${item.quantity} = $sum ₽\n")
        }
        AlertDialog.Builder(this).setTitle("Корзина").setMessage("$itemsText\nИТОГО: $total ₽")
            .setPositiveButton("Очистить") { _, _ -> cartItems.clear(); updateCartText() }
            .setNegativeButton("Закрыть", null).show()
    }

    private fun checkout() {
        if (cartItems.isEmpty()) return
        val total = cartItems.sumOf { it.product.price * it.quantity }

        // Загружаем список клиентов из БД для выбора
        lifecycleScope.launch {
            val usersList = withContext(Dispatchers.IO) { db.shopDao().getAllUsers() }
            val userNames = usersList.map { it.fullName }.toTypedArray()

            if (userNames.isEmpty()) {
                android.widget.Toast.makeText(
                    this@ShopActivity.applicationContext,
                    "В базе нет клиентов. Сначала добавьте клиента!",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            // Создаем выпадающий список (Spinner) программно
            val spinner = android.widget.Spinner(this@ShopActivity)
            val adapter = android.widget.ArrayAdapter(this@ShopActivity, android.R.layout.simple_spinner_dropdown_item, userNames)
            spinner.adapter = adapter
            spinner.setPadding(48, 32, 48, 32) // Отступы для красоты

            // Показываем диалоговое окно с выбором
            android.app.AlertDialog.Builder(this@ShopActivity)
                .setTitle("Оформление заказа")
                .setMessage("Выберите клиента из списка:")
                .setView(spinner)
                .setPositiveButton("Оформить") { _, _ ->
                    val selectedPosition = spinner.selectedItemPosition
                    val selectedUser = usersList[selectedPosition]
                    processCheckout(selectedUser.id, total)
                }
                .setNegativeButton("Отмена", null)
                .show()
        }
    }

    private fun processCheckout(userId: Int, total: Int) {
        lifecycleScope.launch {
            // 1. Формируем текстовое описание заказа (СОСТАВ)
            val itemsText = cartItems.joinToString(", ") {
                "${it.product.name} x${it.quantity}"
            }
            withContext(Dispatchers.IO) {
                // 1. Создаем заказ
                db.shopDao().insertOrder(
                    OrderEntity(
                        userId = userId, // Берем ID выбранного клиента
                        totalPrice = total,
                        status = "PROCESSING",
                        itemsDescription = itemsText
                    )
                )

                // 2. Списываем товары со склада
                for (item in cartItems) {
                    val currentQty = db.shopDao().getQuantity(item.product.id) ?: 0
                    val newQty = (currentQty - item.quantity).coerceAtLeast(0)
                    db.shopDao().updateQuantity(item.product.id, newQty)
                }
            }

            android.app.AlertDialog.Builder(this@ShopActivity)
                .setTitle("Успешно!")
                .setMessage("Заказ оформлен на $total ₽.\nТовары списаны со склада.")
                .setPositiveButton("ОК") { _, _ ->
                    cartItems.clear()
                    updateCartText()
                    finish()
                }.show()
        }
    }
}