package com.example.andari.data


import com.example.andari.model.CartItem
import com.example.andari.model.DatosPedido
import com.example.andari.model.EstadoPedido
import com.example.andari.model.Pedido
import com.example.andari.model.Catalogo
import com.example.andari.model.Categoria
import com.example.andari.model.Favorito
import com.example.andari.model.Producto
import com.example.andari.model.Rol
import com.example.andari.model.Usuario
import com.example.andari.model.colorPara
import kotlin.time.Clock


object Manager {
    private val carrito = mutableListOf<CartItem>()
    private val favoritos = mutableListOf<Favorito>()
    private val pedidos = mutableListOf<Pedido>()

    // TODO: reemplazar por el usuario autenticado cuando exista el login real.
    private val usuarioLocal = Usuario(id = "local", nombre = "Invitado", correo = "", rol = Rol.CLIENTE)


    // Por ahora el catálogo es local (model/Catalogo); aquí se conectará Supabase.
    fun obtenerProductos(categoria: Categoria): List<Producto> =
        Catalogo.productos.filter { it.categoria == categoria && it.activo }

    fun buscarProducto(id: String): Producto = Catalogo.buscar(id)


    fun obtenerCarrito(): List<CartItem> = carrito


    fun agregarAlCarrito(producto: Producto, talla: Int, cantidad: Int) {
        val color = producto.colorPara(talla)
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


    fun obtenerFavoritos(): List<Favorito> = favoritos

    fun esFavorito(id: String): Boolean = favoritos.any { it.id == id }

    fun agregarFavorito(producto: Producto, talla: Int) {
        if (!esFavorito(producto.id)) {
            favoritos.add(
                Favorito(
                    id = producto.id,
                    nombre = producto.nombre,
                    talla = "Talla $talla",
                    precio = producto.precio,
                    imagen = producto.imagen
                )
            )
        }
    }

    fun quitarFavorito(favorito: Favorito) {
        favoritos.removeAll { it.id == favorito.id }
    }


    fun alternarFavorito(producto: Producto, talla: Int) {
        if (esFavorito(producto.id)) {
            favoritos.removeAll { it.id == producto.id }
        } else {
            agregarFavorito(producto, talla)
        }
    }
}
