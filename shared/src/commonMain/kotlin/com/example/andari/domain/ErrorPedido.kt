package com.example.andari.domain

/** Por qué no se pudo confirmar un pedido. En todos los casos el carrito se conserva. */
sealed class ErrorPedido(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa) {

    /** No alcanzan las piezas. [disponible] = 0: agotado o ya no se vende. */
    class SinStock(val nombreProducto: String, val talla: Int, val disponible: Int) :
        ErrorPedido("Sin stock: $nombreProducto")

    class SinSesion : ErrorPedido("Sin sesión")

    /** No llegó respuesta: el pedido pudo guardarse o no. Hay que revisar antes de repetir. */
    class SinRespuesta(causa: Throwable? = null) : ErrorPedido("Sin respuesta", causa)

    /** Supabase lo rechazó por otro motivo: seguro que no se guardó. */
    class Rechazado(causa: Throwable? = null) : ErrorPedido("Rechazado", causa)
}
