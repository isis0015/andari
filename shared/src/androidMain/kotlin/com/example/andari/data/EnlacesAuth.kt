package com.example.andari.data

import android.content.Intent
import io.github.jan.supabase.auth.handleDeeplinks

/**
 * Procesa los enlaces andari://auth/... que llegan desde los correos de Supabase.
 * - andari://auth/confirmar  -> confirma la cuenta e inicia sesión.
 * - andari://auth/recuperar  -> inicia sesión temporal y activa el modo "nueva contraseña".
 * Se llama desde MainActivity (onCreate y onNewIntent).
 */
fun procesarEnlaceAuth(intent: Intent?) {
    val uri = intent?.data ?: return
    if (uri.scheme != "andari" || uri.host != "auth") return

    val esRecuperacion = uri.path?.startsWith("/recuperar") == true ||
        uri.encodedFragment?.contains("type=recovery") == true
    if (esRecuperacion) AuthManager.marcarRecuperacion()

    SupabaseProvider.cliente.handleDeeplinks(intent)
}
