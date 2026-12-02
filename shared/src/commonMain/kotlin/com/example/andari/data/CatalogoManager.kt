package com.example.andari.data

import com.example.andari.model.Categoria
import com.example.andari.model.ImagenProducto
import com.example.andari.model.Producto
import com.example.andari.model.Variante
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** De dónde sale el catálogo (interfaz para poder probar sin internet). */
interface FuenteCatalogo {
    suspend fun productos(categoria: Categoria): List<Producto>
    suspend fun producto(id: String): Producto?
    suspend fun productosPorId(ids: List<String>): List<Producto>
}

@Serializable
data class VarianteDto(val color: String, val talla: Int, val stock: Int)

/** Fila de public.productos con sus variantes. */
@Serializable
data class ProductoDto(
    val id: String,
    val nombre: String,
    val categoria: String,
    val descripcion: String = "",
    val precio: Double,
    @SerialName("imagen_url") val imagenUrl: String? = null,
    val activo: Boolean = true,
    val variantes: List<VarianteDto> = emptyList()
) {
    /** null si la categoría no existe en la app. */
    fun aProducto(): Producto? {
        val categoriaApp = Categoria.entries.firstOrNull { it.name == categoria } ?: return null
        return Producto(
            id = id,
            nombre = nombre,
            categoria = categoriaApp,
            descripcion = descripcion,
            precio = precio,
            // Sin URL se usa la imagen incluida en la app (mapa por id en ui/diseno)
            imagen = if (imagenUrl.isNullOrBlank()) ImagenProducto.Recurso(id) else ImagenProducto.Url(imagenUrl),
            activo = activo,
            // La base no garantiza el orden
            variantes = variantes
                .map { Variante(color = it.color, talla = it.talla, stock = it.stock) }
                .sortedWith(compareBy({ it.talla }, { it.color }))
        )
    }
}

/** Lectura de productos y variantes en Supabase. */
object CatalogoManager : FuenteCatalogo {

    const val COLUMNAS =
        "id, nombre, categoria, descripcion, precio, imagen_url, activo, variantes(color, talla, stock)"

    override suspend fun productos(categoria: Categoria): List<Producto> {
        esperarSesion()
        return SupabaseProvider.cliente.from("productos")
            .select(Columns.raw(COLUMNAS)) {
                filter {
                    eq("categoria", categoria.name)
                    eq("activo", true)
                }
            }
            .decodeList<ProductoDto>()
            .mapNotNull { it.aProducto() }
    }

    override suspend fun producto(id: String): Producto? = productosPorId(listOf(id)).firstOrNull()

    override suspend fun productosPorId(ids: List<String>): List<Producto> {
        if (ids.isEmpty()) return emptyList()
        esperarSesion()
        return SupabaseProvider.cliente.from("productos")
            .select(Columns.raw(COLUMNAS)) {
                filter {
                    isIn("id", ids)
                    eq("activo", true)
                }
            }
            .decodeList<ProductoDto>()
            .mapNotNull { it.aProducto() }
    }

    /** Al abrir la app: no consultar hasta que la sesión guardada termine de cargar. */
    private suspend fun esperarSesion() = SupabaseProvider.cliente.auth.awaitInitialization()
}
