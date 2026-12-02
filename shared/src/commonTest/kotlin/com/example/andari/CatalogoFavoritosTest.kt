package com.example.andari

import com.example.andari.data.AlmacenCarrito
import com.example.andari.data.CartItemDto
import com.example.andari.data.FavoritoDto
import com.example.andari.data.FuenteCatalogo
import com.example.andari.data.FuenteFavoritos
import com.example.andari.data.Manager
import com.example.andari.data.ProductoDto
import com.example.andari.data.RepoImpl
import com.example.andari.data.SinSesionException
import com.example.andari.domain.ErrorDatos
import com.example.andari.domain.TipoErrorDatos
import com.example.andari.model.CartItem
import com.example.andari.model.Categoria
import com.example.andari.model.DatosPedido
import com.example.andari.model.Favorito
import com.example.andari.model.ImagenProducto
import com.example.andari.model.MetodoPago
import com.example.andari.model.Producto
import com.example.andari.model.Variante
import com.example.andari.presentation.EstadoCarga
import com.example.andari.presentation.ViewModel
import com.example.andari.ui.diseno.DisenoProductos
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

private fun producto(
    id: String,
    categoria: Categoria = Categoria.DAMA,
    stock: Int = 10,
    precio: Double = 520.0,
    variantes: List<Variante> = listOf(Variante("Único", 24, stock))
) = Producto(id, "Producto $id", categoria, "", precio, ImagenProducto.Recurso(id), true, variantes)

private fun favorito(id: String) = Favorito(id, "Producto $id", 24, 520.0, ImagenProducto.Recurso(id))

private val SIN_CONEXION = ErrorDatos(TipoErrorDatos.SIN_CONEXION)

private class CatalogoFalso(vararg iniciales: Producto) : FuenteCatalogo {
    var productos = iniciales.toList()
    var error: Exception? = null
    override suspend fun productos(categoria: Categoria): List<Producto> {
        error?.let { throw it }
        return productos.filter { it.categoria == categoria }
    }
    override suspend fun producto(id: String) = productosPorId(listOf(id)).firstOrNull()
    override suspend fun productosPorId(ids: List<String>): List<Producto> {
        error?.let { throw it }
        return productos.filter { it.id in ids }
    }
}

/** Imita la tabla. Cada operación puede quedar detenida (esperas) o fallar (errores), en orden. */
private class FavoritosFalso(vararg iniciales: String) : FuenteFavoritos {
    val tabla = iniciales.map { favorito(it) }.toMutableList()
    val esperas = ArrayDeque<CompletableDeferred<Unit>>()
    val errores = ArrayDeque<Exception?>()
    val operaciones = mutableListOf<String>()
    var errorAlLeer: Exception? = null

    private suspend fun turno() {
        esperas.removeFirstOrNull()?.await()
        errores.removeFirstOrNull()?.let { throw it }
    }
    override suspend fun favoritos(): List<Favorito> { errorAlLeer?.let { throw it }; return tabla.toList() }
    override suspend fun agregar(favorito: Favorito) {
        operaciones += "+${favorito.id}"; turno(); if (tabla.none { it.id == favorito.id }) tabla += favorito
    }
    override suspend fun quitar(productoId: String) {
        operaciones += "-$productoId"; turno(); tabla.removeAll { it.id == productoId }
    }
}

