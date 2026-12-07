package com.example.andari.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Fila de la tabla public.usuarios. */
@Serializable
data class UsuarioDto(
    val id: String,
    val nombre: String = "",
    val correo: String? = null,
    val rol: String = "CLIENTE"
)

/**
 * Acceso directo a Supabase Auth y a la tabla usuarios.
 * No traduce errores: eso lo hace AuthRepoImpl.
 */
object AuthManager {

    // Enlaces a los que regresan los correos de Supabase (deben estar en
    // Authentication -> URL Configuration -> Redirect URLs del proyecto).
    const val ENLACE_CONFIRMAR = "andari://auth/confirmar"
    const val ENLACE_RECUPERAR = "andari://auth/recuperar"

    private val auth get() = SupabaseProvider.cliente.auth

    private val _modoRecuperacion = MutableStateFlow(false)
    val modoRecuperacion: StateFlow<Boolean> = _modoRecuperacion.asStateFlow()

    fun marcarRecuperacion() {
        _modoRecuperacion.value = true
    }

    fun terminarRecuperacion() {
        _modoRecuperacion.value = false
    }

    /** Ignora el estado "Initializing" (mientras carga la sesión guardada no es un cierre de sesión). */
    val sesionActiva: Flow<Boolean>
        get() = auth.sessionStatus
            .filter { it !is SessionStatus.Initializing }
            .map { it is SessionStatus.Authenticated }
            .distinctUntilChanged()

    suspend fun esperarInicializacion() = auth.awaitInitialization()

    fun idUsuarioActual(): String? = auth.currentUserOrNull()?.id

    fun haySesion(): Boolean = auth.currentSessionOrNull() != null

    /** El nombre viaja como full_name; el trigger de la base lo copia a usuarios.nombre. */
    suspend fun registrar(nombre: String, correo: String, clave: String) {
        auth.signUpWith(Email, redirectUrl = ENLACE_CONFIRMAR) {
            email = correo
            password = clave
            data = buildJsonObject { put("full_name", nombre) }
        }
    }

    suspend fun iniciarSesion(correo: String, clave: String) {
        auth.signInWith(Email) {
            email = correo
            password = clave
        }
    }

    /**
     * [nonce] es el valor SIN hash: a Google se le mandó su SHA-256 y Supabase lo vuelve a calcular
     * para compararlo con el que viene dentro del token.
     */
    suspend fun iniciarSesionConGoogle(idToken: String, nonce: String) {
        auth.signInWith(IDToken) {
            this.idToken = idToken
            this.provider = Google
            this.nonce = nonce
        }
    }

    suspend fun cerrarSesion() = auth.signOut()

    suspend fun leerPerfil(id: String): UsuarioDto? =
        SupabaseProvider.cliente.from("usuarios")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull<UsuarioDto>()

    suspend fun enviarCorreoRecuperacion(correo: String) =
        auth.resetPasswordForEmail(correo, redirectUrl = ENLACE_RECUPERAR)

    suspend fun cambiarClave(nueva: String) {
        auth.updateUser { password = nueva }
    }
}
