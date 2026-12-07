package com.example.andari.data

import com.example.andari.domain.AuthRepository
import com.example.andari.domain.CredencialGoogle
import com.example.andari.domain.ErrorAuth
import com.example.andari.domain.ResultadoRegistro
import com.example.andari.domain.TipoErrorAuth
import com.example.andari.model.Rol
import com.example.andari.model.Usuario
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.exception.AuthWeakPasswordException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class AuthRepoImpl(private val manager: AuthManager) : AuthRepository {

    override suspend fun restaurarSesion(): Usuario? = traducirErrores {
        manager.esperarInicializacion()
        if (manager.haySesion()) usuarioActual() else null
    }

    override suspend fun registrar(nombre: String, correo: String, clave: String): ResultadoRegistro =
        traducirErrores {
            manager.registrar(nombre.trim(), correo.trim(), clave)
            // Con "Confirm email" activo en Supabase no hay sesión hasta confirmar el correo.
            if (manager.haySesion()) {
                ResultadoRegistro.ConSesion(usuarioActual() ?: throw ErrorAuth(TipoErrorAuth.PERFIL_NO_ENCONTRADO))
            } else {
                ResultadoRegistro.ConfirmarCorreo
            }
        }

    override suspend fun iniciarSesion(correo: String, clave: String): Usuario = traducirErrores {
        manager.iniciarSesion(correo.trim(), clave)
        usuarioActual() ?: throw ErrorAuth(TipoErrorAuth.PERFIL_NO_ENCONTRADO)
    }

    override suspend fun iniciarSesionConGoogle(credencial: CredencialGoogle): Usuario = traducirErrores {
        manager.iniciarSesionConGoogle(credencial.idToken, credencial.nonce)
        usuarioActual() ?: throw ErrorAuth(TipoErrorAuth.PERFIL_NO_ENCONTRADO)
    }

    override suspend fun cerrarSesion() = traducirErrores { manager.cerrarSesion() }

    override suspend fun usuarioActual(): Usuario? = traducirErrores {
        val id = manager.idUsuarioActual() ?: return@traducirErrores null
        manager.leerPerfil(id)?.aUsuario()
    }

    override suspend fun enviarCorreoRecuperacion(correo: String) =
        traducirErrores { manager.enviarCorreoRecuperacion(correo.trim()) }

    override suspend fun cambiarClave(nueva: String) = traducirErrores { manager.cambiarClave(nueva) }

    override val sesionActiva: Flow<Boolean> get() = manager.sesionActiva

    override val modoRecuperacion: StateFlow<Boolean> get() = manager.modoRecuperacion

    override fun terminarRecuperacion() = manager.terminarRecuperacion()

    // ---------- Utilidades ----------

    private fun UsuarioDto.aUsuario() = Usuario(
        id = id,
        nombre = nombre,
        correo = correo.orEmpty(),
        rol = Rol.entries.firstOrNull { it.name == rol } ?: Rol.CLIENTE
    )

    private suspend fun <T> traducirErrores(bloque: suspend () -> T): T =
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ErrorAuth) {
            throw e
        } catch (e: Throwable) {
            throw ErrorAuth(tipoDeError(e), e)
        }

    private fun tipoDeError(e: Throwable): TipoErrorAuth = when (e) {
        is AuthWeakPasswordException -> TipoErrorAuth.CLAVE_DEBIL
        is AuthRestException -> when (e.errorCode) {
            AuthErrorCode.InvalidCredentials -> TipoErrorAuth.CREDENCIALES_INVALIDAS
            AuthErrorCode.EmailNotConfirmed -> TipoErrorAuth.CORREO_NO_CONFIRMADO
            AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists -> TipoErrorAuth.CORREO_YA_REGISTRADO
            AuthErrorCode.WeakPassword -> TipoErrorAuth.CLAVE_DEBIL
            AuthErrorCode.SamePassword -> TipoErrorAuth.MISMA_CLAVE
            AuthErrorCode.OverEmailSendRateLimit, AuthErrorCode.OverRequestRateLimit -> TipoErrorAuth.DEMASIADOS_INTENTOS
            AuthErrorCode.SessionNotFound, AuthErrorCode.SessionExpired,
            AuthErrorCode.RefreshTokenNotFound, AuthErrorCode.RefreshTokenAlreadyUsed -> TipoErrorAuth.SESION_EXPIRADA
            else -> TipoErrorAuth.DESCONOCIDO
        }
        is HttpRequestTimeoutException, is HttpRequestException -> TipoErrorAuth.SIN_CONEXION
        else -> TipoErrorAuth.DESCONOCIDO
    }
}
