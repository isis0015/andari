package com.example.andari.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.andari.data.ProveedorGoogleAndroid
import com.example.andari.domain.ProveedorGoogle

@Composable
actual fun recordarProveedorGoogle(): ProveedorGoogle {
    // Dentro de setContent { } este contexto es la Activity
    val contexto = LocalContext.current
    return remember(contexto) { ProveedorGoogleAndroid(contexto) }
}
