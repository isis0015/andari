package com.example.andari.data

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.andari.config.Config
import com.example.andari.domain.CredencialGoogle
import com.example.andari.domain.ErrorAuth
import com.example.andari.domain.ProveedorGoogle
import com.example.andari.domain.TipoErrorAuth
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Login con Google en Android usando Credential Manager.
 *
 * - [contexto] debe ser la Activity (el selector de cuentas se dibuja encima de ella).
 * - El "serverClientId" es el ID de cliente **Web** (GOOGLE_WEB_CLIENT_ID de local.properties),
 *   no el del cliente Android. El cliente Android solo sirve para que Google compruebe
 *   el paquete y el SHA-1 de la app.
 * - Nonce: a Google se le manda el SHA-256 (hex) de un valor aleatorio y a Supabase el valor sin hash.
 */
class ProveedorGoogleAndroid(private val contexto: Context) : ProveedorGoogle {

    override suspend fun obtenerCredencial(): CredencialGoogle {
        val nonce = generarNonce()

        val opcion = GetSignInWithGoogleOption.Builder(Config.GOOGLE_WEB_CLIENT_ID)
            .setNonce(sha256Hex(nonce))
            .build()
        val solicitud = GetCredentialRequest.Builder()
            .addCredentialOption(opcion)
            .build()

        val respuesta = try {
            CredentialManager.create(contexto).getCredential(contexto, solicitud)
        } catch (e: GetCredentialCancellationException) {
            throw ErrorAuth(TipoErrorAuth.GOOGLE_CANCELADO, e)
        } catch (e: NoCredentialException) {
            throw ErrorAuth(TipoErrorAuth.GOOGLE_SIN_CUENTA, e)
        } catch (e: GetCredentialException) {
            throw ErrorAuth(TipoErrorAuth.GOOGLE_ERROR, e)
        }

        val credencial = respuesta.credential
        if (credencial is CustomCredential &&
            credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            try {
                val google = GoogleIdTokenCredential.createFrom(credencial.data)
                return CredencialGoogle(idToken = google.idToken, nonce = nonce)
            } catch (e: GoogleIdTokenParsingException) {
                throw ErrorAuth(TipoErrorAuth.GOOGLE_ERROR, e)
            }
        }
        throw ErrorAuth(TipoErrorAuth.GOOGLE_ERROR)
    }

    /** 32 bytes aleatorios en hexadecimal. */
    private fun generarNonce(): String {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Hex(texto: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(texto.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
