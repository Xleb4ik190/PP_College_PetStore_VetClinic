package com.example.zoomagazin

data class WarehouseItem(
    val id: Int,
    val name: String,
    val category: String,
    val price: Int,
    var quantity: Int
)