package com.example.andari.model

/** Lo que regresa COPOMEX para un código postal. */
data class InfoCodigoPostal(
    val cp: String,
    val estado: String,
    val municipio: String,
    val ciudad: String,
    val colonias: List<String>
) {
    /** Muchos pueblos no tienen "ciudad" en SEPOMEX; ahí se usa el municipio. */
    val ciudadOMunicipio: String
        get() = ciudad.ifBlank { municipio }
}
