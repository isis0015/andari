package com.example.andari.data

import com.example.andari.model.CartItem
import com.example.andari.model.DatosPedido
import com.example.andari.model.EstadoPedido
import com.example.andari.model.Pedido
import com.example.andari.model.Producto
import com.example.andari.model.Rol
import com.example.andari.model.Usuario
import kotlin.time.Clock

/** Carrito y pedidos locales (en memoria). El catálogo y los favoritos viven en Supabase. */
object Manager {
    private val carrito = mutableListOf<CartItem>()
    private val pedidos = mutableListOf<Pedido>()

    // TODO: reemplazar por el usuario con sesión cuando el pedido se guarde en Supabase.
    private val usuarioLocal = Usuario(id = "local", nombre = "Invitado", correo = "", rol = Rol.CLIENTE)

    fun obtenerCarrito(): List<CartItem> = carrito

    fun cantidadEnCarrito(productoId: String, talla: Int, color: String): Int =
        carrito.firstOrNull { it.id == productoId && it.talla == talla && it.color == color }?.cantidad ?: 0

    fun agregarAlCarrito(producto: Producto, talla: Int, color: String, cantidad: Int) {
        val indice = carrito.indexOfFirst { it.id == producto.id && it.talla == talla && it.color == color }
        if (indice != -1) {
            val actual = carrito[indice]
            carrito[indice] = actual.copy(cantidad = actual.cantidad + cantidad)
        } else {
            carrito.add(
                CartItem(
                    id = producto.id,
                    nombre = producto.nombre,
                    talla = talla,
                    color = color,
                    precio = producto.precio,
                    cantidad = cantidad,
                    imagen = producto.imagen
                )
            )
        }
    }

    fun aumentarCantidad(item: CartItem) {
        val indice = indiceEnCarrito(item)
        if (indice != -1) {
            carrito[indice] = carrito[indice].copy(cantidad = carrito[indice].cantidad + 1)
        }
    }

    fun disminuirCantidad(item: CartItem) {
        val indice = indiceEnCarrito(item)
        if (indice != -1 && carrito[indice].cantidad > 1) {
            carrito[indice] = carrito[indice].copy(cantidad = carrito[indice].cantidad - 1)
        }
    }

    fun quitarDelCarrito(item: CartItem) {
        carrito.removeAll { it.id == item.id && it.talla == item.talla && it.color == item.color }
    }

    fun totalCarrito(): Double = carrito.sumOf { it.subtotal }

    // Genera el pedido con lo que hay en el carrito y vacía el carrito
    fun confirmarPedido(datos: DatosPedido): Pedido {
        val consecutivo = 1001 + pedidos.size
        val pedido = Pedido(
            id = "local-$consecutivo",
            numero = "AND-$consecutivo",
            clienteId = usuarioLocal.id,
            estado = EstadoPedido.PENDIENTE,
            fecha = Clock.System.now(),
            total = totalCarrito(),
            datos = datos,
            items = carrito.toList()
        )
        pedidos.add(pedido)
        carrito.clear()
        return pedido
    }

    private fun indiceEnCarrito(item: CartItem): Int =
        carrito.indexOfFirst { it.id == item.id && it.talla == item.talla && it.color == item.color }
}
