package com.example.andari.data

import com.example.andari.model.CartItem
import com.example.andari.model.DatosPedido
import com.example.andari.model.EstadoPedido
import com.example.andari.model.Pedido
import com.example.andari.model.Producto
import com.example.andari.model.Rol
import com.example.andari.model.Usuario
import kotlin.time.Clock

/**
 * Carrito (guardado en el teléfono, uno por cuenta) y pedidos locales (en memoria).
 * El catálogo y los favoritos viven en Supabase.
 */
class Manager(private val almacen: AlmacenCarrito) {
    /** Cuenta dueña del carrito que se está usando. null = sin sesión. */
    var dueno: String? = null
        private set

    private val carrito = almacen.leer(null).toMutableList()
    private val pedidos = mutableListOf<Pedido>()

    // TODO: reemplazar por el usuario con sesión cuando el pedido se guarde en Supabase.
    private val usuarioLocal = Usuario(id = "local", nombre = "Invitado", correo = "", rol = Rol.CLIENTE)

    fun obtenerCarrito(): List<CartItem> = carrito

    /**
     * Cambia al carrito de esa cuenta. El de la cuenta anterior queda guardado para cuando regrese.
     * Al iniciar sesión, lo agregado sin sesión se suma al carrito de la cuenta.
     */
    fun usarCarritoDe(nuevoDueno: String?) {
        if (nuevoDueno == dueno) return
        val sinSesion = if (dueno == null) carrito.toList() else emptyList()
        dueno = nuevoDueno
        carrito.clear()
        carrito.addAll(almacen.leer(nuevoDueno))
        if (sinSesion.isNotEmpty()) {
            sinSesion.forEach { sumar(it) }
            guardar()
            almacen.guardar(null, emptyList())
        }
    }

    /** Pone los precios actuales: el carrito pudo guardarse hace días. */
    fun actualizarPrecios(precios: Map<String, Double>) {
        carrito.forEachIndexed { i, item ->
            precios[item.id]?.let { carrito[i] = item.copy(precio = it) }
        }
        guardar()
    }

    private fun guardar() = almacen.guardar(dueno, carrito.toList())

    private fun sumar(item: CartItem) {
        val indice = indiceEnCarrito(item)
        if (indice != -1) {
            carrito[indice] = item.copy(cantidad = carrito[indice].cantidad + item.cantidad)
        } else {
            carrito.add(item)
        }
    }

    fun cantidadEnCarrito(productoId: String, talla: Int, color: String): Int =
        carrito.firstOrNull { it.id == productoId && it.talla == talla && it.color == color }?.cantidad ?: 0

    fun agregarAlCarrito(producto: Producto, talla: Int, color: String, cantidad: Int) {
        sumar(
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
        guardar()
    }

    fun aumentarCantidad(item: CartItem) {
        val indice = indiceEnCarrito(item)
        if (indice != -1) {
            carrito[indice] = carrito[indice].copy(cantidad = carrito[indice].cantidad + 1)
            guardar()
        }
    }

    fun disminuirCantidad(item: CartItem) {
        val indice = indiceEnCarrito(item)
        if (indice != -1 && carrito[indice].cantidad > 1) {
            carrito[indice] = carrito[indice].copy(cantidad = carrito[indice].cantidad - 1)
            guardar()
        }
    }

    fun quitarDelCarrito(item: CartItem) {
        carrito.removeAll { it.id == item.id && it.talla == item.talla && it.color == item.color }
        guardar()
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
        guardar()
        return pedido
    }

    private fun indiceEnCarrito(item: CartItem): Int =
        carrito.indexOfFirst { it.id == item.id && it.talla == item.talla && it.color == item.color }
}
