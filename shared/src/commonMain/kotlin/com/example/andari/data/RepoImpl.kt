package com.example.andari.data

import com.example.andari.domain.ErrorDatos
import com.example.andari.domain.ErrorPedido
import com.example.andari.domain.ProblemaStock
import com.example.andari.domain.Repository
import com.example.andari.domain.ResultadoCarrito
import com.example.andari.domain.TipoErrorDatos
import com.example.andari.model.CartItem
import com.example.andari.model.Categoria
import com.example.andari.model.DatosPedido
import com.example.andari.model.Favorito
import com.example.andari.model.InfoCodigoPostal
import com.example.andari.model.Pedido
import com.example.andari.model.Producto
import com.example.andari.model.stockDe
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.UnauthorizedRestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException

class RepoImpl(
    private val manager: Manager,
    private val catalogo: FuenteCatalogo,
    private val favoritos: FuenteFavoritos,
    private val pedidos: FuentePedidos,
    private val codigosPostales: FuenteCodigoPostal = CodigoPostalManager
) : Repository {

    // ---------- Catálogo ----------

    override suspend fun obtenerProductos(categoria: Categoria): List<Producto> =
        traducirErrores { catalogo.productos(categoria) }

    override suspend fun buscarProducto(id: String): Producto? = traducirErrores { catalogo.producto(id) }

    // ---------- Carrito ----------

    override fun usarCarritoDe(usuarioId: String?) = manager.usarCarritoDe(usuarioId)

    override fun obtenerCarrito(): List<CartItem> = manager.obtenerCarrito()

    override suspend fun agregarAlCarrito(
        producto: Producto,
        talla: Int,
        color: String,
        cantidad: Int
    ): ResultadoCarrito = traducirErrores {
        // Se vuelve a leer el producto: el stock y el precio pudieron cambiar
        val dueno = manager.dueno
        val actual = catalogo.producto(producto.id) ?: return@traducirErrores ResultadoCarrito.SinStock(0)
        mismaCuenta(dueno)
        val disponible = actual.stockDe(talla, color)
        val total = manager.cantidadEnCarrito(producto.id, talla, color) + cantidad
        if (total > disponible) {
            ResultadoCarrito.SinStock(disponible)
        } else {
            manager.agregarAlCarrito(actual, talla, color, cantidad)
            ResultadoCarrito.Listo
        }
    }

    override suspend fun aumentarCantidad(item: CartItem): ResultadoCarrito = traducirErrores {
        val dueno = manager.dueno
        val disponible = catalogo.producto(item.id)?.stockDe(item.talla, item.color) ?: 0
        mismaCuenta(dueno)
        val total = manager.cantidadEnCarrito(item.id, item.talla, item.color) + 1
        if (total > disponible) {
            ResultadoCarrito.SinStock(disponible)
        } else {
            manager.aumentarCantidad(item)
            ResultadoCarrito.Listo
        }
    }

    override fun disminuirCantidad(item: CartItem) = manager.disminuirCantidad(item)

    override fun quitarDelCarrito(item: CartItem) = manager.quitarDelCarrito(item)

    override fun totalCarrito(): Double = manager.totalCarrito()

    override suspend fun revisarCarrito(): List<ProblemaStock> = traducirErrores {
        val ids = manager.obtenerCarrito().map { it.id }.distinct()
        val dueno = manager.dueno
        val actuales = catalogo.productosPorId(ids).associateBy { it.id }
        mismaCuenta(dueno)
        manager.actualizarPrecios(actuales.mapValues { it.value.precio })
        manager.obtenerCarrito().mapNotNull { item ->
            val disponible = actuales[item.id]?.stockDe(item.talla, item.color) ?: 0
            if (item.cantidad > disponible) ProblemaStock(item, disponible) else null
        }
    }

    // ---------- Pedidos ----------

    override suspend fun confirmarPedido(datos: DatosPedido): Pedido {
        val items = manager.obtenerCarrito().toList()
        return try {
            manager.confirmarPedido(datos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ErrorPedido) {
            throw e
        } catch (e: PostgrestRestException) {
            throw errorDePedido(e.code, e.error, items, e)
        } catch (e: Exception) {
            // Sin internet, tiempo agotado o respuesta ilegible: no se sabe si se guardó
            throw ErrorPedido.SinRespuesta(e)
        }
    }

    override suspend fun obtenerPedidos(): List<Pedido> = traducirErrores { pedidos.pedidos() }

    // ---------- Código postal ----------

    override suspend fun consultarCodigoPostal(cp: String): InfoCodigoPostal? =
        traducirErrores { codigosPostales.consultar(cp) }

    // ---------- Favoritos ----------

    override suspend fun obtenerFavoritos(): List<Favorito> = traducirErrores { favoritos.favoritos() }

    override suspend fun agregarFavorito(favorito: Favorito) = traducirErrores { favoritos.agregar(favorito) }

    override suspend fun quitarFavorito(productoId: String) = traducirErrores { favoritos.quitar(productoId) }

    // ---------- Utilidades ----------

    /** Si la sesión cambió mientras se consultaba el stock, no toca el carrito de otra cuenta. */
    private fun mismaCuenta(dueno: String?) {
        if (manager.dueno != dueno) throw SinSesionException()
    }

    private suspend fun <T> traducirErrores(bloque: suspend () -> T): T =
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ErrorDatos) {
            throw e
        } catch (e: Exception) {
            throw ErrorDatos(tipoDeError(e), e)
        }

    private fun tipoDeError(e: Exception): TipoErrorDatos = when (e) {
        is HttpRequestTimeoutException, is HttpRequestException -> TipoErrorDatos.SIN_CONEXION
        is SinSesionException, is UnauthorizedRestException -> TipoErrorDatos.SIN_SESION
        is PostgrestRestException -> when {
            e.code == "42501" -> TipoErrorDatos.SIN_PERMISO                     // falta permiso en la tabla / RLS
            e.code?.startsWith("PGRST3") == true -> TipoErrorDatos.SIN_SESION   // token vencido o inválido
            else -> TipoErrorDatos.DESCONOCIDO
        }
        else -> TipoErrorDatos.DESCONOCIDO
    }
}
