package com.example.andari

import com.example.andari.domain.AuthRepository
import com.example.andari.domain.CredencialGoogle
import com.example.andari.domain.ErrorAuth
import com.example.andari.domain.ProveedorGoogle
import com.example.andari.domain.ResultadoRegistro
import com.example.andari.domain.TipoErrorAuth
import com.example.andari.domain.ValidacionAuth
import com.example.andari.model.Rol
import com.example.andari.model.Usuario
import com.example.andari.presentation.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val ANA = Usuario(id = "u1", nombre = "Ana", correo = "ana@prueba.mx", rol = Rol.CLIENTE)

/** Repositorio falso: sin internet ni Supabase. */
private class AuthRepoFalso : AuthRepository {
    var usuarioGuardado: Usuario? = null
    var errorAlEntrar: TipoErrorAuth? = null
    var registroConSesion = false
    var llamadas = mutableListOf<String>()
    val sesion = MutableStateFlow(false)
    val recuperacion = MutableStateFlow(false)

    override suspend fun restaurarSesion() = usuarioGuardado.also { llamadas += "restaurar" }
    override suspend fun registrar(nombre: String, correo: String, clave: String): ResultadoRegistro {
        llamadas += "registrar"
        errorAlEntrar?.let { throw ErrorAuth(it) }
        return if (registroConSesion) ResultadoRegistro.ConSesion(ANA) else ResultadoRegistro.ConfirmarCorreo
    }
    override suspend fun iniciarSesion(correo: String, clave: String): Usuario {
        llamadas += "entrar"
        errorAlEntrar?.let { throw ErrorAuth(it) }
        return ANA
    }
    override suspend fun iniciarSesionConGoogle(credencial: CredencialGoogle): Usuario {
        llamadas += "google:${credencial.idToken}:${credencial.nonce}"
        errorAlEntrar?.let { throw ErrorAuth(it) }
        return ANA
    }
    override suspend fun cerrarSesion() { llamadas += "salir" }
    override suspend fun usuarioActual() = ANA
    override suspend fun enviarCorreoRecuperacion(correo: String) { llamadas += "recuperar" }
    override suspend fun cambiarClave(nueva: String) {
        llamadas += "cambiarClave"
        errorAlEntrar?.let { throw ErrorAuth(it) }
    }
    override val sesionActiva get() = sesion
    override val modoRecuperacion: StateFlow<Boolean> get() = recuperacion
    override fun terminarRecuperacion() { recuperacion.value = false }
}

