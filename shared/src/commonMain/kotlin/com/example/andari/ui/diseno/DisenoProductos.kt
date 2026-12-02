package com.example.andari.ui.diseno

import com.example.andari.model.Producto
import com.example.andari.model.stockDeTalla
import com.example.andari.model.tallas

/**
 * Coordenadas de Figma (px de diseño) de cada producto en la tarjeta del menú.
 * [nombre] es el texto que muestra la tarjeta.
 */
data class DisenoMenu(
    val nombre: String,
    val tarjetaX: Float, val tarjetaY: Float, val tarjetaConFondo: Boolean,
    val imgX: Float, val imgY: Float, val imgW: Float, val imgH: Float,
    val nombreCx: Float, val nombreY: Float,
    val precioCx: Float, val precioY: Float,
    val corazonX: Float, val corazonY: Float
)

/**
 * Coordenadas de Figma de cada producto en la pantalla de artículo.
 * [tallaInicial] es la talla que aparece seleccionada en Figma.
 */
data class DisenoArticulo(
    val tallaInicial: Int,
    val imgX: Float, val imgY: Float, val imgW: Float, val imgH: Float,
    val tituloAncho: Float,
    val precioCx: Float, val precioY: Float,
    val artesaniaCx: Float, val artesaniaY: Float
)

/** Diseño de Figma indexado por id de producto. Productos nuevos usan un diseño por defecto. */
object DisenoProductos {

    private val menus: Map<String, DisenoMenu> = mapOf(
        "forro" to DisenoMenu("Dama Forro Colores Trenza", 42f, 325f, true, 69f, 335f, 87f, 67f, 109f, 400f, 69f, 444f, 135f, 435f),
        "bordado" to DisenoMenu("Dama Bordado Pulsera", 186f, 325f, true, 211f, 343f, 90f, 46f, 248f, 403f, 222f, 444f, 279f, 435f),
        "tacon" to DisenoMenu("Dama tacón plataforma", 42f, 490f, true, 72f, 496f, 74f, 79f, 109f, 579f, 69f, 610f, 139f, 601f),
        "esqueleto" to DisenoMenu("Dama Esqueleto", 186f, 490f, false, 213f, 510f, 88f, 64f, 248f, 579f, 217f, 611f, 279f, 602f),

        "cab_trenzado" to DisenoMenu("Huarache Trenzado", 42f, 325f, true, 75f, 330f, 74f, 57f, 109f, 400f, 69f, 444f, 135f, 435f),
        "cab_vinipiel" to DisenoMenu("Huarache tipo Sandalia Vinipiel", 186f, 325f, true, 210f, 321f, 91f, 91f, 248f, 403f, 222f, 444f, 279f, 435f),
        "cab_cuero" to DisenoMenu("Huarache de Cuero", 42f, 490f, true, 63f, 479f, 96f, 96f, 109f, 579f, 69f, 610f, 139f, 601f),
        "cab_bordado" to DisenoMenu("Huarache Sandalia con Bordado", 186f, 490f, false, 216f, 523f, 75f, 48f, 248f, 579f, 217f, 611f, 279f, 602f),

        "nino_suela_negra" to DisenoMenu("Niño Forro Café con Suela Negra", 42f, 325f, true, 75f, 332f, 74f, 74f, 109f, 400f, 69f, 444f, 135f, 435f),
        "nino_trenza" to DisenoMenu("Unisex Forro Trenza", 186f, 325f, true, 215f, 325f, 82f, 82f, 248f, 403f, 222f, 444f, 279f, 435f),
        "nino_colores" to DisenoMenu("Unisex Forro de Colores", 42f, 490f, true, 76f, 513f, 70f, 53f, 109f, 579f, 69f, 610f, 139f, 601f),
        "nino_tonos_cafe" to DisenoMenu("Unisex Forro en Tonos Café", 186f, 490f, false, 213f, 510f, 88f, 64f, 248f, 579f, 217f, 611f, 279f, 602f)
    )

    private val articulos: Map<String, DisenoArticulo> = mapOf(
        "forro" to DisenoArticulo(24, 63f, 116f, 268f, 167f, 189f, 267f, 348f, 261f, 383f),
        "bordado" to DisenoArticulo(24, 60f, 143f, 245f, 141f, 221f, 286f, 374f, 276f, 400f),
        "tacon" to DisenoArticulo(25, 81f, 111f, 203f, 181f, 189f, 292f, 336f, 297f, 368f),
        "esqueleto" to DisenoArticulo(24, 50f, 117f, 268f, 168f, 189f, 267f, 348f, 261f, 383f),

        "cab_trenzado" to DisenoArticulo(26, 71f, 126f, 219f, 168f, 221f, 286f, 374f, 276f, 400f),
        "cab_vinipiel" to DisenoArticulo(26, 45f, 75f, 262f, 262f, 221f, 286f, 374f, 276f, 400f),
        "cab_cuero" to DisenoArticulo(26, 51f, 37f, 262f, 262f, 221f, 286f, 374f, 276f, 400f),
        "cab_bordado" to DisenoArticulo(26, 59f, 131f, 242f, 152f, 221f, 286f, 374f, 276f, 400f),

        "nino_suela_negra" to DisenoArticulo(12, 80f, 117f, 208f, 208f, 221f, 286f, 374f, 276f, 400f),
        "nino_trenza" to DisenoArticulo(12, 63f, 104f, 227f, 227f, 221f, 286f, 374f, 276f, 400f),
        "nino_colores" to DisenoArticulo(12, 69f, 145f, 193f, 144f, 221f, 286f, 374f, 276f, 400f),
        "nino_tonos_cafe" to DisenoArticulo(12, 55f, 130f, 223f, 175f, 221f, 286f, 374f, 276f, 400f)
    )

    // En Figma estas dos tarjetas usan un texto distinto al nombre del artículo.
    // Se buscan por nombre: si el vendedor cambia el nombre, se muestra el nuevo.
    private val nombresCortos: Map<String, String> = mapOf(
        "Dama Forro de Colores Trenza" to "Dama Forro Colores Trenza",
        "Dama Tacon Plataforma" to "Dama tacón plataforma"
    )

    fun menu(producto: Producto): DisenoMenu {
        val diseno = menus[producto.id]
            ?: DisenoMenu("", 42f, 325f, true, 69f, 335f, 87f, 67f, 109f, 400f, 69f, 444f, 135f, 435f)
        return diseno.copy(nombre = nombresCortos[producto.nombre] ?: producto.nombre)
    }

    /** Mismo orden que Figma; los productos nuevos van al final, por nombre. */
    fun enOrden(productos: List<Producto>): List<Producto> {
        val lugares = menus.keys.withIndex().associate { (lugar, id) -> id to lugar }
        return productos.sortedWith(compareBy({ lugares[it.id] ?: Int.MAX_VALUE }, { it.nombre }))
    }

    /** Talla seleccionada en Figma; si ya no existe, la primera con piezas (o la primera). */
    fun tallaInicial(producto: Producto): Int? {
        val deFigma = articulos[producto.id]?.tallaInicial
        return producto.tallas.firstOrNull { it == deFigma }
            ?: producto.tallas.firstOrNull { producto.stockDeTalla(it) > 0 }
            ?: producto.tallas.firstOrNull()
    }

    fun articulo(producto: Producto): DisenoArticulo = articulos[producto.id]
        ?: DisenoArticulo(producto.tallas.firstOrNull() ?: 0, 63f, 116f, 268f, 167f, 189f, 267f, 348f, 261f, 383f)
}
