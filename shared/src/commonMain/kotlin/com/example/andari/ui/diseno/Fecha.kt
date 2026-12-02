package com.example.andari.ui.diseno

import com.example.andari.model.EstadoPedido
import kotlin.time.Instant

/** Fecha en la hora del teléfono, por ejemplo "02/12/2026". */
expect fun formatoFecha(fecha: Instant): String

fun textoEstado(estado: EstadoPedido): String = when (estado) {
    EstadoPedido.PENDIENTE -> "Pendiente"
    EstadoPedido.PAGADO -> "Pagado"
    EstadoPedido.ENVIADO -> "Enviado"
    EstadoPedido.ENTREGADO -> "Entregado"
    EstadoPedido.CANCELADO -> "Cancelado"
}
