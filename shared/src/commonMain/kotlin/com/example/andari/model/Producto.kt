package com.example.andari.model

/**
 * Modelo de dominio puro: sin Compose ni recursos de la app.
 * Las coordenadas de Figma viven en ui/diseno/DisenoProductos.kt
 * y las imágenes locales en ui/diseno/ImagenesProducto.kt (por id).
 */
data class Producto(
    val id: String,
    val nombre: String,
    val categoria: Categoria,
    val descripcion: String,
    val precio: Double,
    val imagen: ImagenProducto,
    val activo: Boolean,
    val variantes: List<Variante>
)

data class Variante(
    val color: String,
    val talla: Int,
    val stock: Int
)

sealed interface ImagenProducto {
    /** Imagen incluida en la app; la capa ui la resuelve con un mapa por [clave] (id del producto). */
    data class Recurso(val clave: String) : ImagenProducto

    /** Imagen remota (por ejemplo, Supabase Storage). */
    data class Url(val url: String) : ImagenProducto
}

/** Tallas del producto, en el orden de las variantes y sin repetir. */
val Producto.tallas: List<Int> get() = variantes.map { it.talla }.distinct()

/** Colores que existen para una talla. */
fun Producto.coloresDe(talla: Int): List<String> =
    variantes.filter { it.talla == talla }.map { it.color }.distinct()

/** Piezas disponibles de una talla y color (0 si no existe). */
fun Producto.stockDe(talla: Int, color: String): Int =
    variantes.firstOrNull { it.talla == talla && it.color == color }?.stock ?: 0

/** Piezas disponibles de una talla, sumando todos sus colores. */
fun Producto.stockDeTalla(talla: Int): Int =
    variantes.filter { it.talla == talla }.sumOf { it.stock }

const val COLOR_UNICO = "Único"
