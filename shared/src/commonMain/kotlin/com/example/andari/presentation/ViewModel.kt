package com.example.andari.presentation

import com.example.andari.domain.ErrorDatos
import com.example.andari.domain.Repository
import com.example.andari.domain.ResultadoCarrito
import com.example.andari.domain.TipoErrorDatos
import com.example.andari.model.CartItem
import com.example.andari.model.Categoria
import com.example.andari.model.DatosPedido
import com.example.andari.model.Favorito
import com.example.andari.model.Pedido
import com.example.andari.model.Producto
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import moe.tlaster.precompose.viewmodel.viewModelScope
import moe.tlaster.precompose.viewmodel.ViewModel as PreComposeViewModel

class ViewModel(private val repo: Repository) : PreComposeViewModel() {

    data class UIState(
        val catalogo: Map<Categoria, EstadoCarga<List<Producto>>> =
            Categoria.entries.associateWith { EstadoCarga.Cargando },
        /** Producto abierto en la pantalla de artículo. */
        val articuloId: String? = null,
        val articulo: EstadoCarga<Producto> = EstadoCarga.Cargando,
        val favoritos: List<Favorito> = emptyList(),
        val cargaFavoritos: EstadoCarga<Unit> = EstadoCarga.Vacio,
        val carrito: List<CartItem> = emptyList(),
        val totalCarrito: Double = 0.0,
        /** true mientras se revisa el stock en internet. */
        val carritoOcupado: Boolean = false,
        val ultimoPedido: Pedido? = null,
        val aviso: Aviso? = null
    )

    private val _uiState = MutableStateFlow(UIState())
    val uiState: StateFlow<UIState> = _uiState.asStateFlow()

    private var numeroAviso = 0

    init {
        repo.usarCarritoDe(null)
        Categoria.entries.forEach { cargarProductos(it) }
        actualizarCarrito()
    }

    // ---------- Catálogo ----------

    /** También es la acción del botón Reintentar. */
    fun cargarProductos(categoria: Categoria) {
        ponerCatalogo(categoria, EstadoCarga.Cargando)
        viewModelScope.launch {
            val estado = try {
                val productos = repo.obtenerProductos(categoria)
                if (productos.isEmpty()) EstadoCarga.Vacio else EstadoCarga.Exito(productos)
            } catch (e: ErrorDatos) {
                EstadoCarga.Error(mensajeDe(e))
            }
            ponerCatalogo(categoria, estado)
        }
    }

    private fun ponerCatalogo(categoria: Categoria, estado: EstadoCarga<List<Producto>>) =
        _uiState.update { it.copy(catalogo = it.catalogo + (categoria to estado)) }

    private var trabajoArticulo: Job? = null

    /** Muestra lo que ya se tenía y, en segundo plano, trae el precio y el stock actuales. */
    fun abrirArticulo(id: String) {
        trabajoArticulo?.cancel()
        val conocido = _uiState.value.catalogo.values
            .filterIsInstance<EstadoCarga.Exito<List<Producto>>>()
            .flatMap { it.datos }
            .firstOrNull { it.id == id }
        _uiState.update {
            it.copy(
                articuloId = id,
                articulo = if (conocido != null) EstadoCarga.Exito(conocido) else EstadoCarga.Cargando
            )
        }
        trabajoArticulo = viewModelScope.launch {
            val estado = try {
                repo.buscarProducto(id)?.let { EstadoCarga.Exito(it) } ?: EstadoCarga.Vacio
            } catch (e: ErrorDatos) {
                if (conocido != null) EstadoCarga.Exito(conocido) else EstadoCarga.Error(mensajeDe(e))
            }
            _uiState.update { it.copy(articulo = estado) }
        }
    }

    // ---------- Carrito ----------

    fun agregarAlCarrito(producto: Producto, talla: Int, color: String, cantidad: Int, alTerminar: () -> Unit = {}) =
        usarCarrito {
            when (val r = repo.agregarAlCarrito(producto, talla, color, cantidad)) {
                ResultadoCarrito.Listo -> alTerminar()
                is ResultadoCarrito.SinStock -> avisar(textoSinStock(producto.nombre, talla, r.disponible))
            }
        }

    fun aumentarCantidad(item: CartItem) = usarCarrito {
        val r = repo.aumentarCantidad(item)
        if (r is ResultadoCarrito.SinStock) avisar(textoSinStock(item.nombre, item.talla, r.disponible))
    }

    fun disminuirCantidad(item: CartItem) {
        repo.disminuirCantidad(item)
        actualizarCarrito()
    }

    fun quitarDelCarrito(item: CartItem) {
        repo.quitarDelCarrito(item)
        actualizarCarrito()
    }

    /** Antes de ir a pagar: avisa si algo ya no alcanza; si todo está bien llama a [alTerminar]. */
    fun revisarCarrito(alTerminar: () -> Unit) = usarCarrito {
        val problema = repo.revisarCarrito().firstOrNull()
        if (problema == null) {
            alTerminar()
        } else {
            avisar(textoSinStock(problema.item.nombre, problema.item.talla, problema.disponible))
        }
    }

    fun confirmarPedido(datos: DatosPedido) {
        val pedido = repo.confirmarPedido(datos)
        actualizarCarrito()
        _uiState.update { it.copy(ultimoPedido = pedido) }
    }

