package com.example.andari.ui.components

import com.example.andari.ui.diseno.formatoPrecio

import com.example.andari.ui.diseno.ImagenesProducto

import com.example.andari.ui.diseno.DisenoProductos

import andari.shared.generated.resources.Res
import andari.shared.generated.resources.btn_corazon
import andari.shared.generated.resources.ic_corazon_rojo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.andari.model.Producto
import com.example.andari.ui.theme.AndariColores
import com.example.andari.ui.theme.Fuentes

// Tamaño de la tarjeta en Figma (px de diseño)
const val ANCHO_TARJETA = 133f
const val ALTO_TARJETA = 151f

/**
 * Tarjeta de producto de los menús (Dama, Caballero, Niño).
 * Las posiciones internas salen de DisenoProductos.menu(producto), convertidas a coordenadas
 * relativas a la tarjeta, así cada producto se ve exactamente como en Figma.
 */
@Composable
fun Lienzo.ProductoCard(
    producto: Producto,
    esFavorito: Boolean,
    onAbrir: () -> Unit,
    onAlternarFavorito: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inter = Fuentes.inter()
    val d = DisenoProductos.menu(producto)
    val x0 = d.tarjetaX
    val y0 = d.tarjetaY
    val forma = RoundedCornerShape(dp(15f))

    var fondo = modifier.size(dp(ANCHO_TARJETA), dp(ALTO_TARJETA)).clip(forma)
    if (d.tarjetaConFondo) fondo = fondo.background(Color.White, forma)

    Box(fondo.clickable { onAbrir() }) {
        ImagenesProducto.menu(producto.id, producto.imagen)?.let { Imagen(it, d.imgX - x0, d.imgY - y0, d.imgW, d.imgH, d.nombre) }
        Texto(
            d.nombre, d.nombreCx - 53f - x0, d.nombreY - y0, 10f, AndariColores.GrisTexto, inter,
            w = 106f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )
        Texto(
            formatoPrecio(producto.precio), d.precioCx - 18f - x0, d.precioY - y0, 10f, Color.Black, inter,
            w = 36f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )
        Imagen(
            if (esFavorito) Res.drawable.ic_corazon_rojo else Res.drawable.btn_corazon,
            d.corazonX - x0, d.corazonY - y0, 29f, 28f,
            "Favorito",
            onClick = onAlternarFavorito
        )
    }
}
