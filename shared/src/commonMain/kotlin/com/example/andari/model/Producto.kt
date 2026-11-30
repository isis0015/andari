package com.example.andari.model

/**
 * Modelo de dominio puro: sin Compose ni recursos de la app.
 * Las coordenadas de Figma viven en ui/diseno/DisenoProductos.kt
 * y las imágenes locales en ui/diseno/ImagenesProducto.kt (por id).
 */
data class Producto(
    val id: String,
    val nombre: String,
    val categoria: Categoria,
    val descripcion: String,
    val precio: Double,
    val imagen: ImagenProducto,
    val activo: Boolean,
    val variantes: List<Variante>
)

data class Variante(
    val color: String,
    val talla: Int,
    val stock: Int
)

sealed interface ImagenProducto {
    /** Imagen incluida en la app; la capa ui la resuelve con un mapa por [clave] (id del producto). */
    data class Recurso(val clave: String) : ImagenProducto

    /** Imagen remota (por ejemplo, Supabase Storage). */
    data class Url(val url: String) : ImagenProducto
}

/** Tallas disponibles, en el orden de las variantes y sin repetir. */
val Producto.tallas: List<Int> get() = variantes.map { it.talla }.distinct()

/** Color de la variante con esa talla (o el primero disponible). */
fun Producto.colorPara(talla: Int): String =
    variantes.firstOrNull { it.talla == talla }?.color ?: variantes.firstOrNull()?.color ?: COLOR_UNICO

const val COLOR_UNICO = "Único"

/** Catálogo local (temporal, hasta conectar Supabase). */
object Catalogo {

    // TODO: color y stock reales vendrán de Supabase; por ahora un color único y stock fijo.
    private fun variantes(vararg tallas: Int): List<Variante> =
        tallas.map { Variante(color = COLOR_UNICO, talla = it, stock = 10) }

    private val descripcionForro =
        "Huarache artesanal elaborado a mano por artesanos mexicanos. Hecho con piel genuina y de alta calidad con una suela comoda y duradera, ideal para el diario. El trensado colorido refleja nuestra tradición."

