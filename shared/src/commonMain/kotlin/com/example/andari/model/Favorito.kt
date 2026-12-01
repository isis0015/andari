package com.example.andari.model

data class Favorito(
    val id: String,
    val nombre: String,
    val talla: String,
    val precio: Double,
    val imagen: ImagenProducto? = null
)