/** Selector de cuentas falso: devuelve una credencial o lanza el error indicado. */
private class ProveedorGoogleFalso(private val error: TipoErrorAuth? = null) : ProveedorGoogle {
    var veces = 0
    override suspend fun obtenerCredencial(): CredencialGoogle {
        veces++
        error?.let { throw ErrorAuth(it) }
        return CredencialGoogle(idToken = "token-falso", nonce = "nonce-falso")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @BeforeTest fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun despues() = Dispatchers.resetMain()

    private fun vm(repo: AuthRepoFalso = AuthRepoFalso()) = AuthViewModel(repo)

    // ---------- Validaciones ----------

    @Test fun validacionDeCorreo() {
        assertTrue(ValidacionAuth.correoValido("ana@prueba.mx"))
        assertTrue(ValidacionAuth.correoValido("  ana.p+1@dominio.com.mx "))
        assertFalse(ValidacionAuth.correoValido("ana"))
        assertFalse(ValidacionAuth.correoValido("ana@"))
        assertFalse(ValidacionAuth.correoValido("ana@dominio"))
        assertFalse(ValidacionAuth.correoValido("ana @dominio.com"))
        assertFalse(ValidacionAuth.correoValido(""))
    }

    @Test fun validacionDeClave() {
        assertFalse(ValidacionAuth.claveValida("1234567"))
        assertTrue(ValidacionAuth.claveValida("12345678"))
    }

    @Test fun correoInvalidoNoLlamaASupabase() = runTest {
        val repo = AuthRepoFalso(); val vm = vm(repo)
        vm.iniciarSesion("ana", "12345678")
        assertEquals("Escribe un correo válido.", vm.estado.value.error)
        assertFalse("entrar" in repo.llamadas)
    }

    @Test fun claveCortaMuestraError() = runTest {
        val vm = vm()
        vm.iniciarSesion("ana@prueba.mx", "1234567")
        assertEquals("La contraseña debe tener al menos 8 caracteres.", vm.estado.value.error)
    }

    // ---------- Inicio de sesión ----------

    @Test fun entrarBienGuardaUsuario() = runTest {
        val vm = vm(); var termino = false
        vm.iniciarSesion("ana@prueba.mx", "12345678") { termino = true }
        assertEquals(ANA, vm.estado.value.usuario)
        assertTrue(termino)
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
    }

    @Test fun credencialesInvalidasEnEspanol() = runTest {
        val repo = AuthRepoFalso().apply { errorAlEntrar = TipoErrorAuth.CREDENCIALES_INVALIDAS }
        val vm = vm(repo)
        vm.iniciarSesion("ana@prueba.mx", "12345678")
        assertEquals("Correo o contraseña incorrectos.", vm.estado.value.error)
        assertNull(vm.estado.value.usuario)
        assertFalse(vm.estado.value.cargando)
    }

    @Test fun sinConexionEnEspanol() = runTest {
        val repo = AuthRepoFalso().apply { errorAlEntrar = TipoErrorAuth.SIN_CONEXION }
        val vm = vm(repo)
        vm.iniciarSesion("ana@prueba.mx", "12345678")
        assertEquals("No hay conexión. Revisa tu internet e inténtalo de nuevo.", vm.estado.value.error)
    }

    @Test fun correoNoConfirmadoEnEspanol() = runTest {
        val repo = AuthRepoFalso().apply { errorAlEntrar = TipoErrorAuth.CORREO_NO_CONFIRMADO }
        val vm = vm(repo)
        vm.iniciarSesion("ana@prueba.mx", "12345678")
        assertTrue(vm.estado.value.error!!.startsWith("Confirma tu correo"))
    }

    // ---------- Registro ----------

    @Test fun registroSinNombre() = runTest {
        val vm = vm()
        vm.registrar(" ", "ana@prueba.mx", "12345678") {}
        assertEquals("Escribe tu nombre.", vm.estado.value.error)
    }

    @Test fun registroQuePideConfirmarCorreo() = runTest {
        val vm = vm(); var conSesion: Boolean? = null
        vm.registrar("Ana", "ana@prueba.mx", "12345678") { conSesion = it }
        assertEquals(false, conSesion)
        assertTrue(vm.estado.value.aviso!!.contains("ana@prueba.mx"))
        assertNull(vm.estado.value.usuario)
    }

    @Test fun registroConSesionDirecta() = runTest {
        val repo = AuthRepoFalso().apply { registroConSesion = true }
        val vm = vm(repo); var conSesion: Boolean? = null
        vm.registrar("Ana", "ana@prueba.mx", "12345678") { conSesion = it }
        assertEquals(true, conSesion)
        assertEquals(ANA, vm.estado.value.usuario)
    }

    @Test fun correoYaRegistrado() = runTest {
        val repo = AuthRepoFalso().apply { errorAlEntrar = TipoErrorAuth.CORREO_YA_REGISTRADO }
        val vm = vm(repo)
        vm.registrar("Ana", "ana@prueba.mx", "12345678") {}
        assertEquals("Ese correo ya tiene una cuenta. Inicia sesión.", vm.estado.value.error)
    }

    // ---------- Sesión ----------

    @Test fun restauraSesionGuardada() = runTest {
        val repo = AuthRepoFalso().apply { usuarioGuardado = ANA; sesion.value = true }
        val vm = vm(repo)
        assertFalse(vm.estado.value.iniciando)
        assertEquals(ANA, vm.estado.value.usuario)
    }

    @Test fun sinSesionGuardada() = runTest {
        val vm = vm()
        assertFalse(vm.estado.value.iniciando)
        assertNull(vm.estado.value.usuario)
    }

    @Test fun sesionQueExpiraBorraUsuario() = runTest {
        val repo = AuthRepoFalso().apply { usuarioGuardado = ANA; sesion.value = true }
        val vm = vm(repo)
        repo.sesion.value = false
        assertNull(vm.estado.value.usuario)
    }

    @Test fun sesionQueLlegaPorEnlaceCargaUsuario() = runTest {
        val repo = AuthRepoFalso()
        val vm = vm(repo)
        repo.sesion.value = true          // p. ej. al tocar el enlace de confirmación
        assertEquals(ANA, vm.estado.value.usuario)
    }

    @Test fun cerrarSesion() = runTest {
        val repo = AuthRepoFalso().apply { usuarioGuardado = ANA; sesion.value = true }
        val vm = vm(repo); var termino = false
        vm.cerrarSesion { termino = true }
        assertNull(vm.estado.value.usuario)
        assertTrue(termino)
        assertTrue("salir" in repo.llamadas)
    }

    // ---------- Recuperar contraseña ----------

    @Test fun recuperarConCorreoInvalido() = runTest {
        val repo = AuthRepoFalso(); val vm = vm(repo)
        vm.enviarRecuperacion("ana@")
        assertEquals("Escribe un correo válido.", vm.estado.value.error)
        assertFalse("recuperar" in repo.llamadas)
    }

    @Test fun recuperarEnviaCorreo() = runTest {
        val repo = AuthRepoFalso(); val vm = vm(repo)
        vm.enviarRecuperacion("ana@prueba.mx")
        assertTrue("recuperar" in repo.llamadas)
        assertTrue(vm.estado.value.aviso!!.startsWith("Si hay una cuenta"))
    }

    @Test fun modoRecuperacionDesdeEnlace() = runTest {
        val repo = AuthRepoFalso(); val vm = vm(repo)
        repo.recuperacion.value = true
        assertTrue(vm.estado.value.modoRecuperacion)
    }

    @Test fun nuevaClaveQueNoCoincide() = runTest {
        val vm = vm()
        vm.cambiarClave("12345678", "12345679") {}
        assertEquals("Las contraseñas no coinciden.", vm.estado.value.error)
    }

    @Test fun nuevaClaveIgualALaAnterior() = runTest {
        val repo = AuthRepoFalso().apply { errorAlEntrar = TipoErrorAuth.MISMA_CLAVE }
        val vm = vm(repo)
        vm.cambiarClave("12345678", "12345678") {}
        assertEquals("La nueva contraseña debe ser distinta a la anterior.", vm.estado.value.error)
    }

    @Test fun nuevaClaveCambiadaSaleDeModoRecuperacion() = runTest {
        val repo = AuthRepoFalso().apply { recuperacion.value = true }
        val vm = vm(repo); var termino = false
        vm.cambiarClave("12345678", "12345678") { termino = true }
        assertTrue(termino)
        assertFalse(vm.estado.value.modoRecuperacion)
        assertEquals("Tu contraseña se actualizó.", vm.estado.value.aviso)
    }

    // ---------- Continuar con Google ----------

    @Test fun googleBienGuardaUsuarioYEnviaTokenYNonce() = runTest {
        val repo = AuthRepoFalso(); val vm = vm(repo); val proveedor = ProveedorGoogleFalso()
        var termino = false
        vm.iniciarConGoogle(proveedor) { termino = true }
        assertEquals(ANA, vm.estado.value.usuario)
        assertTrue(termino)
        assertTrue("google:token-falso:nonce-falso" in repo.llamadas)
        assertFalse(vm.estado.value.cargando)
        assertFalse(vm.estado.value.cargandoGoogle)
        assertNull(vm.estado.value.error)
    }

    @Test fun googleCanceladoNoMuestraError() = runTest {
        val repo = AuthRepoFalso(); val vm = vm(repo)
        var termino = false
        vm.iniciarConGoogle(ProveedorGoogleFalso(TipoErrorAuth.GOOGLE_CANCELADO)) { termino = true }
        assertNull(vm.estado.value.error)
        assertNull(vm.estado.value.usuario)
        assertFalse(termino)
        assertFalse(vm.estado.value.cargando)
        assertFalse(vm.estado.value.cargandoGoogle)
        // Si la persona cierra el selector no se llega a llamar a Supabase
        assertTrue(repo.llamadas.none { it.startsWith("google") })
    }

    @Test fun googleSinCuentaEnEspanol() = runTest {
        val vm = vm()
        vm.iniciarConGoogle(ProveedorGoogleFalso(TipoErrorAuth.GOOGLE_SIN_CUENTA))
        assertTrue(vm.estado.value.error!!.startsWith("No pudimos obtener tu cuenta de Google"))
        assertNull(vm.estado.value.usuario)
    }

    @Test fun googleProximamenteEnIphone() = runTest {
        val vm = vm()
        vm.iniciarConGoogle(ProveedorGoogleFalso(TipoErrorAuth.GOOGLE_PROXIMAMENTE))
        assertEquals("Continuar con Google estará disponible próximamente en iPhone.", vm.estado.value.error)
    }

    @Test fun googleFallaAlValidarEnSupabase() = runTest {
        val repo = AuthRepoFalso().apply { errorAlEntrar = TipoErrorAuth.SIN_CONEXION }
        val vm = vm(repo)
        vm.iniciarConGoogle(ProveedorGoogleFalso())
        assertEquals("No hay conexión. Revisa tu internet e inténtalo de nuevo.", vm.estado.value.error)
        assertNull(vm.estado.value.usuario)
        assertFalse(vm.estado.value.cargandoGoogle)
    }
}
