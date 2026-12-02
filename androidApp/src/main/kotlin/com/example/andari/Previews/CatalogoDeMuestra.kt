package com.example.andari.Previews

import com.example.andari.model.COLOR_UNICO
import com.example.andari.model.Categoria
import com.example.andari.model.ImagenProducto
import com.example.andari.model.Producto
import com.example.andari.model.Variante

/** Productos de muestra SOLO para los previews. La app lee el catálogo de Supabase. */
object Catalogo {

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

    val dama: List<Producto> get() = productos.filter { it.categoria == Categoria.DAMA }
    val caballero: List<Producto> get() = productos.filter { it.categoria == Categoria.CABALLERO }
    val nino: List<Producto> get() = productos.filter { it.categoria == Categoria.NINO }
}