/** Imita la memoria del teléfono: guarda texto, como el almacén real. */
private class AlmacenFalso : AlmacenCarrito {
    val guardado = mutableMapOf<String?, String>()
    override fun leer(dueno: String?) =
        guardado[dueno]?.let { t -> Json.decodeFromString<List<CartItemDto>>(t).map { it.aItem() } } ?: emptyList()
    override fun guardar(dueno: String?, items: List<CartItem>) {
        guardado[dueno] = Json.encodeToString(items.map { CartItemDto.de(it) })
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoFavoritosTest {

    @BeforeTest fun antes() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }
    @AfterTest fun despues() {
        Dispatchers.resetMain()
    }

    private fun vm(catalogo: FuenteCatalogo = CatalogoFalso(producto("forro")), favoritos: FuenteFavoritos = FavoritosFalso(), almacen: AlmacenCarrito = AlmacenFalso()) =
        ViewModel(RepoImpl(Manager(almacen), catalogo, favoritos))

    private val ViewModel.ids get() = uiState.value.favoritos.map { it.id }
    private val ViewModel.aviso get() = uiState.value.aviso?.texto

    // ---------- Catálogo ----------

    @Test fun catalogoExitoYVacio() {
        val vm = vm()
        val dama = assertIs<EstadoCarga.Exito<List<Producto>>>(vm.uiState.value.catalogo[Categoria.DAMA])
        assertEquals(listOf("forro"), dama.datos.map { it.id })
        assertEquals(EstadoCarga.Vacio, vm.uiState.value.catalogo[Categoria.NINO])
    }

    @Test fun catalogoErrorYReintentar() {
        val catalogo = CatalogoFalso(producto("forro")).apply { error = SIN_CONEXION }
        val vm = vm(catalogo)
        val e = assertIs<EstadoCarga.Error>(vm.uiState.value.catalogo[Categoria.DAMA])
        assertEquals("No hay conexión. Revisa tu internet e inténtalo de nuevo.", e.mensaje)
        catalogo.error = null
        vm.cargarProductos(Categoria.DAMA)
        assertIs<EstadoCarga.Exito<*>>(vm.uiState.value.catalogo[Categoria.DAMA])
        // Solo se reintentó Dama
        assertIs<EstadoCarga.Error>(vm.uiState.value.catalogo[Categoria.NINO])
    }

    @Test fun errorInesperadoNoTruena() {
        val vm = vm(CatalogoFalso().apply { error = IllegalStateException("json raro") })
        val e = assertIs<EstadoCarga.Error>(vm.uiState.value.catalogo[Categoria.DAMA])
        assertEquals("Ocurrió un error. Inténtalo de nuevo.", e.mensaje)
    }

    @Test fun articuloSeActualizaConElStockNuevo() {
        val catalogo = CatalogoFalso(producto("forro", stock = 10)); val vm = vm(catalogo)
        catalogo.productos = listOf(producto("forro", stock = 3, precio = 600.0))
        vm.abrirArticulo("forro")
        val p = assertIs<EstadoCarga.Exito<Producto>>(vm.uiState.value.articulo).datos
        assertEquals(3, p.variantes.first().stock)
        assertEquals(600.0, p.precio)
    }

    @Test fun articuloSinInternetMuestraLoQueYaTenia() {
        val catalogo = CatalogoFalso(producto("forro")); val vm = vm(catalogo)
        catalogo.error = SIN_CONEXION
        vm.abrirArticulo("forro")
        assertIs<EstadoCarga.Exito<Producto>>(vm.uiState.value.articulo)
        vm.abrirArticulo("desconocido")
        assertIs<EstadoCarga.Error>(vm.uiState.value.articulo)
    }

    @Test fun articuloQueYaNoSeVende() {
        val catalogo = CatalogoFalso(producto("forro")); val vm = vm(catalogo)
        catalogo.productos = emptyList()
        vm.abrirArticulo("forro")
        assertEquals(EstadoCarga.Vacio, vm.uiState.value.articulo)
    }

    // ---------- Favoritos ----------

    @Test fun favoritosDelUsuario() {
        val vm = vm(favoritos = FavoritosFalso("forro", "tacon"))
        assertEquals(emptyList(), vm.ids)
        vm.cambiarUsuario("ana")
        assertEquals(listOf("forro", "tacon"), vm.ids)
        vm.cambiarUsuario(null)
        assertEquals(emptyList(), vm.ids)
    }

    @Test fun corazonCambiaAntesDeGuardar() {
        val fuente = FavoritosFalso(); val espera = CompletableDeferred<Unit>(); fuente.esperas += espera
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        vm.alternarFavorito(producto("forro"), 24)
        assertEquals(listOf("forro"), vm.ids)
        assertTrue(fuente.tabla.isEmpty())
        espera.complete(Unit)
        assertEquals(listOf("forro"), fuente.tabla.map { it.id })
        assertEquals(24, fuente.tabla.single().talla)
        assertNull(vm.aviso)
    }

    @Test fun siFallaAgregarSeRevierte() {
        val fuente = FavoritosFalso().apply { errores += SIN_CONEXION }
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        vm.alternarFavorito(producto("forro"), 24)
        assertEquals(emptyList(), vm.ids)
        assertEquals("No se guardó tu favorito. No hay conexión. Revisa tu internet e inténtalo de nuevo.", vm.aviso)
    }

    @Test fun siFallaQuitarSeRevierte() {
        val fuente = FavoritosFalso("forro").apply { errores += SIN_CONEXION }
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        vm.quitarFavorito(favorito("forro"))
        assertEquals(listOf("forro"), vm.ids)
    }

    @Test fun revertirUnoNoAfectaALosDemas() {
        val fuente = FavoritosFalso("tacon").apply { errores += null; errores += SIN_CONEXION }
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        vm.alternarFavorito(producto("forro"), 24)
        vm.alternarFavorito(producto("bordado"), 24)
        assertEquals(listOf("tacon", "forro"), vm.ids)
    }

    @Test fun toquesRapidosSeGuardanEnOrden() {
        val fuente = FavoritosFalso(); val espera = CompletableDeferred<Unit>(); fuente.esperas += espera
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        repeat(3) { vm.alternarFavorito(producto("forro"), 24) }   // poner, quitar, poner
        assertEquals(listOf("forro"), vm.ids)
        espera.complete(Unit)
        assertEquals(listOf("+forro", "-forro", "+forro"), fuente.operaciones)
        assertEquals(listOf("forro"), vm.ids)
        assertEquals(listOf("forro"), fuente.tabla.map { it.id })
    }

    @Test fun toquesRapidosQueFallanQuedanComoEnLaTabla() {
        val fuente = FavoritosFalso().apply { errores += SIN_CONEXION; errores += SIN_CONEXION }
        val espera = CompletableDeferred<Unit>(); fuente.esperas += espera
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        repeat(2) { vm.alternarFavorito(producto("forro"), 24) }   // poner y quitar: fallan los dos
        espera.complete(Unit)
        assertEquals(emptyList(), vm.ids)
        assertTrue(fuente.tabla.isEmpty())
    }

    @Test fun alCambiarDeCuentaNoGuardaEnLaCuentaNueva() {
        val fuente = FavoritosFalso(); val espera = CompletableDeferred<Unit>(); fuente.esperas += espera
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        vm.alternarFavorito(producto("forro"), 24)     // en curso
        vm.alternarFavorito(producto("tacon"), 24)     // en espera
        vm.cambiarUsuario("beto")
        espera.complete(Unit)
        assertEquals(listOf("+forro"), fuente.operaciones)   // el segundo ya no se envió
    }

    @Test fun errorAlCargarFavoritosYReintentar() {
        val fuente = FavoritosFalso("forro").apply { errorAlLeer = SIN_CONEXION }
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        assertIs<EstadoCarga.Error>(vm.uiState.value.cargaFavoritos)
        fuente.errorAlLeer = null
        vm.cargarFavoritos()
        assertEquals(listOf("forro"), vm.ids)
    }

    @Test fun sinSesionNoGuardaFavoritos() {
        val fuente = FavoritosFalso(); val vm = vm(favoritos = fuente)
        vm.alternarFavorito(producto("forro"), 24)
        assertTrue(fuente.operaciones.isEmpty())
        assertEquals(emptyList(), vm.ids)
    }

    @Test fun sesionVencidaAlGuardar() {
        val fuente = FavoritosFalso().apply { errores += SinSesionException() }
        val vm = vm(favoritos = fuente).apply { cambiarUsuario("ana") }
        vm.alternarFavorito(producto("forro"), 24)
        assertTrue(vm.aviso!!.contains("Tu sesión expiró"))
    }

    // ---------- Carrito ----------

    @Test fun carritoGuardaTallaYColorYUsaElPrecioActual() {
        val viejo = producto("forro", precio = 520.0)
        val vm = vm(CatalogoFalso(producto("forro", precio = 600.0))); var termino = false
        vm.agregarAlCarrito(viejo, 24, "Único", 2) { termino = true }
        val item = vm.uiState.value.carrito.single()
        assertEquals(listOf<Any>(24, "Único", 2, 600.0), listOf<Any>(item.talla, item.color, item.cantidad, item.precio))
        assertTrue(termino)
        assertFalse(vm.uiState.value.carritoOcupado)
    }

    @Test fun noAgregaMasDeLoQueHay() {
        val p = producto("forro", stock = 3); val vm = vm(CatalogoFalso(p)); var veces = 0
        vm.agregarAlCarrito(p, 24, "Único", 2) { veces++ }
        vm.agregarAlCarrito(p, 24, "Único", 2) { veces++ }   // 2 + 2 > 3
        assertEquals(1, veces)
        assertEquals(2, vm.uiState.value.carrito.single().cantidad)
        assertEquals("Solo quedan 3 piezas de Producto forro talla 24.", vm.aviso)
    }

    @Test fun masRespetaElStock() {
        val p = producto("forro", stock = 1); val vm = vm(CatalogoFalso(p))
        vm.agregarAlCarrito(p, 24, "Único", 1)
        vm.aumentarCantidad(vm.uiState.value.carrito.single())
        assertEquals(1, vm.uiState.value.carrito.single().cantidad)
        assertEquals("Solo queda 1 pieza de Producto forro talla 24.", vm.aviso)
    }

    @Test fun agotadoYColorInexistente() {
        val p = producto("forro", stock = 0); val vm = vm(CatalogoFalso(p))
        vm.agregarAlCarrito(p, 24, "Único", 1)
        assertEquals("Producto forro talla 24 está agotado.", vm.aviso)
        vm.agregarAlCarrito(p, 24, "Rojo", 1)
        assertTrue(vm.uiState.value.carrito.isEmpty())
    }

    @Test fun coloresDistintosSonRenglonesDistintos() {
        val p = producto("forro", variantes = listOf(Variante("Café", 24, 5), Variante("Rojo", 24, 1)))
        val vm = vm(CatalogoFalso(p))
        vm.agregarAlCarrito(p, 24, "Café", 1)
        vm.agregarAlCarrito(p, 24, "Rojo", 1)
        assertEquals(listOf("Café", "Rojo"), vm.uiState.value.carrito.map { it.color })
        vm.aumentarCantidad(vm.uiState.value.carrito[0])
        assertEquals(listOf(2, 1), vm.uiState.value.carrito.map { it.cantidad })
    }

    @Test fun sinInternetNoAgrega() {
        val p = producto("forro"); val catalogo = CatalogoFalso(p); val vm = vm(catalogo)
        catalogo.error = SIN_CONEXION
        vm.agregarAlCarrito(p, 24, "Único", 1)
        assertTrue(vm.uiState.value.carrito.isEmpty())
        assertTrue(vm.aviso!!.startsWith("No hay conexión"))
        assertFalse(vm.uiState.value.carritoOcupado)
    }

    @Test fun alPagarRevisaQueSigaAlcanzando() {
        val p = producto("forro", stock = 5); val catalogo = CatalogoFalso(p); val vm = vm(catalogo); var paso = false
        vm.agregarAlCarrito(p, 24, "Único", 4)
        catalogo.productos = listOf(producto("forro", stock = 2))   // alguien más compró
        vm.revisarCarrito { paso = true }
        assertFalse(paso)
        assertEquals("Solo quedan 2 piezas de Producto forro talla 24.", vm.aviso)
        repeat(2) { vm.disminuirCantidad(vm.uiState.value.carrito.single()) }
        vm.revisarCarrito { paso = true }
        assertTrue(paso)
    }

    // ---------- Carrito por cuenta ----------

    private val ViewModel.carrito get() = uiState.value.carrito.map { it.id to it.cantidad }

    @Test fun carritoSigueAlCerrarSesionYVolverAEntrar() {
        val p = producto("forro"); val vm = vm(CatalogoFalso(p))
        vm.cambiarUsuario("ana")
        vm.agregarAlCarrito(p, 24, "Único", 2)
        vm.cambiarUsuario(null)
        assertEquals(emptyList(), vm.carrito)
        vm.cambiarUsuario("ana")
        assertEquals(listOf("forro" to 2), vm.carrito)
        assertEquals(1040.0, vm.uiState.value.totalCarrito)
    }

    @Test fun loQueSeQuitaYaNoRegresa() {
        val p = producto("forro"); val vm = vm(CatalogoFalso(p))
        vm.cambiarUsuario("ana")
        vm.agregarAlCarrito(p, 24, "Único", 2)
        vm.quitarDelCarrito(vm.uiState.value.carrito.single())
        vm.cambiarUsuario(null)
        vm.cambiarUsuario("ana")
        assertEquals(emptyList(), vm.carrito)
    }

    @Test fun carritoSigueAlCerrarLaApp() {
        val p = producto("forro"); val almacen = AlmacenFalso()
        vm(CatalogoFalso(p), almacen = almacen).apply { cambiarUsuario("ana"); agregarAlCarrito(p, 24, "Único", 2) }
        val nueva = vm(CatalogoFalso(p), almacen = almacen)   // se abre otra vez
        assertEquals(emptyList(), nueva.carrito)
        nueva.cambiarUsuario("ana")
        val item = nueva.uiState.value.carrito.single()
        assertEquals(listOf<Any?>(2, 24, "Único", ImagenProducto.Recurso("forro")), listOf<Any?>(item.cantidad, item.talla, item.color, item.imagen))
    }

    @Test fun otraCuentaNoVeMiCarrito() {
        val p = producto("forro"); val vm = vm(CatalogoFalso(p))
        vm.cambiarUsuario("ana")
        vm.agregarAlCarrito(p, 24, "Único", 2)
        vm.cambiarUsuario(null)
        vm.cambiarUsuario("beto")
        assertEquals(emptyList(), vm.carrito)
        vm.cambiarUsuario("ana")
        assertEquals(listOf("forro" to 2), vm.carrito)
    }

    @Test fun loAgregadoSinSesionSeSumaAlEntrar() {
        val a = producto("forro"); val b = producto("tacon"); val vm = vm(CatalogoFalso(a, b))
        vm.cambiarUsuario("ana")
        vm.agregarAlCarrito(a, 24, "Único", 1)
        vm.cambiarUsuario(null)
        vm.agregarAlCarrito(a, 24, "Único", 2)
        vm.agregarAlCarrito(b, 24, "Único", 1)
        vm.cambiarUsuario("ana")
        assertEquals(listOf("forro" to 3, "tacon" to 1), vm.carrito)
        vm.cambiarUsuario(null)
        assertEquals(emptyList(), vm.carrito)   // no se suma dos veces
        vm.cambiarUsuario("ana")
        assertEquals(listOf("forro" to 3, "tacon" to 1), vm.carrito)
    }

    @Test fun pedidoConfirmadoVaciaElCarritoGuardado() {
        val p = producto("forro"); val vm = vm(CatalogoFalso(p))
        vm.cambiarUsuario("ana")
        vm.agregarAlCarrito(p, 24, "Único", 1)
        vm.confirmarPedido(DatosPedido("Ana", "55", "c", "c", "c", "e", "01000", "", MetodoPago.EFECTIVO))
        vm.cambiarUsuario(null)
        vm.cambiarUsuario("ana")
        assertEquals(emptyList(), vm.carrito)
    }

    @Test fun alPagarSeUsaElPrecioActual() {
        val p = producto("forro", precio = 520.0); val catalogo = CatalogoFalso(p); val vm = vm(catalogo)
        vm.agregarAlCarrito(p, 24, "Único", 2)
        catalogo.productos = listOf(producto("forro", precio = 600.0))
        vm.revisarCarrito {}
        assertEquals(1200.0, vm.uiState.value.totalCarrito)
    }

    @Test fun siCierroSesionMientrasAgregaNoCaeEnOtroCarrito() {
        val p = producto("forro"); val espera = CompletableDeferred<Unit>()
        val lento = object : FuenteCatalogo by CatalogoFalso(p) {
            override suspend fun producto(id: String): Producto { espera.await(); return p }
        }
        val vm = vm(lento)
        vm.cambiarUsuario("ana")
        vm.agregarAlCarrito(p, 24, "Único", 1)
        vm.cambiarUsuario(null)
        espera.complete(Unit)
        assertEquals(emptyList(), vm.carrito)
    }

    // ---------- JSON de Supabase ----------

    private val json = Json { ignoreUnknownKeys = true }

    @Test fun leeProductoDeSupabase() {
        val p = json.decodeFromString<ProductoDto>(
            """{"id":"forro","nombre":"Dama","categoria":"DAMA","descripcion":"d","precio":520.00,"imagen_url":null,
               "activo":true,"variantes":[{"color":"Único","talla":25,"stock":0},{"color":"Único","talla":23,"stock":10}]}"""
        ).aProducto()!!
        assertEquals(520.0, p.precio)
        assertEquals(ImagenProducto.Recurso("forro"), p.imagen)
        assertEquals(listOf(23, 25), p.variantes.map { it.talla })   // ordenadas
    }

    @Test fun leeUrlYCategoriaDesconocida() {
        val conUrl = """{"id":"x","nombre":"X","categoria":"NINO","precio":1,"imagen_url":"https://ejemplo.invalid/a.jpg"}"""
        assertEquals(ImagenProducto.Url("https://ejemplo.invalid/a.jpg"), json.decodeFromString<ProductoDto>(conUrl).aProducto()!!.imagen)
        assertNull(json.decodeFromString<ProductoDto>(conUrl.replace("NINO", "OTRA")).aProducto())
    }

    @Test fun favoritoDeProductoInactivoSeOmite() {
        assertNull(json.decodeFromString<FavoritoDto>("""{"talla":24,"productos":null}""").aFavorito())
        val f = json.decodeFromString<FavoritoDto>(
            """{"talla":24,"productos":{"id":"forro","nombre":"Dama","categoria":"DAMA","precio":520}}"""
        ).aFavorito()!!
        assertEquals(24, f.talla)
        assertEquals("Dama", f.nombre)
    }

    // ---------- Diseño ----------

    @Test fun ordenDeFigmaYNombreNuevo() {
        val lista = listOf("nuevo", "esqueleto", "forro", "tacon", "bordado").map { producto(it) }
        assertEquals(listOf("forro", "bordado", "tacon", "esqueleto", "nuevo"), DisenoProductos.enOrden(lista).map { it.id })
        val forro = producto("forro").copy(nombre = "Dama Forro de Colores Trenza")
        assertEquals("Dama Forro Colores Trenza", DisenoProductos.menu(forro).nombre)
        assertEquals("Otro nombre", DisenoProductos.menu(forro.copy(nombre = "Otro nombre")).nombre)
    }

    @Test fun tallaInicialSegura() {
        assertEquals(24, DisenoProductos.tallaInicial(producto("forro")))
        val sinLa24 = producto("forro", variantes = listOf(Variante("Único", 22, 0), Variante("Único", 23, 4)))
        assertEquals(23, DisenoProductos.tallaInicial(sinLa24))
        assertNull(DisenoProductos.tallaInicial(producto("forro", variantes = emptyList())))
    }
}