    /** Una acción a la vez: ignora toques repetidos mientras se revisa el stock. */
    private fun usarCarrito(accion: suspend () -> Unit) {
        if (_uiState.value.carritoOcupado) return
        _uiState.update { it.copy(carritoOcupado = true) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: ErrorDatos) {
                avisar(mensajeDe(e))
            } finally {
                actualizarCarrito()
                _uiState.update { it.copy(carritoOcupado = false) }
            }
        }
    }

    private fun actualizarCarrito() = _uiState.update {
        it.copy(carrito = repo.obtenerCarrito().toList(), totalCarrito = repo.totalCarrito())
    }

    private fun textoSinStock(nombre: String, talla: Int, disponible: Int) = when (disponible) {
        0 -> "$nombre talla $talla está agotado."
        1 -> "Solo queda 1 pieza de $nombre talla $talla."
        else -> "Solo quedan $disponible piezas de $nombre talla $talla."
    }

    // ---------- Favoritos (optimista) ----------
    // El corazón cambia al instante. Los cambios se guardan uno por uno, en orden. Cuando un producto
    // ya no tiene cambios pendientes, la pantalla queda igual que lo confirmado por Supabase:
    // si el guardado falló, eso regresa el corazón a como estaba.

    private var usuarioId: String? = null
    private val turno = Mutex()
    private var confirmados = listOf<Favorito>()
    private val pendientes = mutableMapOf<String, Int>()

    /** Se llama al iniciar o cerrar sesión. null = sin sesión. */
    fun cambiarUsuario(id: String?) {
        if (id == usuarioId) return
        usuarioId = id
        repo.usarCarritoDe(id)
        actualizarCarrito()
        confirmados = emptyList()
        pendientes.clear()
        _uiState.update { it.copy(favoritos = emptyList(), cargaFavoritos = EstadoCarga.Vacio) }
        if (id != null) cargarFavoritos()
    }

    /** También es la acción del botón Reintentar. */
    fun cargarFavoritos() {
        val dueno = usuarioId ?: return
        _uiState.update { it.copy(cargaFavoritos = EstadoCarga.Cargando) }
        viewModelScope.launch {
            turno.withLock {
                if (usuarioId != dueno) return@withLock
                try {
                    val leidos = repo.obtenerFavoritos()
                    if (usuarioId != dueno) return@withLock
                    confirmados = leidos
                    _uiState.update { estado ->
                        // Respeta los corazones que se tocaron mientras cargaba
                        val enCurso = estado.favoritos.filter { it.id in pendientes }
                        val lista = leidos.filter { it.id !in pendientes } + enCurso
                        estado.copy(
                            favoritos = lista,
                            cargaFavoritos = if (leidos.isEmpty()) EstadoCarga.Vacio else EstadoCarga.Exito(Unit)
                        )
                    }
                } catch (e: ErrorDatos) {
                    if (usuarioId == dueno) {
                        _uiState.update { it.copy(cargaFavoritos = EstadoCarga.Error(mensajeDe(e))) }
                    }
                }
            }
        }
    }

    fun alternarFavorito(producto: Producto, talla: Int?) {
        if (_uiState.value.favoritos.any { it.id == producto.id }) {
            guardarFavorito(producto.id, null)
        } else {
            guardarFavorito(
                producto.id,
                Favorito(producto.id, producto.nombre, talla, producto.precio, producto.imagen)
            )
        }
    }

    fun quitarFavorito(favorito: Favorito) = guardarFavorito(favorito.id, null)

    /** [nuevo] null = quitar. */
    private fun guardarFavorito(id: String, nuevo: Favorito?) {
        val dueno = usuarioId ?: return
        pendientes[id] = (pendientes[id] ?: 0) + 1
        _uiState.update { it.copy(favoritos = it.favoritos.con(id, nuevo)) }

        viewModelScope.launch {
            turno.withLock {
                // Cambió de cuenta mientras esperaba: no guardar en la cuenta de otra persona
                if (usuarioId != dueno) return@withLock
                var error: ErrorDatos? = null
                try {
                    if (nuevo != null) repo.agregarFavorito(nuevo) else repo.quitarFavorito(id)
                } catch (e: ErrorDatos) {
                    error = e
                }
                if (usuarioId != dueno) return@withLock
                if (error == null) confirmados = confirmados.con(id, nuevo)

                val quedan = (pendientes[id] ?: 1) - 1
                if (quedan > 0) {
                    pendientes[id] = quedan
                } else {
                    pendientes.remove(id)
                    val real = confirmados.firstOrNull { it.id == id }
                    _uiState.update { it.copy(favoritos = it.favoritos.con(id, real)) }
                }
                if (error != null) avisar("No se guardó tu favorito. ${mensajeDe(error)}")
            }
        }
    }

    /** La lista con ese favorito puesto (sin moverlo de lugar) o quitado. */
    private fun List<Favorito>.con(id: String, favorito: Favorito?): List<Favorito> = when {
        favorito == null -> filter { it.id != id }
        any { it.id == id } -> map { if (it.id == id) favorito else it }
        else -> this + favorito
    }

    // ---------- Mensajes ----------

    fun limpiarAviso(id: Int) = _uiState.update { if (it.aviso?.id == id) it.copy(aviso = null) else it }

    private fun avisar(texto: String) = _uiState.update { it.copy(aviso = Aviso(++numeroAviso, texto)) }

    private fun mensajeDe(e: ErrorDatos): String = when (e.tipo) {
        TipoErrorDatos.SIN_CONEXION -> "No hay conexión. Revisa tu internet e inténtalo de nuevo."
        TipoErrorDatos.SIN_SESION -> "Tu sesión expiró. Vuelve a iniciar sesión."
        TipoErrorDatos.SIN_PERMISO -> "No tienes permiso para ver esta información."
        TipoErrorDatos.DESCONOCIDO -> "Ocurrió un error. Inténtalo de nuevo."
    }
}
