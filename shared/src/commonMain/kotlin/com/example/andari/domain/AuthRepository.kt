package com.example.andari.domain

import com.example.andari.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato de autenticación (correo y contraseña).
 * Las funciones lanzan [ErrorAuth] cuando algo falla.
 */
interface AuthRepository {

    /** Espera a que se cargue la sesión guardada en el teléfono y devuelve el usuario (o null). */
    suspend fun restaurarSesion(): Usuario?

    suspend fun registrar(nombre: String, correo: String, clave: String): ResultadoRegistro

    suspend fun iniciarSesion(correo: String, clave: String): Usuario

    /**
     * Inicia sesión con la credencial de Google. Si es la primera vez, Supabase crea la cuenta
     * y el trigger de la base le asigna el rol CLIENTE.
     */
    suspend fun iniciarSesionConGoogle(credencial: CredencialGoogle): Usuario

    suspend fun cerrarSesion()

    /** Usuario con sesión, con el nombre y el rol leídos de la tabla usuarios. */
    suspend fun usuarioActual(): Usuario?

    /** Envía el correo de Supabase para cambiar la contraseña. */
    suspend fun enviarCorreoRecuperacion(correo: String)

    /** Cambia la contraseña del usuario con sesión (se usa al volver del enlace de recuperación). */
    suspend fun cambiarClave(nueva: String)

    /** true mientras haya sesión activa (cambia al iniciar, cerrar o expirar la sesión). */
    val sesionActiva: Flow<Boolean>

    /** true cuando la app se abrió desde el enlace "cambiar contraseña" del correo. */
    val modoRecuperacion: StateFlow<Boolean>

    fun terminarRecuperacion()
}

sealed interface ResultadoRegistro {
    /** La cuenta quedó lista y con sesión iniciada. */
    data class ConSesion(val usuario: Usuario) : ResultadoRegistro

    /** Supabase pide confirmar el correo antes de poder iniciar sesión. */
    data object ConfirmarCorreo : ResultadoRegistro
}

enum class TipoErrorAuth {
    CREDENCIALES_INVALIDAS,
    CORREO_NO_CONFIRMADO,
    CORREO_YA_REGISTRADO,
    CLAVE_DEBIL,
    MISMA_CLAVE,
    DEMASIADOS_INTENTOS,
    SIN_CONEXION,
    SESION_EXPIRADA,
    PERFIL_NO_ENCONTRADO,
    /** La persona cerró el selector de cuentas de Google: no es un error, no se muestra mensaje. */
    GOOGLE_CANCELADO,
    /** El teléfono no devolvió ninguna cuenta de Google (no hay cuenta agregada o la configuración no coincide). */
    GOOGLE_SIN_CUENTA,
    /** Esta plataforma todavía no tiene el botón de Google (iPhone). */
    GOOGLE_PROXIMAMENTE,
    GOOGLE_ERROR,
    DESCONOCIDO
}

class ErrorAuth(val tipo: TipoErrorAuth, causa: Throwable? = null) : Exception(tipo.name, causa)

/** Reglas de validación de los formularios de acceso. */
object ValidacionAuth {
    const val MINIMO_CLAVE = 8

    private val formatoCorreo = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun correoValido(correo: String): Boolean = formatoCorreo.matches(correo.trim())

    fun claveValida(clave: String): Boolean = clave.length >= MINIMO_CLAVE
}
