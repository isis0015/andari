package com.example.andari.ui.screens

import com.example.andari.ui.diseno.DisenoProductos

import andari.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.andari.model.Categoria
import com.example.andari.model.Producto
import com.example.andari.presentation.EstadoCarga
import com.example.andari.ui.components.ANCHO_TARJETA
import com.example.andari.ui.components.Caja
import com.example.andari.ui.components.Campo
import com.example.andari.ui.components.Cargando
import com.example.andari.ui.components.Imagen
import com.example.andari.ui.components.MarcoFigma
import com.example.andari.ui.components.ProductoCard
import com.example.andari.ui.components.Texto
import com.example.andari.ui.theme.AndariColores
import com.example.andari.ui.theme.Fuentes

// Zona con scroll de la grilla (px de diseño): debajo de las pestañas y arriba de la barra inferior
private const val ZONA_GRILLA_Y = 305f
private const val ZONA_GRILLA_ALTO = 680f - ZONA_GRILLA_Y


@Composable
fun MenuDamaScreen(
    estado: EstadoCarga<List<Producto>>,
    onReintentar: () -> Unit,
    onArticulo: (String) -> Unit,
    onCaballero: () -> Unit,
    onNino: () -> Unit,
    onPerfil: () -> Unit = {},
    onCarrito: () -> Unit = {},
    onFavoritos: () -> Unit = {},
    favoritosIds: List<String>,
    onToggleFavorito: (Producto) -> Unit
) {
    MenuCatalogo(
        seleccion = Categoria.DAMA,
        estado = estado,
        onReintentar = onReintentar,
        onArticulo = onArticulo,
        onDama = {},
        onCaballero = onCaballero,
        onNino = onNino,
        onCasita = {},
        onPerfil = onPerfil,
        onCarrito = onCarrito,
        onFavoritos = onFavoritos,
        favoritosIds = favoritosIds,
        onToggleFavorito = onToggleFavorito
    )
}


@Composable
fun MenuCaballeroScreen(
    estado: EstadoCarga<List<Producto>>,
    onReintentar: () -> Unit,
    onArticulo: (String) -> Unit,
    onDama: () -> Unit,
    onNino: () -> Unit,
    onPerfil: () -> Unit = {},
    onCarrito: () -> Unit = {},
    onFavoritos: () -> Unit = {},
    favoritosIds: List<String>,
    onToggleFavorito: (Producto) -> Unit
) {
    MenuCatalogo(
        seleccion = Categoria.CABALLERO,
        estado = estado,
        onReintentar = onReintentar,
        onArticulo = onArticulo,
        onDama = onDama,
        onCaballero = {},
        onNino = onNino,
        onCasita = onDama,
        onPerfil = onPerfil,
        onCarrito = onCarrito,
        onFavoritos = onFavoritos,
        favoritosIds = favoritosIds,
        onToggleFavorito = onToggleFavorito
    )
}


@Composable
fun MenuNinoScreen(
    estado: EstadoCarga<List<Producto>>,
    onReintentar: () -> Unit,
    onArticulo: (String) -> Unit,
    onDama: () -> Unit,
    onCaballero: () -> Unit,
    onPerfil: () -> Unit = {},
    onCarrito: () -> Unit = {},
    onFavoritos: () -> Unit = {},
    favoritosIds: List<String>,
    onToggleFavorito: (Producto) -> Unit
) {
    MenuCatalogo(
        seleccion = Categoria.NINO,
        estado = estado,
        onReintentar = onReintentar,
        onArticulo = onArticulo,
        onDama = onDama,
        onCaballero = onCaballero,
        onNino = {},
        onCasita = onDama,
        onPerfil = onPerfil,
        onCarrito = onCarrito,
        onFavoritos = onFavoritos,
        favoritosIds = favoritosIds,
        onToggleFavorito = onToggleFavorito
    )
}


