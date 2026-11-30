package com.example.andari.ui.diseno

import andari.shared.generated.resources.*
import com.example.andari.model.ImagenProducto
import org.jetbrains.compose.resources.DrawableResource

/** Las dos imágenes locales de un producto: la de la tarjeta del menú y la del artículo. */
data class ImagenesLocales(val menu: DrawableResource, val articulo: DrawableResource)

/** Resuelve [ImagenProducto.Recurso] a recursos de la app, por id de producto. */
object ImagenesProducto {

    private val recursos: Map<String, ImagenesLocales> = mapOf(
        "forro" to ImagenesLocales(Res.drawable.menu_forro, Res.drawable.articulo_forro_colores_trenza),
        "bordado" to ImagenesLocales(Res.drawable.menu_bordado, Res.drawable.articulo_bordado_pulsera),
        "tacon" to ImagenesLocales(Res.drawable.menu_tacon, Res.drawable.articulo_tacon_plataforma),
        "esqueleto" to ImagenesLocales(Res.drawable.menu_esqueleto, Res.drawable.articulo_esqueleto),

        "cab_trenzado" to ImagenesLocales(Res.drawable.menu_cab_trenzado, Res.drawable.articulo_cab_trenzado),
        "cab_vinipiel" to ImagenesLocales(Res.drawable.menu_cab_vinipiel, Res.drawable.articulo_cab_vinipiel),
        "cab_cuero" to ImagenesLocales(Res.drawable.menu_cab_cuero, Res.drawable.articulo_cab_cuero),
        "cab_bordado" to ImagenesLocales(Res.drawable.menu_cab_bordado, Res.drawable.articulo_cab_bordado),

        "nino_suela_negra" to ImagenesLocales(Res.drawable.menu_nino_suela_negra, Res.drawable.articulo_nino_suela_negra),
        "nino_trenza" to ImagenesLocales(Res.drawable.menu_nino_trenza, Res.drawable.articulo_nino_trenza),
        "nino_colores" to ImagenesLocales(Res.drawable.menu_nino_colores, Res.drawable.articulo_nino_colores),
        "nino_tonos_cafe" to ImagenesLocales(Res.drawable.menu_nino_tonos_cafe, Res.drawable.articulo_nino_tonos_cafe)
    )

    // TODO: ImagenProducto.Url necesita una librería de carga de imágenes (p. ej. Coil 3); por ahora devuelve null.
    fun menu(imagen: ImagenProducto?): DrawableResource? =
        (imagen as? ImagenProducto.Recurso)?.let { recursos[it.clave]?.menu }

    fun articulo(imagen: ImagenProducto?): DrawableResource? =
        (imagen as? ImagenProducto.Recurso)?.let { recursos[it.clave]?.articulo }
}

/** Precio para mostrar: "$520" si es entero, "$499.50" si tiene centavos. */
fun formatoPrecio(precio: Double): String {
    val centavos = kotlin.math.round(precio * 100).toLong()
    return if (centavos % 100 == 0L) "$" + (centavos / 100)
    else "$" + (centavos / 100) + "." + (centavos % 100).toString().padStart(2, '0')
}
