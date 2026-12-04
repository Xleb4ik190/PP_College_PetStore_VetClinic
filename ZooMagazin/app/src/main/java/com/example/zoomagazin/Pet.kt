package com.example.zoomagazin

data class Pet(
    val id: Long = 0,
    val name: String,
    val type: String,
    val breed: String?,
    val ownerId: Long
)