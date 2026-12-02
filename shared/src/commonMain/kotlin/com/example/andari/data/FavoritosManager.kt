package com.example.andari.data

import com.example.andari.model.Favorito
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Dónde se guardan los favoritos (interfaz para poder probar sin internet). */
interface FuenteFavoritos {
    suspend fun favoritos(): List<Favorito>
    suspend fun agregar(favorito: Favorito)
    suspend fun quitar(productoId: String)
}

@Serializable
data class FavoritoNuevoDto(
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("producto_id") val productoId: String,
    val talla: Int?
)

/** Favorito con su producto. producto es null si está inactivo (RLS no lo deja ver). */
@Serializable
data class FavoritoDto(
    val talla: Int? = null,
    @SerialName("productos") val producto: ProductoDto? = null
) {
    fun aFavorito(): Favorito? = producto?.takeIf { it.activo }?.aProducto()?.let {
        Favorito(id = it.id, nombre = it.nombre, talla = talla, precio = it.precio, imagen = it.imagen)
    }
}

class SinSesionException : Exception("No hay sesión iniciada")

/** Tabla favoritos del usuario con sesión. */
object FavoritosManager : FuenteFavoritos {

    private val tabla get() = SupabaseProvider.cliente.from("favoritos")

    private fun idUsuario(): String =
        SupabaseProvider.cliente.auth.currentUserOrNull()?.id ?: throw SinSesionException()

    override suspend fun favoritos(): List<Favorito> {
        val usuario = idUsuario()
        return tabla
            .select(Columns.raw("talla, productos(${CatalogoManager.COLUMNAS})")) {
                filter { eq("usuario_id", usuario) }
                order("creado_en", Order.ASCENDING)
            }
            .decodeList<FavoritoDto>()
            .mapNotNull { it.aFavorito() }
    }

    /** Si ya existía no hace nada (no duplica ni falla). */
    override suspend fun agregar(favorito: Favorito) {
        tabla.upsert(FavoritoNuevoDto(idUsuario(), favorito.id, favorito.talla)) {
            onConflict = "usuario_id,producto_id"
            ignoreDuplicates = true
        }
    }

    override suspend fun quitar(productoId: String) {
        val usuario = idUsuario()
        tabla.delete {
            filter {
                eq("usuario_id", usuario)
                eq("producto_id", productoId)
            }
        }
    }
}
