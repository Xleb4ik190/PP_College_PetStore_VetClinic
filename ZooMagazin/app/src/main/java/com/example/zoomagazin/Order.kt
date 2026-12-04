package com.example.zoomagazin

data class Order(
    val id: Int,
    val customerName: String,
    val totalPrice: Int,
    val status: OrderStatus,
    val itemsDescription: String
)

enum class OrderStatus(val title: String) {
    PROCESSING("В сборке"),
    COMPLETED("Завершён"),
    CANCELLED("Отменён")
}