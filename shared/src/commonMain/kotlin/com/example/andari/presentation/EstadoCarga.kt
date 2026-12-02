package com.example.andari.presentation

/** Estado de algo que se lee por internet. */
sealed interface EstadoCarga<out T> {
    data object Cargando : EstadoCarga<Nothing>
    data class Exito<T>(val datos: T) : EstadoCarga<T>
    data class Error(val mensaje: String) : EstadoCarga<Nothing>
    data object Vacio : EstadoCarga<Nothing>
}

/** Mensaje corto que aparece unos segundos. [id] distinto permite repetir el mismo texto. */
data class Aviso(val id: Int, val texto: String)
