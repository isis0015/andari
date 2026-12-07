package com.example.andari.ui.components

import androidx.compose.runtime.Composable
import com.example.andari.domain.ProveedorGoogle

/**
 * Devuelve el [ProveedorGoogle] de la plataforma. Se llama una vez en App.kt y se le pasa
 * al AuthViewModel cuando se toca "Continuar con Google".
 * - Android: abre el selector de cuentas de Google (Credential Manager).
 * - iOS: todavía no está; avisa "Próximamente".
 */
@Composable
expect fun recordarProveedorGoogle(): ProveedorGoogle
