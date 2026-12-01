package com.example.andari.model

enum class Rol { CLIENTE, VENDEDOR }

data class Usuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: Rol
)
