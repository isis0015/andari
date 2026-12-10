package com.example.andari

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.andari.data.AlmacenCarritoLocal
import com.example.andari.data.AuthManager
import com.example.andari.data.AuthRepoImpl
import com.example.andari.data.CatalogoManager
import com.example.andari.data.FavoritosManager
import com.example.andari.data.Manager
import com.example.andari.data.PedidosManager
import com.example.andari.data.RepoImpl
import com.example.andari.model.Categoria
import com.example.andari.model.Producto
import com.example.andari.model.Usuario
import com.example.andari.presentation.AuthViewModel
import com.example.andari.presentation.EstadoCarga
import com.example.andari.presentation.ViewModel
import com.example.andari.ui.components.AvisoFlotante
import com.example.andari.ui.components.PantallaCargando
import com.example.andari.ui.components.PantallaMensaje
import com.example.andari.ui.components.recordarProveedorGoogle
import com.example.andari.ui.diseno.DisenoProductos
import com.example.andari.ui.screens.ArticuloScreen
import com.example.andari.ui.screens.CarritoScreen
import com.example.andari.ui.screens.CompraRealizadaScreen
import com.example.andari.ui.screens.CrearCuentaScreen
import com.example.andari.ui.screens.FavoritosScreen
import com.example.andari.ui.screens.InicioScreen
import com.example.andari.ui.screens.LoginScreen
import com.example.andari.ui.screens.MenuCaballeroScreen
import com.example.andari.ui.screens.MenuDamaScreen
import com.example.andari.ui.screens.MenuNinoScreen
import com.example.andari.ui.screens.PedidoScreen
import com.example.andari.ui.screens.PerfilScreen
import com.example.andari.ui.screens.RecuperarScreen
import moe.tlaster.precompose.PreComposeApp
import moe.tlaster.precompose.navigation.NavHost
import moe.tlaster.precompose.navigation.NavOptions
import moe.tlaster.precompose.navigation.Navigator
import moe.tlaster.precompose.navigation.PopUpTo
import moe.tlaster.precompose.navigation.path
import moe.tlaster.precompose.navigation.rememberNavigator
import moe.tlaster.precompose.viewmodel.viewModel

// Uno solo mientras la app está abierta
private val manager by lazy { Manager(AlmacenCarritoLocal(), PedidosManager) }

private const val RUTA_DESPUES_DE_ENTRAR = "/menu_dama"

