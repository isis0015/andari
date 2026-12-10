package com.example.andari.data

import com.example.andari.config.Config
import com.example.andari.domain.ErrorDatos
import com.example.andari.domain.TipoErrorDatos
import com.example.andari.model.InfoCodigoPostal
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/** De dónde sale la info de un código postal (interfaz para poder probar sin internet). */
interface FuenteCodigoPostal {
    /** null = el código postal no existe. Lanza [ErrorDatos]. */
    suspend fun consultar(cp: String): InfoCodigoPostal?
}

/**
 * API de COPOMEX: https://api.copomex.com/documentacion/
 * GET https://api.copomex.com/query/info_cp/{cp}?type=simplified&token={token}
 *
 * El token sale de local.properties (COPOMEX_TOKEN). Con "pruebas" responde datos inventados
 * y no gasta consultas; el plan gratis solo tiene 50, por eso el ViewModel guarda lo ya consultado.
 */
object CodigoPostalManager : FuenteCodigoPostal {

    private const val URL_BASE = "https://api.copomex.com/query/info_cp/"

    private val cliente by lazy {
        HttpClient {
            expectSuccess = false // COPOMEX responde 400 con JSON de error; lo leemos nosotros
            install(HttpTimeout) { requestTimeoutMillis = 10_000 }
        }
    }

    override suspend fun consultar(cp: String): InfoCodigoPostal? {
        val texto = try {
            cliente.get(URL_BASE + cp) {
                parameter("type", "simplified")
                parameter("token", Config.COPOMEX_TOKEN)
            }.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin internet, DNS o tiempo agotado
            throw ErrorDatos(TipoErrorDatos.SIN_CONEXION, e)
        }
        return interpretarRespuestaCopomex(cp, texto)
    }
}

/** Códigos de COPOMEX que significan "ese código postal no existe o está mal escrito". */
private val CP_NO_VALIDO = setOf(102, 103, 104, 105)

/**
 * Convierte el JSON de COPOMEX en [InfoCodigoPostal]. Acepta los dos formatos de la API:
 * simplificado (un objeto con lista de colonias) y extendido (un arreglo, una colonia por objeto).
 * Devuelve null si el código postal no existe. Lanza [ErrorDatos] con otros errores
 * (token inválido, sin créditos, respuesta ilegible).
 */
internal fun interpretarRespuestaCopomex(cp: String, texto: String): InfoCodigoPostal? {
    val raiz: JsonElement = try {
        Json.parseToJsonElement(texto)
    } catch (e: Exception) {
        throw ErrorDatos(TipoErrorDatos.DESCONOCIDO, e)
    }
    val objetos = when (raiz) {
        is JsonArray -> raiz.filterIsInstance<JsonObject>()
        is JsonObject -> listOf(raiz)
        // Texto suelto (p. ej. una página HTML de error): no es una respuesta de COPOMEX
        else -> throw ErrorDatos(TipoErrorDatos.DESCONOCIDO, IllegalStateException("Respuesta no es JSON"))
    }
    val primero = objetos.firstOrNull() ?: return null

    if ((primero["error"] as? JsonPrimitive)?.booleanOrNull == true) {
        val codigo = (primero["code_error"] as? JsonPrimitive)?.intOrNull
        if (codigo != null && codigo in CP_NO_VALIDO) return null
        // 2/3 = token, 4 = proyecto inactivo, 5 = sin créditos
        throw ErrorDatos(TipoErrorDatos.DESCONOCIDO, IllegalStateException("COPOMEX error $codigo"))
    }

    val respuestas = objetos.mapNotNull { it["response"] as? JsonObject }
    val datos = respuestas.firstOrNull() ?: return null

    val colonias = respuestas
        .flatMap { r ->
            when (val a = r["asentamiento"]) {
                is JsonArray -> a.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                is JsonPrimitive -> listOfNotNull(a.contentOrNull)
                else -> emptyList()
            }
        }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()

    return InfoCodigoPostal(
        cp = datos.texto("cp").ifBlank { cp },
        estado = datos.texto("estado"),
        municipio = datos.texto("municipio"),
        ciudad = datos.texto("ciudad"),
        colonias = colonias
    )
}

private fun JsonObject.texto(clave: String): String =
    (this[clave] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
