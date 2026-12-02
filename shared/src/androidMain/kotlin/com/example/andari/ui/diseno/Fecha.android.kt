package com.example.andari.ui.diseno

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Instant

actual fun formatoFecha(fecha: Instant): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).format(Date(fecha.toEpochMilliseconds()))
