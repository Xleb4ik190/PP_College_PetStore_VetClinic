package com.example.zoomagazin

data class Appointment(
    val id: Long = 0,
    val petName: String,
    val service: String,
    val date: String,
    val status: String
)