package com.example.andari.data

import com.example.andari.model.CartItem
import com.example.andari.model.DatosPedido
import com.example.andari.model.Pedido
import com.example.andari.model.Producto
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Carrito guardado en el teléfono, uno por cuenta.
 * El catálogo, los favoritos y los pedidos viven en Supabase.
 */
class Manager(private val almacen: AlmacenCarrito, private val pedidos: FuentePedidos) {
    /** Cuenta dueña del carrito que se está usando. null = sin sesión. */
    var dueno: String? = null
        private set

    private val carrito = almacen.leer(null).toMutableList()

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

    /**
     * Guarda el pedido en Supabase y quita del carrito lo comprado. Si falla, el carrito no cambia.
     * NonCancellable: una vez enviado no se abandona a medias aunque se cierre la pantalla.
     */
    suspend fun confirmarPedido(datos: DatosPedido): Pedido = withContext(NonCancellable) {
        val comprador = dueno
        val comprado = carrito.toList()
        val pedido = pedidos.confirmar(comprado, datos)
        quitarComprado(comprador, comprado)
        pedido
    }

    /** Quita solo lo que se compró, del carrito de quien compró (pudo cambiar mientras se enviaba). */
    private fun quitarComprado(comprador: String?, comprado: List<CartItem>) {
        fun restar(items: List<CartItem>): List<CartItem> = items.mapNotNull { item ->
            val cantidad = comprado
                .firstOrNull { it.id == item.id && it.talla == item.talla && it.color == item.color }
                ?.cantidad ?: 0
            item.copy(cantidad = item.cantidad - cantidad).takeIf { it.cantidad > 0 }
        }
        if (comprador == dueno) {
            val quedan = restar(carrito)
            carrito.clear()
            carrito.addAll(quedan)
            guardar()
        } else {
            almacen.guardar(comprador, restar(almacen.leer(comprador)))
        }
    }

    private fun indiceEnCarrito(item: CartItem): Int =
        carrito.indexOfFirst { it.id == item.id && it.talla == item.talla && it.color == item.color }
}