    val productos: List<Producto> = listOf(
        // ---------- Dama ----------
        Producto(
            id = "forro",
            nombre = "Dama Forro de Colores Trenza",
            categoria = Categoria.DAMA,
            descripcion = descripcionForro,
            precio = 520.0,
            imagen = ImagenProducto.Recurso("forro"),
            activo = true,
            variantes = variantes(23, 24, 25, 26)
        ),
        Producto(
            id = "bordado",
            nombre = "Dama Bordado Pulsera",
            categoria = Categoria.DAMA,
            descripcion = "Huarache artesanal elaborado a mano por artesanos mexicanos. Confeccionado en piel de alta calidad, con bordados florales y trenzado multicolor que resaltan nuestra tradición. Cómodo, duradero e ideal para el diario.",
            precio = 580.0,
            imagen = ImagenProducto.Recurso("bordado"),
            activo = true,
            variantes = variantes(23, 24, 25, 26)
        ),
        Producto(
            id = "tacon",
            nombre = "Dama Tacon Plataforma",
            categoria = Categoria.DAMA,
            descripcion = "Tacon con diseño elegante, elaborada con materiales de calidad y correas ajustables. Su plataforma con acabado trenzado brinda altura y comodidad, ideal para lucir un estilo moderno y sofisticado en cualquier ocasión.",
            precio = 450.0,
            imagen = ImagenProducto.Recurso("tacon"),
            activo = true,
            variantes = variantes(23, 24, 25, 26)
        ),
        Producto(
            id = "esqueleto",
            nombre = "Dama Esqueleto",
            categoria = Categoria.DAMA,
            descripcion = descripcionForro,
            precio = 590.0,
            imagen = ImagenProducto.Recurso("esqueleto"),
            activo = true,
            variantes = variantes(23, 24, 25, 26)
        ),

        // ---------- Caballero ----------
        Producto(
            id = "cab_trenzado",
            nombre = "Huarache Trenzado",
            categoria = Categoria.CABALLERO,
            descripcion = "Huarache color café con diseño trenzado y acabado artesanal que le brinda un estilo único. Ideal para complementar tus outfits casuales con un toque tradicional y elegante.",
            precio = 520.0,
            imagen = ImagenProducto.Recurso("cab_trenzado"),
            activo = true,
            variantes = variantes(25, 26, 27, 28)
        ),
        Producto(
            id = "cab_vinipiel",
            nombre = "Huarache tipo Sandalia Vinipiel",
            categoria = Categoria.CABALLERO,
            descripcion = "Sandalia tipo huarache en color café oscuro, elaborada con tiras de vinipiel entrelazadas. Su diseño moderno y versátil es perfecto para lucir un estilo casual en cualquier ocasión.",
            precio = 580.0,
            imagen = ImagenProducto.Recurso("cab_vinipiel"),
            activo = true,
            variantes = variantes(25, 26, 27, 28)
        ),
        Producto(
            id = "cab_cuero",
            nombre = "Huarache de Cuero",
            categoria = Categoria.CABALLERO,
            descripcion = "Huarache en tono café con diseño de varias tiras y acabado clásico. Una opción práctica y atemporal para quienes buscan un calzado versátil que combine fácilmente con diferentes prendas.",
            precio = 450.0,
            imagen = ImagenProducto.Recurso("cab_cuero"),
            activo = true,
            variantes = variantes(25, 26, 27, 28)
        ),
        Producto(
            id = "cab_bordado",
            nombre = "Huarache Sandalia con Bordado",
            categoria = Categoria.CABALLERO,
            descripcion = "Sandalia tipo huarache en tono beige con detalles bordados que resaltan su diseño artesanal. Ideal para quienes buscan un calzado original, con un toque tradicional y perfecto para los días cálidos.",
            precio = 590.0,
            imagen = ImagenProducto.Recurso("cab_bordado"),
            activo = true,
            variantes = variantes(25, 26, 27, 28)
        ),

        // ---------- Niño ----------
        Producto(
            id = "nino_suela_negra",
            nombre = "Niño Forro Café con Suela Negra",
            categoria = Categoria.NINO,
            descripcion = "Huarache infantil en tonos café con detalles en beige y suela negra. Su diseño de tiras y ajuste con velcro brinda practicidad y un estilo casual, ideal para acompañar a los pequeños en sus actividades diarias.",
            precio = 420.0,
            imagen = ImagenProducto.Recurso("nino_suela_negra"),
            activo = true,
            variantes = variantes(10, 12, 14, 16)
        ),
        Producto(
            id = "nino_trenza",
            nombre = "Unisex Forro Trenza",
            categoria = Categoria.NINO,
            descripcion = "Huarache unisex color café miel con diseño de tiras cruzadas y acabado trenzado. Su estilo moderno y versátil lo convierte en una excelente opción para complementar looks casuales durante los días cálidos.",
            precio = 480.0,
            imagen = ImagenProducto.Recurso("nino_trenza"),
            activo = true,
            variantes = variantes(10, 12, 14, 16)
        ),
        Producto(
            id = "nino_colores",
            nombre = "Unisex Forro de Colores",
            categoria = Categoria.NINO,
            descripcion = "Huarache unisex con una combinación de tonos café, terracota y beige que le da un toque original. Su diseño de varias tiras y hebilla combina comodidad y estilo para el uso diario.",
            precio = 450.0,
            imagen = ImagenProducto.Recurso("nino_colores"),
            activo = true,
            variantes = variantes(10, 12, 14, 16)
        ),
        Producto(
            id = "nino_tonos_cafe",
            nombre = "Unisex Forro en Tonos Café",
            categoria = Categoria.NINO,
            descripcion = "Huarache unisex en diferentes tonalidades de café, con detalles decorativos y hebilla lateral. Su diseño de tiras ofrece un estilo clásico y casual, ideal para quienes buscan un calzado versátil y fácil de combinar.",
            // TODO: en Figma la tarjeta del menú Niño dice $490 y el artículo dice $450.
            //  El modelo tiene un solo precio: se dejó 450 (lo que mostraba el artículo y se cobraba en el carrito).
            //  Confirmar el precio correcto y corregir aquí y en Figma.
            precio = 450.0,
            imagen = ImagenProducto.Recurso("nino_tonos_cafe"),
            activo = true,
            variantes = variantes(10, 12, 14, 16)
        )
    )

    // Atajos por categoría (los usan los previews)
    val dama: List<Producto> get() = productos.filter { it.categoria == Categoria.DAMA }
    val caballero: List<Producto> get() = productos.filter { it.categoria == Categoria.CABALLERO }
    val nino: List<Producto> get() = productos.filter { it.categoria == Categoria.NINO }

    fun buscar(id: String): Producto = productos.first { it.id == id }
}
