package com.example.andari.presentation

import com.example.andari.domain.AuthRepository
import com.example.andari.domain.ErrorAuth
import com.example.andari.domain.ProveedorGoogle
import com.example.andari.domain.ResultadoRegistro
import com.example.andari.domain.TipoErrorAuth
import com.example.andari.domain.ValidacionAuth
import com.example.andari.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import moe.tlaster.precompose.viewmodel.viewModelScope
import moe.tlaster.precompose.viewmodel.ViewModel as PreComposeViewModel

class AuthViewModel(private val repo: AuthRepository) : PreComposeViewModel() {

    data class EstadoAuth(
        /** true mientras se restaura la sesión guardada al abrir la app. */
        val iniciando: Boolean = true,
        val usuario: Usuario? = null,
        /** true mientras hay una petición en curso (muestra el indicador de carga). */
        val cargando: Boolean = false,
        /** true cuando la petición en curso es la de "Continuar con Google" (carga en ese botón). */
        val cargandoGoogle: Boolean = false,
        val error: String? = null,
        val aviso: String? = null,
        /** true cuando la app se abrió desde el enlace "cambiar contraseña". */
        val modoRecuperacion: Boolean = false
    )

    private val _estado = MutableStateFlow(EstadoAuth())
    val estado: StateFlow<EstadoAuth> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val usuario = try {
                repo.restaurarSesion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            _estado.update { it.copy(iniciando = false, usuario = usuario) }
        }
        // Sesión que cambia por fuera de los botones (expiró, o llegó desde un enlace del correo)
        viewModelScope.launch {
            repo.sesionActiva.collect { activa ->
                if (!activa) {
                    _estado.update { it.copy(usuario = null) }
                } else if (_estado.value.usuario == null && !_estado.value.cargando && !_estado.value.iniciando) {
                    recargarUsuario()
                }
            }
        }
        viewModelScope.launch {
            repo.modoRecuperacion.collect { activo -> _estado.update { it.copy(modoRecuperacion = activo) } }
        }
    }

    fun limpiarMensajes() = _estado.update { it.copy(error = null, aviso = null) }

    fun iniciarSesion(correo: String, clave: String, alTerminar: () -> Unit = {}) {
        val problema = when {
            !ValidacionAuth.correoValido(correo) -> "Escribe un correo válido."
            !ValidacionAuth.claveValida(clave) -> MENSAJE_CLAVE_CORTA
            else -> null
        }
        if (problema != null) return mostrarError(problema)

        ejecutar {
            val usuario = repo.iniciarSesion(correo, clave)
            _estado.update { it.copy(usuario = usuario) }
            alTerminar()
        }
    }

    /**
     * "Continuar con Google": abre el selector de cuentas, manda el token a Supabase y deja la sesión
     * iniciada. Sirve igual para entrar y para crear la cuenta (la primera vez Supabase la crea).
     * Si la persona cierra el selector no se muestra ningún error.
     */
    fun iniciarConGoogle(proveedor: ProveedorGoogle, alTerminar: () -> Unit = {}) {
        ejecutar(conGoogle = true) {
            val credencial = proveedor.obtenerCredencial()
            val usuario = repo.iniciarSesionConGoogle(credencial)
            _estado.update { it.copy(usuario = usuario) }
            alTerminar()
        }
    }

    /** alTerminar recibe true si ya hay sesión, false si falta confirmar el correo. */
    fun registrar(nombre: String, correo: String, clave: String, alTerminar: (conSesion: Boolean) -> Unit) {
        val problema = when {
            nombre.isBlank() -> "Escribe tu nombre."
            !ValidacionAuth.correoValido(correo) -> "Escribe un correo válido."
            !ValidacionAuth.claveValida(clave) -> MENSAJE_CLAVE_CORTA
            else -> null
        }
        if (problema != null) return mostrarError(problema)

        ejecutar {
            when (val resultado = repo.registrar(nombre, correo, clave)) {
                is ResultadoRegistro.ConSesion -> {
                    _estado.update { it.copy(usuario = resultado.usuario) }
                    alTerminar(true)
                }
                ResultadoRegistro.ConfirmarCorreo -> {
                    _estado.update {
                        it.copy(
                            aviso = "Te enviamos un correo a ${correo.trim()} para confirmar tu cuenta. " +
                                "Ábrelo desde este teléfono y luego inicia sesión."
                        )
                    }
                    alTerminar(false)
                }
            }
        }
    }

    fun cerrarSesion(alTerminar: () -> Unit) {
        ejecutar {
            repo.cerrarSesion()
            _estado.update { it.copy(usuario = null) }
            alTerminar()
        }
    }

    fun enviarRecuperacion(correo: String) {
        if (!ValidacionAuth.correoValido(correo)) return mostrarError("Escribe un correo válido.")
        ejecutar {
            repo.enviarCorreoRecuperacion(correo)
            _estado.update {
                it.copy(
                    aviso = "Si hay una cuenta con ese correo, te enviamos un enlace para cambiar tu contraseña. " +
                        "Ábrelo desde este teléfono."
                )
            }
        }
    }

    fun cambiarClave(nueva: String, repetir: String, alTerminar: () -> Unit) {
        val problema = when {
            !ValidacionAuth.claveValida(nueva) -> MENSAJE_CLAVE_CORTA
            nueva != repetir -> "Las contraseñas no coinciden."
            else -> null
        }
        if (problema != null) return mostrarError(problema)

        ejecutar {
            repo.cambiarClave(nueva)
            repo.terminarRecuperacion()
            _estado.update { it.copy(aviso = "Tu contraseña se actualizó.") }
            recargarUsuario()
            alTerminar()
        }
    }

    // ---------- Utilidades ----------

    private suspend fun recargarUsuario() {
        val usuario = try {
            repo.usuarioActual()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        _estado.update { it.copy(usuario = usuario) }
    }

    private fun mostrarError(mensaje: String) = _estado.update { it.copy(error = mensaje, aviso = null) }

    /** Corre una acción con indicador de carga y convierte los errores en mensajes en español. */
    private fun ejecutar(conGoogle: Boolean = false, accion: suspend () -> Unit) {
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, cargandoGoogle = conGoogle, error = null, aviso = null) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ErrorAuth) {
                // Cerrar el selector de Google no es un error: no se muestra nada
                if (e.tipo != TipoErrorAuth.GOOGLE_CANCELADO) mostrarError(mensajeDe(e.tipo))
            } catch (e: Exception) {
                mostrarError(mensajeDe(TipoErrorAuth.DESCONOCIDO))
            } finally {
                _estado.update { it.copy(cargando = false, cargandoGoogle = false) }
            }
        }
    }

    private fun mensajeDe(tipo: TipoErrorAuth): String = when (tipo) {
        TipoErrorAuth.CREDENCIALES_INVALIDAS -> "Correo o contraseña incorrectos."
        TipoErrorAuth.CORREO_NO_CONFIRMADO -> "Confirma tu correo antes de iniciar sesión. Revisa tu bandeja de entrada."
        TipoErrorAuth.CORREO_YA_REGISTRADO -> "Ese correo ya tiene una cuenta. Inicia sesión."
        TipoErrorAuth.CLAVE_DEBIL -> "La contraseña es muy débil. Usa una más segura."
        TipoErrorAuth.MISMA_CLAVE -> "La nueva contraseña debe ser distinta a la anterior."
        TipoErrorAuth.DEMASIADOS_INTENTOS -> "Demasiados intentos. Espera unos minutos e inténtalo de nuevo."
        TipoErrorAuth.SIN_CONEXION -> "No hay conexión. Revisa tu internet e inténtalo de nuevo."
        TipoErrorAuth.SESION_EXPIRADA -> "Tu sesión expiró. Vuelve a iniciar sesión."
        TipoErrorAuth.PERFIL_NO_ENCONTRADO -> "No encontramos tu perfil. Inténtalo de nuevo más tarde."
        TipoErrorAuth.GOOGLE_CANCELADO -> ""
        TipoErrorAuth.GOOGLE_SIN_CUENTA ->
            "No pudimos obtener tu cuenta de Google. Revisa que el teléfono tenga una cuenta de Google agregada."
        TipoErrorAuth.GOOGLE_PROXIMAMENTE -> "Continuar con Google estará disponible próximamente en iPhone."
        TipoErrorAuth.GOOGLE_ERROR -> "No se pudo iniciar sesión con Google. Inténtalo de nuevo."
        TipoErrorAuth.DESCONOCIDO -> "Ocurrió un error. Inténtalo de nuevo."
    }

    private companion object {
        const val MENSAJE_CLAVE_CORTA = "La contraseña debe tener al menos ${ValidacionAuth.MINIMO_CLAVE} caracteres."
    }
}
