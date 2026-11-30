package com.example.andari.model

data class CartItem(
    val id: String,
    val nombre: String,
    val talla: Int,
    val color: String,
    val precio: Double,
    val cantidad: Int = 1,
    val imagen: ImagenProducto? = null
) {
    val subtotal: Double get() = precio * cantidad
}