@Composable
private fun MenuCatalogo(
    seleccion: Categoria,
    estado: EstadoCarga<List<Producto>>,
    onReintentar: () -> Unit,
    onArticulo: (String) -> Unit,
    onDama: () -> Unit,
    onCaballero: () -> Unit,
    onNino: () -> Unit,
    onCasita: () -> Unit,
    onPerfil: () -> Unit,
    onCarrito: () -> Unit,
    onFavoritos: () -> Unit,
    favoritosIds: List<String>,
    onToggleFavorito: (Producto) -> Unit
) {
    val inter = Fuentes.inter()
    val nunito = Fuentes.nunito()
    val fa = Fuentes.fontAwesome()
    val esDama = seleccion == Categoria.DAMA
    val esCaballero = seleccion == Categoria.CABALLERO
    val esNino = seleccion == Categoria.NINO
    val fondo = if (esNino) Res.drawable.bg_menu_nino else Res.drawable.bg_menu

    // Texto de búsqueda: estado de la pantalla (sobrevive al ir a un artículo y regresar)
    var busqueda by rememberSaveable { mutableStateOf("") }
    val texto = busqueda.trim()
    val productos = if (estado is EstadoCarga.Exito) DisenoProductos.enOrden(estado.datos) else emptyList()
    val productosFiltrados = if (texto.isEmpty()) productos else productos.filter {
        DisenoProductos.menu(it).nombre.contains(texto, ignoreCase = true) || it.nombre.contains(texto, ignoreCase = true)
    }

    MarcoFigma(Color.White, fondo, 361f, 800f) {


        val bajar = 30f
        Imagen(Res.drawable.logo_andari, 63f, 18f + bajar, 225f, 81f, "Andarí")

        // Buscador
        Caja(55f, 155f, 251f, 43f, AndariColores.CampoBusqueda, 30f)
        Campo(
            valor = busqueda,
            onCambio = { busqueda = it },
            sugerencia = "Buscar",
            x = 69f, y = 167f, w = 189f, h = 22f,
            tam = 16f,
            colorSugerencia = AndariColores.NaranjaBuscar,
            colorTexto = Color.Black,
            fuente = inter,
            peso = FontWeight.Bold
        )
        Texto("\uF002", 264f, 167f, 16f, AndariColores.NaranjaLupa, fa)

        Texto(
            "¡Conoce un poco ", 49f, 210f, 14f, AndariColores.GrisDescripcion, inter,
            w = 270f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )
        Texto(
            "de nuestro catálogo!", 49f, 227f, 14f, AndariColores.GrisDescripcion, inter,
            w = 270f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )


        when (seleccion) {
            Categoria.DAMA -> Caja(64f, 263f, 58f, 34f, AndariColores.Negro, 10f)
            Categoria.CABALLERO -> Caja(137f, 264f, 88f, 34f, AndariColores.Negro, 10f)
            Categoria.NINO -> Caja(230f, 269f, 67f, 26f, AndariColores.Negro, 10f)
        }
        Texto(
            "Dama", 64f, 269f, 18f, if (esDama) AndariColores.BlancoSuave else Color.Black, nunito,
            w = 58f, peso = FontWeight.Black, alinear = TextAlign.Center, onClick = onDama
        )
        Texto(
            "Caballero", 132f, 268f, 18f, if (esCaballero) AndariColores.BlancoSuave else Color.Black, nunito,
            w = 98f, peso = FontWeight.Black, alinear = TextAlign.Center, onClick = onCaballero
        )
        Texto(
            "Niño", 236f, 270f, 18f, if (esNino) AndariColores.BlancoSuave else Color.Black, nunito,
            w = 57f, peso = FontWeight.Black, alinear = TextAlign.Center, onClick = onNino
        )


        // Grilla de productos con scroll. Ocupa la zona entre las pestañas (y≈297) y la
        // barra inferior (y=691); el primer renglón queda en y=325 como en Figma.
        // Separación de Figma: 11 px entre columnas y 14 px entre renglones.
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.en(42f, ZONA_GRILLA_Y, 2 * ANCHO_TARJETA + 11f, ZONA_GRILLA_ALTO),
            contentPadding = PaddingValues(top = dp(325f - ZONA_GRILLA_Y), bottom = dp(10f)),
            horizontalArrangement = Arrangement.spacedBy(dp(11f)),
            verticalArrangement = Arrangement.spacedBy(dp(14f))
        ) {
            items(productosFiltrados, key = { it.id }) { p ->
                ProductoCard(
                    producto = p,
                    esFavorito = p.id in favoritosIds,
                    onAbrir = { onArticulo(p.id) },
                    onAlternarFavorito = { onToggleFavorito(p) }
                )
            }
        }

        // Cargando / Error / Vacío / sin resultados, al centro de la zona de la grilla
        val centroY = ZONA_GRILLA_Y + ZONA_GRILLA_ALTO / 2f
        val mensaje = when (estado) {
            EstadoCarga.Cargando -> null
            is EstadoCarga.Error -> estado.mensaje
            EstadoCarga.Vacio -> "Aún no hay productos en esta sección"
            is EstadoCarga.Exito -> if (productosFiltrados.isEmpty()) "No encontramos productos" else null
        }
        if (estado is EstadoCarga.Cargando) {
            Cargando(162.5f, centroY - 18f, 36f, AndariColores.Cafe)
        }
        if (mensaje != null) {
            Texto(
                mensaje, 42f, centroY - 10f, 14f,
                AndariColores.GrisDescripcion, inter,
                w = 2 * ANCHO_TARJETA + 11f, peso = FontWeight.Bold, alinear = TextAlign.Center
            )
        }
        if (estado is EstadoCarga.Error) {
            Caja(115.5f, centroY + 42f, 130f, 40f, AndariColores.DoradoClaro, 10f, onClick = onReintentar)
            Texto(
                "Reintentar", 115.5f, centroY + 52f, 14f, Color.Black, inter,
                w = 130f, peso = FontWeight.Bold, alinear = TextAlign.Center, onClick = onReintentar
            )
        }

        // Barra inferior (fija)

        Imagen(Res.drawable.ic_home_menu, 85f, 691f, 26f, 26f, "Inicio", onClick = onCasita)
        Imagen(Res.drawable.ic_corazon_menu, 142f, 694f, 22f, 20f, "Favoritos", onClick = onFavoritos)
        Imagen(Res.drawable.ic_carrito_menu, 195f, 691f, 26f, 26f, "Carrito", onClick = onCarrito)
        Imagen(Res.drawable.ic_perfil_menu, 253f, 691f, 20f, 26f, "Perfil", onClick = onPerfil)
    }
}