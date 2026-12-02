package com.example.andari

import com.example.andari.data.AlmacenCarrito
import com.example.andari.data.ConfirmarPedidoDto
import com.example.andari.data.FuenteCatalogo
import com.example.andari.data.FuenteFavoritos
import com.example.andari.data.FuentePedidos
import com.example.andari.data.Manager
import com.example.andari.data.PedidoDto
import com.example.andari.data.RepoImpl
import com.example.andari.data.errorDePedido
import com.example.andari.domain.ErrorPedido
import com.example.andari.model.CartItem
import com.example.andari.model.Categoria
import com.example.andari.model.DatosPedido
import com.example.andari.model.EstadoPedido
import com.example.andari.model.Favorito
import com.example.andari.model.ImagenProducto
import com.example.andari.model.MetodoPago
import com.example.andari.model.Pedido
import com.example.andari.model.Producto
import com.example.andari.model.Variante
import com.example.andari.presentation.EstadoCarga
import com.example.andari.presentation.ViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

private fun huarache(id: String) = Producto(
    id, "Huarache $id", Categoria.DAMA, "", 520.0, ImagenProducto.Recurso(id), true,
    listOf(Variante("Único", 24, 10))
)

private val FORRO = huarache("forro")
private val TACON = huarache("tacon")
private val DATOS = DatosPedido("Ana", "5512345678", "Calle 1", "Centro", "CDMX", "CDMX", "01000", "", MetodoPago.EFECTIVO)

// Respuestas reales de PostgREST (capturadas en la prueba con Docker)
private const val FILA = """{"id":"6a0386a4-77ad-4e0e-a2a7-e928823970cd","numero":"AND-1001",
"cliente_id":"00000000-0000-0000-0000-00000000000a","estado":"PENDIENTE","fecha":"2026-12-02T14:08:38.850587+00:00",
"total":1040.00,"nombre":"Ana","telefono":"5512345678","direccion":"Calle 1","metodo_pago":"EFECTIVO"}"""

private object CatalogoFijo : FuenteCatalogo {
    private val todos = listOf(FORRO, TACON)
    override suspend fun productos(categoria: Categoria) = todos
    override suspend fun producto(id: String) = todos.firstOrNull { it.id == id }
    override suspend fun productosPorId(ids: List<String>) = todos.filter { it.id in ids }
}

private object SinFavoritos : FuenteFavoritos {
    override suspend fun favoritos() = emptyList<Favorito>()
    override suspend fun agregar(favorito: Favorito) {}
    override suspend fun quitar(productoId: String) {}
}

private class AlmacenMemoria : AlmacenCarrito {
    private val datos = mutableMapOf<String?, List<CartItem>>()
    override fun leer(dueno: String?) = datos[dueno].orEmpty()
    override fun guardar(dueno: String?, items: List<CartItem>) { datos[dueno] = items }
}