@Composable
fun App() {
    PreComposeApp {
        val navigator = rememberNavigator()

        val viewModel = viewModel(modelClass = ViewModel::class) {
            ViewModel(RepoImpl(manager, CatalogoManager, FavoritosManager, PedidosManager))
        }
        val uiState by viewModel.uiState.collectAsState()

        val authViewModel = viewModel(modelClass = AuthViewModel::class) {
            AuthViewModel(AuthRepoImpl(AuthManager))
        }
        val auth by authViewModel.estado.collectAsState()
        // Selector de cuentas de Google de la plataforma (en iPhone todavía no está)
        val proveedorGoogle = recordarProveedorGoogle()

        // Los favoritos y el carrito son de quien tiene la sesión
        LaunchedEffect(auth.usuario?.id) { viewModel.cambiarUsuario(auth.usuario?.id) }

        // Al abrir la app: esperar a que se restaure la sesión guardada
        if (auth.iniciando) {
            PantallaCargando()
            return@PreComposeApp
        }

        // Ruta protegida a la que se quería ir antes de pedir el login
        var destinoPendiente by remember { mutableStateOf<String?>(null) }

        fun irProtegido(ruta: String) {
            if (auth.usuario != null) {
                navigator.navigate(ruta)
            } else {
                destinoPendiente = ruta
                authViewModel.limpiarMensajes()
                navigator.navigate("/login")
            }
        }

        // El corazón necesita sesión; después del login regresa al menú donde estaba
        fun alternarFavorito(producto: Producto, menu: String) {
            if (auth.usuario != null) {
                viewModel.alternarFavorito(producto, DisenoProductos.tallaInicial(producto))
            } else {
                irProtegido(menu)
            }
        }

        fun entrar() {
            val destino = destinoPendiente ?: RUTA_DESPUES_DE_ENTRAR
            destinoPendiente = null
            // Quita el login del historial para que "atrás" no regrese a él
            navigator.navigate(destino, NavOptions(popUpTo = PopUpTo("/login", inclusive = true)))
        }

        // Se abrió el enlace "cambiar contraseña" del correo
        LaunchedEffect(auth.modoRecuperacion) {
            if (auth.modoRecuperacion) {
                authViewModel.limpiarMensajes()
                navigator.navigate("/recuperar")
            }
        }

        NavHost(
            navigator = navigator,
            initialRoute = "/inicio"
        ) {
            scene("/inicio") {
                InicioScreen(
                    onComenzar = {
                        if (auth.usuario != null) {
                            navigator.navigate(RUTA_DESPUES_DE_ENTRAR)
                        } else {
                            authViewModel.limpiarMensajes()
                            navigator.navigate("/login")
                        }
                    },
                    onRegistrate = {
                        authViewModel.limpiarMensajes()
                        navigator.navigate("/crear_cuenta")
                    }
                )
            }
            scene("/login") {
                // Con sesión (por el botón Entrar o por el enlace de confirmación del correo) pasa directo
                LaunchedEffect(auth.usuario) {
                    if (auth.usuario != null) entrar()
                }
                LoginScreen(
                    onEntrar = { correo, clave -> authViewModel.iniciarSesion(correo, clave) },
                    onOlvide = {
                        authViewModel.limpiarMensajes()
                        navigator.navigate("/recuperar")
                    },
                    onInicio = { navigator.navigate("/inicio") },
                    cargando = auth.cargando,
                    error = auth.error,
                    aviso = auth.aviso,
                    // Al quedar con sesión, el LaunchedEffect de arriba llama a entrar()
                    onGoogle = { authViewModel.iniciarConGoogle(proveedorGoogle) },
                    cargandoGoogle = auth.cargandoGoogle
                )
            }
            scene("/recuperar") {
                RecuperarScreen(
                    onEnviarCorreo = { correo -> authViewModel.enviarRecuperacion(correo) },
                    onCambiarClave = { nueva, repetir ->
                        authViewModel.cambiarClave(nueva, repetir) {
                            navigator.navigate(
                                RUTA_DESPUES_DE_ENTRAR,
                                NavOptions(popUpTo = PopUpTo("/recuperar", inclusive = true))
                            )
                        }
                    },
                    onRegresar = { navigator.goBack() },
                    onInicio = { navigator.navigate("/inicio") },
                    modoNuevaClave = auth.modoRecuperacion,
                    cargando = auth.cargando,
                    error = auth.error,
                    aviso = auth.aviso
                )
            }
            scene("/crear_cuenta") {
                CrearCuentaScreen(
                    onAtras = { navigator.goBack() },
                    onGuardar = { nombre, correo, clave ->
                        authViewModel.registrar(nombre, correo, clave) { conSesion ->
                            if (conSesion) {
                                navigator.navigate(
                                    RUTA_DESPUES_DE_ENTRAR,
                                    NavOptions(popUpTo = PopUpTo("/crear_cuenta", inclusive = true))
                                )
                            } else {
                                // Falta confirmar el correo: el aviso se muestra en el login
                                navigator.navigate(
                                    "/login",
                                    NavOptions(popUpTo = PopUpTo("/crear_cuenta", inclusive = true))
                                )
                            }
                        }
                    },
                    cargando = auth.cargando,
                    error = auth.error,
                    onGoogle = {
                        authViewModel.iniciarConGoogle(proveedorGoogle) {
                            navigator.navigate(
                                RUTA_DESPUES_DE_ENTRAR,
                                NavOptions(popUpTo = PopUpTo("/crear_cuenta", inclusive = true))
                            )
                        }
                    },
                    cargandoGoogle = auth.cargandoGoogle
                )
            }
            scene("/menu_dama") {
                MenuDamaScreen(
                    estado = uiState.catalogo.getValue(Categoria.DAMA),
                    onReintentar = { viewModel.cargarProductos(Categoria.DAMA) },
                    onArticulo = { id -> navigator.navigate("/articulo/$id") },
                    onCaballero = { navigator.navigate("/menu_caballero") },
                    onNino = { navigator.navigate("/menu_nino") },
                    onPerfil = { irProtegido("/perfil") },
                    onCarrito = { irProtegido("/carrito") },
                    onFavoritos = { irProtegido("/favoritos") },
                    favoritosIds = uiState.favoritos.map { it.id },
                    onToggleFavorito = { producto -> alternarFavorito(producto, "/menu_dama") }
                )
            }
            scene("/menu_caballero") {
                MenuCaballeroScreen(
                    estado = uiState.catalogo.getValue(Categoria.CABALLERO),
                    onReintentar = { viewModel.cargarProductos(Categoria.CABALLERO) },
                    onArticulo = { id -> navigator.navigate("/articulo/$id") },
                    onDama = { navigator.navigate("/menu_dama") },
                    onNino = { navigator.navigate("/menu_nino") },
                    onPerfil = { irProtegido("/perfil") },
                    onCarrito = { irProtegido("/carrito") },
                    onFavoritos = { irProtegido("/favoritos") },
                    favoritosIds = uiState.favoritos.map { it.id },
                    onToggleFavorito = { producto -> alternarFavorito(producto, "/menu_caballero") }
                )
            }
            scene("/menu_nino") {
                MenuNinoScreen(
                    estado = uiState.catalogo.getValue(Categoria.NINO),
                    onReintentar = { viewModel.cargarProductos(Categoria.NINO) },
                    onArticulo = { id -> navigator.navigate("/articulo/$id") },
                    onDama = { navigator.navigate("/menu_dama") },
                    onCaballero = { navigator.navigate("/menu_caballero") },
                    onPerfil = { irProtegido("/perfil") },
                    onCarrito = { irProtegido("/carrito") },
                    onFavoritos = { irProtegido("/favoritos") },
                    favoritosIds = uiState.favoritos.map { it.id },
                    onToggleFavorito = { producto -> alternarFavorito(producto, "/menu_nino") }
                )
            }
            scene("/articulo/{id}") { entrada ->
                val id = entrada.path<String>("id") ?: "forro"
                LaunchedEffect(id) { viewModel.abrirArticulo(id) }
                // Evita mostrar por un instante el producto que se abrió antes
                val articulo = if (uiState.articuloId == id) uiState.articulo else EstadoCarga.Cargando
                when (articulo) {
                    EstadoCarga.Cargando -> PantallaCargando()
                    is EstadoCarga.Error -> PantallaMensaje(
                        articulo.mensaje, "Reintentar", { viewModel.abrirArticulo(id) }, { navigator.goBack() }
                    )
                    EstadoCarga.Vacio -> PantallaMensaje(
                        "Este producto ya no está disponible.", null, {}, { navigator.goBack() }
                    )
                    is EstadoCarga.Exito -> ArticuloScreen(
                        producto = articulo.datos,
                        onVolverAlMenu = { navigator.goBack() },
                        onAgregar = { producto, talla, color, cantidad ->
                            viewModel.agregarAlCarrito(producto, talla, color, cantidad) { irProtegido("/carrito") }
                        },
                        onCarrito = { irProtegido("/carrito") },
                        agregando = uiState.carritoOcupado
                    )
                }
            }
            scene("/carrito") {
                Protegida(auth.usuario, navigator, "/carrito") {
                    CarritoScreen(
                        items = uiState.carrito,
                        onBackClick = { navigator.goBack() },
                        onIncreaseQuantity = { item -> viewModel.aumentarCantidad(item) },
                        onDecreaseQuantity = { item -> viewModel.disminuirCantidad(item) },
                        onRemoveItem = { item -> viewModel.quitarDelCarrito(item) },
                        onCheckoutClick = { viewModel.revisarCarrito { viewModel.limpiarErrorPedido(); irProtegido("/pedido") } },
                        ocupado = uiState.carritoOcupado
                    )
                }
            }
            scene("/pedido") {
                Protegida(auth.usuario, navigator, "/pedido") {
                    PedidoScreen(
                        items = uiState.carrito,
                        total = uiState.totalCarrito,
                        onBackClick = { navigator.goBack() },
                        onAceptar = { datos ->
                            viewModel.confirmarPedido(datos) {
                                // Quita el pedido del historial: "atrás" no regresa al formulario
                                navigator.navigate(
                                    "/compra_realizada",
                                    NavOptions(popUpTo = PopUpTo("/pedido", inclusive = true))
                                )
                            }
                        },
                        confirmando = uiState.confirmando,
                        error = uiState.errorPedido,
                        codigoPostal = uiState.codigoPostal,
                        onCodigoPostal = { cp -> viewModel.buscarCodigoPostal(cp) }
                    )
                }
            }
            scene("/compra_realizada") {
                Protegida(auth.usuario, navigator, "/compra_realizada") {
                    CompraRealizadaScreen(
                        pedido = uiState.ultimoPedido,
                        onSeguirComprando = { navigator.navigate("/menu_dama") }
                    )
                }
            }
            scene("/favoritos") {
                Protegida(auth.usuario, navigator, "/favoritos") {
                    FavoritosScreen(
                        favoritos = uiState.favoritos,
                        onBackClick = { navigator.goBack() },
                        onCarritoClick = { irProtegido("/carrito") },
                        onPerfilClick = { irProtegido("/perfil") },
                        onFavoritoClick = { favorito -> navigator.navigate("/articulo/${favorito.id}") },
                        onRemoveFavorito = { favorito -> viewModel.quitarFavorito(favorito) },
                        carga = uiState.cargaFavoritos,
                        onReintentar = { viewModel.cargarFavoritos() }
                    )
                }
            }
            scene("/perfil") {
                Protegida(auth.usuario, navigator, "/perfil") { usuario ->
                    LaunchedEffect(usuario.id) { viewModel.cargarPedidos() }
                    PerfilScreen(
                        nombreUsuario = usuario.nombre.ifBlank { usuario.correo },
                        pedidos = uiState.pedidos,
                        onReintentar = { viewModel.cargarPedidos() },
                        onBackClick = { navigator.goBack() },
                        onLogoClick = { navigator.navigate("/menu_dama") },
                        onCerrarSesion = {
                            authViewModel.cerrarSesion {
                                // Limpia todo el historial y vuelve al inicio
                                navigator.navigate("/inicio", NavOptions(popUpTo = PopUpTo.First(inclusive = true)))
                            }
                        },
                        cerrandoSesion = auth.cargando,
                        error = auth.error
                    )
                }
            }
        }

        // Mensajes cortos (stock, favoritos) encima de cualquier pantalla
        AvisoFlotante(uiState.aviso) { id -> viewModel.limpiarAviso(id) }
    }
}

/**
 * Muestra [contenido] solo si hay sesión. Si no hay (por ejemplo, se cerró o expiró la sesión
 * estando en la pantalla), manda al login y quita esta ruta del historial.
 */
@Composable
private fun Protegida(
    usuario: Usuario?,
    navigator: Navigator,
    ruta: String,
    contenido: @Composable (Usuario) -> Unit
) {
    if (usuario != null) {
        contenido(usuario)
    } else {
        LaunchedEffect(Unit) {
            navigator.navigate("/login", NavOptions(popUpTo = PopUpTo(ruta, inclusive = true)))
        }
    }
}
