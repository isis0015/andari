package com.example.andari.domain

import com.example.andari.model.CartItem
import com.example.andari.model.Categoria
import com.example.andari.model.DatosPedido
import com.example.andari.model.Favorito
import com.example.andari.model.InfoCodigoPostal
import com.example.andari.model.Pedido
import com.example.andari.model.Producto

/** Las funciones suspend usan internet y lanzan [ErrorDatos] cuando algo falla. */
interface Repository {

    // Catálogo (Supabase): solo productos activos, con sus variantes
    suspend fun obtenerProductos(categoria: Categoria): List<Producto>
    suspend fun buscarProducto(id: String): Producto?

    // Carrito (local, uno por cuenta), validado contra el stock actual de Supabase
    fun usarCarritoDe(usuarioId: String?)
    fun obtenerCarrito(): List<CartItem>
    suspend fun agregarAlCarrito(producto: Producto, talla: Int, color: String, cantidad: Int): ResultadoCarrito
    suspend fun aumentarCantidad(item: CartItem): ResultadoCarrito
    fun disminuirCantidad(item: CartItem)
    fun quitarDelCarrito(item: CartItem)
    fun totalCarrito(): Double

    /** Actualiza los precios y devuelve los artículos que ya no alcanzan con el stock (vacío = todo bien). */
    suspend fun revisarCarrito(): List<ProblemaStock>

    // Pedidos (Supabase), del usuario con sesión
    /** Lanza [ErrorPedido]. Solo si funciona quita del carrito lo comprado. */
    suspend fun confirmarPedido(datos: DatosPedido): Pedido
    suspend fun obtenerPedidos(): List<Pedido>

    // Código postal (API de COPOMEX)
    /** null = el código postal no existe. */
    suspend fun consultarCodigoPostal(cp: String): InfoCodigoPostal?

    // Favoritos (Supabase), del usuario con sesión
    suspend fun obtenerFavoritos(): List<Favorito>
    suspend fun agregarFavorito(favorito: Favorito)
    suspend fun quitarFavorito(productoId: String)
}

sealed interface ResultadoCarrito {
    data object Listo : ResultadoCarrito

    /** No alcanza el stock. [disponible] es lo que hay en total (0 = agotado o ya no se vende). */
    data class SinStock(val disponible: Int) : ResultadoCarrito
}

data class ProblemaStock(val item: CartItem, val disponible: Int)

enum class TipoErrorDatos { SIN_CONEXION, SIN_SESION, SIN_PERMISO, DESCONOCIDO }

class ErrorDatos(val tipo: TipoErrorDatos, causa: Throwable? = null) : Exception(tipo.name, causa)
