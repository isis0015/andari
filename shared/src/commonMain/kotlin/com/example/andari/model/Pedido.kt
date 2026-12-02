package com.example.andari.model

import kotlin.time.Instant

enum class MetodoPago(val titulo: String, val descripcion: String) {
    TARJETA("Tarjeta de crédito o débito", "Pagas ahora con tu tarjeta"),
    EFECTIVO("Efectivo contra entrega", "Pagas cuando recibas tus huaraches"),
    TRANSFERENCIA("Transferencia bancaria", "Te enviaremos los datos para transferir")
}

// Datos que captura la pantalla Pedido (los datos de la tarjeta NO se guardan)
data class DatosPedido(
    val nombre: String,
    val telefono: String,
    val calle: String,
    val colonia: String,
    val ciudad: String,
    val estado: String,
    val codigoPostal: String,
    val referencias: String,
    val metodoPago: MetodoPago
) {
    val direccionCompleta: String
        get() = "$calle, Col. $colonia, $ciudad, $estado, C.P. $codigoPostal" +
            if (referencias.isBlank()) "" else " (Referencias: $referencias)"
}

enum class EstadoPedido { PENDIENTE, PAGADO, ENVIADO, ENTREGADO, CANCELADO }

data class Pedido(
    val id: String,
    val numero: String,
    val clienteId: String,
    val estado: EstadoPedido,
    val fecha: Instant,
    val total: Double,
    val nombre: String,
    val telefono: String,
    val direccion: String,
    val metodoPago: MetodoPago
)
