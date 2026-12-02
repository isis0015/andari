package com.example.andari.data

import com.example.andari.model.CartItem
import com.example.andari.model.ImagenProducto
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Dónde se guarda el carrito (interfaz para poder probar sin teléfono). [dueno] null = sin sesión. */
interface AlmacenCarrito {
    fun leer(dueno: String?): List<CartItem>
    fun guardar(dueno: String?, items: List<CartItem>)
}

@Serializable
data class CartItemDto(
    val id: String,
    val nombre: String,
    val talla: Int,
    val color: String,
    val precio: Double,
    val cantidad: Int,
    val imagenUrl: String? = null
) {
    fun aItem() = CartItem(
        id = id, nombre = nombre, talla = talla, color = color, precio = precio, cantidad = cantidad,
        imagen = if (imagenUrl == null) ImagenProducto.Recurso(id) else ImagenProducto.Url(imagenUrl)
    )

    companion object {
        fun de(item: CartItem) = CartItemDto(
            item.id, item.nombre, item.talla, item.color, item.precio, item.cantidad,
            (item.imagen as? ImagenProducto.Url)?.url
        )
    }
}

/** Guarda el carrito en el teléfono, uno por cuenta. Se conserva al cerrar sesión y al cerrar la app. */
class AlmacenCarritoLocal : AlmacenCarrito {
    private val ajustes by lazy { Settings() }

    private fun clave(dueno: String?) = "carrito_" + (dueno ?: "sin_sesion")

    override fun leer(dueno: String?): List<CartItem> {
        val texto = ajustes.getStringOrNull(clave(dueno)) ?: return emptyList()
        return try {
            Json.decodeFromString<List<CartItemDto>>(texto).map { it.aItem() }
        } catch (e: IllegalArgumentException) {
            emptyList()   // formato viejo o dañado: empieza vacío
        }
    }

    override fun guardar(dueno: String?, items: List<CartItem>) {
        if (items.isEmpty()) {
            ajustes.remove(clave(dueno))
        } else {
            ajustes.putString(clave(dueno), Json.encodeToString(items.map { CartItemDto.de(it) }))
        }
    }
}
