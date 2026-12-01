package com.example.andari.data

import com.example.andari.config.Config
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * Único cliente de Supabase de la app (capa data).
 *
 * - URL y clave salen de local.properties a través de Config (nunca escritas en el código).
 * - SUPABASE_ANON_KEY guarda la clave *publishable* (sb_publishable_...). supabase-kt la recibe
 *   en el parámetro `supabaseKey` y la envía en el header `apikey`; cuando hay sesión, las
 *   peticiones llevan además el token del usuario en `Authorization`.
 * - Nunca usar aquí una clave secret / service_role.
 *
 * Se crea la primera vez que se usa (lazy), así la app no se conecta hasta que haga falta.
 */
object SupabaseProvider {

    val cliente: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = Config.SUPABASE_URL,
            supabaseKey = Config.SUPABASE_ANON_KEY
        ) {
            install(Auth) {
                // Los correos de confirmación y de recuperación regresan a la app con andari://auth/...
                // La sesión se guarda en el teléfono y se restaura sola al abrir la app.
                scheme = "andari"
                host = "auth"
            }
            install(Postgrest)
        }
    }
}
