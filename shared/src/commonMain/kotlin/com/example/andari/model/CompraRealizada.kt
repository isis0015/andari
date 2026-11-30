package com.example.andari.model

data class CompraRealizada(
    val id: Int,
    val nombre: String,
    val precio: String,
    val imagenPlaceholder: String = "",
    val favorito: Boolean = false
)
