package com.example.andari.domain

/**
 * Lo que entrega Google al elegir una cuenta.
 *
 * @property idToken token de identidad de Google, que Supabase valida.
 * @property nonce valor aleatorio *sin* hash. Google recibió su SHA-256; Supabase recibe este valor
 *   y vuelve a calcular el hash para comprobar que el token es de esta petición.
 */
class CredencialGoogle(val idToken: String, val nonce: String)

/**
 * Abre el selector de cuentas de Google del sistema y devuelve la credencial.
 * La implementación depende de la plataforma (Android: Credential Manager; iOS: todavía no).
 *
 * Lanza [ErrorAuth] con un tipo GOOGLE_* cuando no se obtiene la credencial.
 */
interface ProveedorGoogle {
    suspend fun obtenerCredencial(): CredencialGoogle
}
