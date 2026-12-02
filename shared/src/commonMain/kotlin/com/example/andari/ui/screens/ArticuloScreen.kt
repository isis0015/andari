package com.example.andari.ui.screens

import com.example.andari.ui.diseno.formatoPrecio

import com.example.andari.ui.diseno.ImagenesProducto

import com.example.andari.ui.diseno.DisenoProductos

import com.example.andari.model.coloresDe
import com.example.andari.model.stockDe
import com.example.andari.model.stockDeTalla
import com.example.andari.model.tallas

import andari.shared.generated.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.andari.model.Producto
import com.example.andari.ui.components.Caja
import com.example.andari.ui.components.Cargando
import com.example.andari.ui.components.Glifo
import com.example.andari.ui.components.Imagen
import com.example.andari.ui.components.Lienzo
import com.example.andari.ui.components.MarcoFigma
import com.example.andari.ui.components.Texto
import com.example.andari.ui.theme.AndariColores
import com.example.andari.ui.theme.Fuentes


@Composable
fun ArticuloScreen(
    producto: Producto,
    onVolverAlMenu: () -> Unit,   // la flecha de regresar vuelve al menú de donde se llegó
    onAgregar: (producto: Producto, talla: Int, color: String, cantidad: Int) -> Unit = { _, _, _, _ -> },
    onCarrito: () -> Unit = {},
    agregando: Boolean = false
) {
    val raleway = Fuentes.raleway()
    val inter = Fuentes.inter()
    val fa = Fuentes.fontAwesome()
    val d = DisenoProductos.articulo(producto)

    // Lo elegido se conserva si el producto se actualiza (stock o precio nuevos)
    var tallaElegida by remember(producto.id) { mutableStateOf<Int?>(null) }
    var colorElegido by remember(producto.id) { mutableStateOf<String?>(null) }
    var cantidad by remember(producto.id) { mutableStateOf(1) }

    val talla = tallaElegida?.takeIf { it in producto.tallas } ?: DisenoProductos.tallaInicial(producto)
    val colores = if (talla != null) producto.coloresDe(talla) else emptyList()
    val color = colorElegido?.takeIf { it in colores }
        ?: colores.firstOrNull { talla != null && producto.stockDe(talla, it) > 0 }
        ?: colores.firstOrNull()

    MarcoFigma(AndariColores.FondoArticulo, Res.drawable.bg_articulo, 361f, 800f) {


        val bajar = 30f
        Glifo("\uF060", 33.5f, 24f + bajar, 25f, Color.Black, fa, onClick = onVolverAlMenu)
        Imagen(Res.drawable.logo_andari, 63f, 18f + bajar, 225f, 81f, "Andarí")


        ImagenesProducto.articulo(producto.id, producto.imagen)?.let { Imagen(it, d.imgX, d.imgY, d.imgW, d.imgH, producto.nombre) }

        // Título, precio y leyenda
        Texto(
            producto.nombre, 28f, 335f, 30f, AndariColores.TextoOscuro, raleway,
            w = d.tituloAncho, peso = FontWeight.ExtraBold, interlineado = 30f
        )
        Texto(
            formatoPrecio(producto.precio), d.precioCx - 37f, d.precioY, 24f, Color.Black, inter,
            w = 74f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )
        Texto(
            "Artesania Mexicana", d.artesaniaCx - 63f, d.artesaniaY, 12f, AndariColores.GrisTexto, inter,
            w = 126f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )

        // Tallas
        Texto("Talla", 34f, 448f, 24f, AndariColores.TextoOscuro, raleway, w = 70f, peso = FontWeight.Bold, interlineado = 30f)
        // Hasta 4 tallas: posiciones de Figma. Con más, la fila se desliza hacia los lados.
        val posiciones = listOf(104f, 161f, 218f, 273f)
        if (producto.tallas.size <= posiciones.size) {
            producto.tallas.forEachIndexed { i, t ->
                val x = posiciones[i]
                Caja(
                    x, 444f, 42f, 36f,
                    if (t == talla) AndariColores.ChipSeleccionado else Color.White,
                    15f, onClick = { tallaElegida = t }
                )
                Texto(
                    t.toString(), x - 3f, 452f, 20f, colorDeTalla(producto, t), inter,
                    w = 48f, peso = FontWeight.Bold, alinear = TextAlign.Center, onClick = { tallaElegida = t }
                )
            }
        } else {
            Row(
                Modifier.en(104f, 444f, 245f, 36f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(dp(14f))
            ) {
                producto.tallas.forEach { t ->
                    Chip(t.toString(), t == talla, 42f, 36f, 20f, colorDeTalla(producto, t), inter) { tallaElegida = t }
                }
            }
        }

        // Si la talla tiene varios colores se elige uno; si no, va la nota de Figma
        if (colores.size > 1) {
            Row(
                Modifier.en(31f, 485f, 318f, 26f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(dp(8f))
            ) {
                colores.forEach { c ->
                    val hay = talla != null && producto.stockDe(talla, c) > 0
                    Chip(c, c == color, null, 26f, 12f, if (hay) Color.Black else AndariColores.GrisTexto, inter) {
                        colorElegido = c
                    }
                }
            }
        } else {
            Texto(
                "Todas las tallas tienen la medida MX", 36f, 488f, 12f, AndariColores.GrisTexto, inter,
                w = 215f, peso = FontWeight.Bold, alinear = TextAlign.Center
            )
        }

        // Descripción
        Texto(
            producto.descripcion, 31f, 517f, 14f, AndariColores.GrisDescripcion, inter,
            w = 287f, peso = FontWeight.Bold
        )

        // Cantidad
        Texto("Cantidad", 31f, 634f, 20f, AndariColores.TextoOscuro, raleway, w = 108f, peso = FontWeight.ExtraBold, interlineado = 30f)
        Imagen(Res.drawable.ic_menos, 134f, 646f, 18f, 4f, "Menos")
        Caja(124f, 630f, 38f, 34f, Color.Transparent, 0f, onClick = { if (cantidad > 1) cantidad-- })
        Caja(165f, 634f, 39f, 28f, Color.White, 15f)
        Texto(
            cantidad.toString(), 161f, 638f, 16f, Color.Black, inter,
            w = 48f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )
        Imagen(Res.drawable.ic_mas, 217f, 639f, 18f, 18f, "Más")
        Caja(210f, 630f, 32f, 34f, Color.Transparent, 0f, onClick = { cantidad++ })


        // Sin variantes no hay nada que vender
        val sePuedeAgregar = talla != null && color != null && !agregando
        Caja(45f, 702f, 229f, 54f, AndariColores.Cafe, 12f, onClick = {
            if (sePuedeAgregar) onAgregar(producto, talla, color, cantidad)
        })
        if (agregando) {
            Cargando(147.5f, 717f, 24f, Color.White)
        } else {
            Imagen(Res.drawable.ic_bolsa, 73f, 716f, 24f, 26f, "Bolsa")
            Texto(
                if (talla == null) "Agotado" else "Agregar Al Carrito", 120f, 715f, 14f, Color.White, raleway,
                w = 130f, peso = FontWeight.SemiBold, interlineado = 22f
            )
        }

        
        Imagen(Res.drawable.ic_carrito_menu, 288f, 715f, 28f, 28f, "Carrito", onClick = onCarrito)
    }
}

/** Las tallas agotadas se ven en gris. */
private fun colorDeTalla(producto: Producto, talla: Int): Color =
    if (producto.stockDeTalla(talla) > 0) Color.Black else AndariColores.GrisTexto

/** Botoncito de talla o color. [ancho] null = según el texto. */
@Composable
private fun Lienzo.Chip(
    texto: String,
    elegido: Boolean,
    ancho: Float?,
    alto: Float,
    tam: Float,
    colorTexto: Color,
    fuente: FontFamily,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(dp(15f))
    var m = Modifier.height(dp(alto))
    if (ancho != null) m = m.width(dp(ancho))
    m = m.clip(forma)
        .background(if (elegido) AndariColores.ChipSeleccionado else Color.White)
        .clickable { onClick() }
    if (ancho == null) m = m.padding(horizontal = dp(12f))
    Box(m, contentAlignment = Alignment.Center) {
        Text(texto, color = colorTexto, fontSize = sp(tam), fontFamily = fuente, fontWeight = FontWeight.Bold)
    }
}
