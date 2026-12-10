package com.example.andari.presentation

import com.example.andari.model.InfoCodigoPostal

/** Búsqueda del código postal en la pantalla Pedido. [cp] dice a qué código corresponde. */
sealed interface EstadoCodigoPostal {
    data object Inactivo : EstadoCodigoPostal
    data class Buscando(val cp: String) : EstadoCodigoPostal
    data class Encontrado(val info: InfoCodigoPostal) : EstadoCodigoPostal
    data class NoEncontrado(val cp: String) : EstadoCodigoPostal
    data class Error(val cp: String, val mensaje: String) : EstadoCodigoPostal
}
