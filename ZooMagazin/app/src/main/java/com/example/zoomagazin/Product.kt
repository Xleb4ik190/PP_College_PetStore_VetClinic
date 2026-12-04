package com.example.zoomagazin

data class Product(
    val id: Int,
    val name: String,
    val description: String,
    val price: Int
)

data class CartItem(
    val product: Product,
    var quantity: Int
)