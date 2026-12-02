package com.example.andari.data

import com.example.andari.domain.ErrorPedido
import com.example.andari.model.CartItem
import com.example.andari.model.DatosPedido
import com.example.andari.model.EstadoPedido
import com.example.andari.model.MetodoPago
import com.example.andari.model.Pedido
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Dónde se guardan los pedidos (interfaz para poder probar sin internet). */
interface FuentePedidos {
    suspend fun confirmar(items: List<CartItem>, datos: DatosPedido): Pedido
    suspend fun pedidos(): List<Pedido>
}

@Serializable
data class ItemPedidoDto(
    @SerialName("producto_id") val productoId: String,
    val color: String,
    val talla: Int,
    val cantidad: Int
)

/** Parámetros de la función confirmar_pedido (mismos nombres que en supabase/03_funciones.sql). */
@Serializable
data class ConfirmarPedidoDto(
    val items: List<ItemPedidoDto>,
    val nombre: String,
    val telefono: String,
    val direccion: String,
    val metodo: String
) {
    companion object {
        fun de(items: List<CartItem>, datos: DatosPedido) = ConfirmarPedidoDto(
            items = items.map { ItemPedidoDto(it.id, it.color, it.talla, it.cantidad) },
            nombre = datos.nombre,
            telefono = datos.telefono,
            direccion = datos.direccionCompleta,
            metodo = datos.metodoPago.name
        )
    }
}

/** Fila de public.pedidos. */
@Serializable
data class PedidoDto(
    val id: String,
    val numero: String,
    @SerialName("cliente_id") val clienteId: String,
    val estado: EstadoPedido,
    val fecha: String,
    val total: Double,
    val nombre: String,
    val telefono: String,
    val direccion: String,
    @SerialName("metodo_pago") val metodoPago: MetodoPago
) {
    fun aPedido() = Pedido(
        id = id, numero = numero, clienteId = clienteId, estado = estado, fecha = Instant.parse(fecha),
        total = total, nombre = nombre, telefono = telefono, direccion = direccion, metodoPago = metodoPago
    )
}

/** Pedidos del usuario con sesión en Supabase. */
object PedidosManager : FuentePedidos {

    private const val COLUMNAS =
        "id, numero, cliente_id, estado, fecha, total, nombre, telefono, direccion, metodo_pago"

    /** El número, los precios y el total los pone la base; ahí mismo se revisa y descuenta el stock. */
    override suspend fun confirmar(items: List<CartItem>, datos: DatosPedido): Pedido =
        SupabaseProvider.cliente.postgrest
            .rpc("confirmar_pedido", ConfirmarPedidoDto.de(items, datos))
            .decodeAs<PedidoDto>()
            .aPedido()

    /** Solo los del cliente: un vendedor también puede ver los demás, pero aquí no se mezclan. */
    override suspend fun pedidos(): List<Pedido> {
        val usuario = SupabaseProvider.cliente.auth.currentUserOrNull()?.id ?: throw SinSesionException()
        return SupabaseProvider.cliente.from("pedidos")
            .select(Columns.raw(COLUMNAS)) {
                filter { eq("cliente_id", usuario) }
                order("fecha", Order.DESCENDING)
            }
            .decodeList<PedidoDto>()
            .map { it.aPedido() }
    }
}

// Textos que lanza confirmar_pedido (supabase/03_funciones.sql). Si cambian allá, cambiar aquí.
private val TEXTO_SIN_STOCK = Regex("^Stock insuficiente para (.+) talla (\\d+) \\(quedan (\\d+)\\)$")
private val TEXTO_NO_DISPONIBLE = Regex("^El producto (.+) \\(color .+, talla (\\d+)\\) no está disponible$")

/** Convierte la respuesta de error de Supabase. [codigo] null = no respondió la base de datos. */
fun errorDePedido(codigo: String?, mensaje: String, items: List<CartItem>, causa: Throwable? = null): ErrorPedido {
    TEXTO_SIN_STOCK.find(mensaje)?.let { r ->
        val (nombre, talla, quedan) = r.destructured
        return ErrorPedido.SinStock(nombre, talla.toInt(), quedan.toInt())
    }
    TEXTO_NO_DISPONIBLE.find(mensaje)?.let { r ->
        val (id, talla) = r.destructured
        val nombre = items.firstOrNull { it.id == id }?.nombre ?: id
        return ErrorPedido.SinStock(nombre, talla.toInt(), 0)
    }
    return when {
        codigo == null -> ErrorPedido.SinRespuesta(causa)
        codigo == "28000" || codigo == "42501" || codigo.startsWith("PGRST3") -> ErrorPedido.SinSesion()
        else -> ErrorPedido.Rechazado(causa)
    }
}