private class PedidosFalso : FuentePedidos {
    val enviados = mutableListOf<List<CartItem>>()
    var error: Exception? = null
    var espera: CompletableDeferred<Unit>? = null
    override suspend fun confirmar(items: List<CartItem>, datos: DatosPedido): Pedido {
        enviados += items
        espera?.await()
        error?.let { throw it }
        return Json.decodeFromString<PedidoDto>(FILA).aPedido()
    }
    override suspend fun pedidos(): List<Pedido> {
        error?.let { throw it }
        return enviados.map { Json.decodeFromString<PedidoDto>(FILA).aPedido() }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosTest {

    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private fun vm(pedidos: PedidosFalso) =
        ViewModel(RepoImpl(Manager(AlmacenMemoria(), pedidos), CatalogoFijo, SinFavoritos, pedidos)).apply {
            cambiarUsuario("ana")
            agregarAlCarrito(FORRO, 24, "Único", 2)
        }

    private val ViewModel.carrito get() = uiState.value.carrito.map { it.id to it.cantidad }

    // ---------- Confirmar ----------

    @Test fun siFuncionaVaciaElCarritoYMuestraElPedidoReal() {
        val p = PedidosFalso(); val vm = vm(p); var fue = false
        vm.confirmarPedido(DATOS) { fue = true }
        assertTrue(fue)
        assertEquals("AND-1001", vm.uiState.value.ultimoPedido?.numero)
        assertEquals(1040.0, vm.uiState.value.ultimoPedido?.total)
        assertEquals(emptyList(), vm.carrito)
        assertFalse(vm.uiState.value.confirmando)
        vm.cambiarUsuario(null); vm.cambiarUsuario("ana")
        assertEquals(emptyList(), vm.carrito)   // también se vació el guardado
    }

    @Test fun sinStockConservaElCarrito() {
        val p = PedidosFalso().apply { error = ErrorPedido.SinStock("Huarache forro", 24, 1) }
        val vm = vm(p); var fue = false
        vm.confirmarPedido(DATOS) { fue = true }
        assertFalse(fue)
        assertEquals("Solo queda 1 pieza de Huarache forro talla 24.", vm.uiState.value.errorPedido)
        assertEquals(listOf("forro" to 2), vm.carrito)
        assertNull(vm.uiState.value.ultimoPedido)
        assertFalse(vm.uiState.value.confirmando)
        p.error = null
        vm.confirmarPedido(DATOS) { fue = true }
        assertTrue(fue)
        assertNull(vm.uiState.value.errorPedido)
    }

    @Test fun variosToquesMandanUnSoloPedido() {
        val p = PedidosFalso().apply { espera = CompletableDeferred() }; val vm = vm(p); var veces = 0
        repeat(5) { vm.confirmarPedido(DATOS) { veces++ } }
        assertTrue(vm.uiState.value.confirmando)
        p.espera!!.complete(Unit)
        assertEquals(1, p.enviados.size)
        assertEquals(1, veces)
        assertFalse(vm.uiState.value.confirmando)
    }

    @Test fun sinRespuestaConservaElCarritoYPideRevisar() {
        val p = PedidosFalso().apply { error = IllegalStateException("se cortó") }; val vm = vm(p)
        vm.confirmarPedido(DATOS) {}
        assertTrue(vm.uiState.value.errorPedido!!.contains("revisa en tu Perfil"))
        assertEquals(listOf("forro" to 2), vm.carrito)
    }

    @Test fun loAgregadoMientrasSeEnviaNoSePierde() {
        val p = PedidosFalso().apply { espera = CompletableDeferred() }; val vm = vm(p)
        vm.confirmarPedido(DATOS) {}
        vm.agregarAlCarrito(FORRO, 24, "Único", 1)
        vm.agregarAlCarrito(TACON, 24, "Único", 1)
        p.espera!!.complete(Unit)
        assertEquals(listOf("forro" to 1, "tacon" to 1), vm.carrito)
    }

    @Test fun siCambiaDeCuentaMientrasSeEnvia() {
        val p = PedidosFalso().apply { espera = CompletableDeferred() }; val vm = vm(p); var fue = false
        vm.confirmarPedido(DATOS) { fue = true }
        vm.cambiarUsuario("beto")
        vm.agregarAlCarrito(FORRO, 24, "Único", 3)
        p.espera!!.complete(Unit)
        assertFalse(fue)
        assertNull(vm.uiState.value.ultimoPedido)        // Beto no ve el pedido de Ana
        assertEquals(listOf("forro" to 3), vm.carrito)   // ni pierde su carrito
        vm.cambiarUsuario("ana")
        assertEquals(emptyList(), vm.carrito)            // lo de Ana sí se compró
    }

    // ---------- Perfil ----------

    @Test fun perfilListaLosPedidos() {
        val p = PedidosFalso(); val vm = vm(p)
        vm.cargarPedidos()
        assertEquals(EstadoCarga.Vacio, vm.uiState.value.pedidos)
        vm.confirmarPedido(DATOS) {}
        vm.cargarPedidos()
        val lista = assertIs<EstadoCarga.Exito<List<Pedido>>>(vm.uiState.value.pedidos).datos
        assertEquals("AND-1001", lista.single().numero)
        assertEquals(EstadoPedido.PENDIENTE, lista.single().estado)
        vm.cambiarUsuario("beto")
        assertEquals(EstadoCarga.Cargando, vm.uiState.value.pedidos)   // no se queda la lista de Ana
    }

    @Test fun perfilErrorYReintentar() {
        val p = PedidosFalso().apply { error = IllegalStateException("x") }; val vm = vm(p)
        vm.cargarPedidos()
        assertIs<EstadoCarga.Error>(vm.uiState.value.pedidos)
        p.error = null
        vm.cargarPedidos()
        assertEquals(EstadoCarga.Vacio, vm.uiState.value.pedidos)
    }

    // ---------- Respuestas reales de Supabase ----------

    private val items = listOf(CartItem("forro", "Huarache forro", 24, "Único", 520.0, 2))

    @Test fun leeElPedido() {
        val p = Json.decodeFromString<PedidoDto>(FILA).aPedido()
        assertEquals(Instant.parse("2026-12-02T14:08:38.850587Z"), p.fecha)
        assertEquals(MetodoPago.EFECTIVO, p.metodoPago)
    }

    @Test fun enviaLoQueEsperaLaFuncion() {
        val dto = ConfirmarPedidoDto.de(items, DATOS.copy(referencias = "Casa azul"))
        assertEquals(
            """{"items":[{"producto_id":"forro","color":"Único","talla":24,"cantidad":2}],"nombre":"Ana","telefono":"5512345678",""" +
                """"direccion":"Calle 1, Col. Centro, CDMX, CDMX, C.P. 01000 (Referencias: Casa azul)","metodo":"EFECTIVO"}""",
            Json.encodeToString(dto)
        )
    }

    @Test fun errorSinStock() {
        val e = errorDePedido("P0001", "Stock insuficiente para Dama Forro de Colores Trenza talla 24 (quedan 8)", items)
        assertIs<ErrorPedido.SinStock>(e)
        assertEquals(listOf<Any>("Dama Forro de Colores Trenza", 24, 8), listOf<Any>(e.nombreProducto, e.talla, e.disponible))
    }

    @Test fun errorProductoNoDisponibleUsaElNombre() {
        val e = errorDePedido("P0002", "El producto forro (color Único, talla 24) no está disponible", items)
        assertIs<ErrorPedido.SinStock>(e)
        assertEquals(listOf<Any>("Huarache forro", 24, 0), listOf<Any>(e.nombreProducto, e.talla, e.disponible))
    }

    @Test fun otrosErrores() {
        assertIs<ErrorPedido.SinSesion>(errorDePedido("42501", "permission denied for function confirmar_pedido", items))
        assertIs<ErrorPedido.SinSesion>(errorDePedido("PGRST303", "JWT expired", items))
        assertIs<ErrorPedido.Rechazado>(errorDePedido("22023", "Método de pago no válido: X", items))
        assertIs<ErrorPedido.Rechazado>(errorDePedido("P0002", "El usuario no tiene perfil", items))
        assertIs<ErrorPedido.SinRespuesta>(errorDePedido(null, "Unknown error", items))
    }
}
