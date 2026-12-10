package com.example.andari

import com.example.andari.data.interpretarRespuestaCopomex
import com.example.andari.domain.ErrorDatos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CodigoPostalTest {

    @Test
    fun formatoSimplificado() {
        val json = """
            {"error":false,"code_error":0,"error_message":null,"response":{
              "cp":"59510","asentamiento":["Centro","San Cayetano","Centro"],
              "tipo_asentamiento":"Colonia","municipio":"Jiquilpan","estado":"Michoacán",
              "ciudad":"Jiquilpan de Juárez","pais":"México"}}
        """.trimIndent()
        val info = interpretarRespuestaCopomex("59510", json)!!
        assertEquals("Michoacán", info.estado)
        assertEquals("Jiquilpan de Juárez", info.ciudadOMunicipio)
        assertEquals(listOf("Centro", "San Cayetano"), info.colonias)
    }

    @Test
    fun formatoExtendidoYSinCiudadUsaMunicipio() {
        val json = """
            [{"error":false,"code_error":0,"error_message":null,"response":{"cp":"59500",
              "asentamiento":"B","municipio":"Sahuayo","estado":"Michoacán","ciudad":"","pais":"México"}},
             {"error":false,"code_error":0,"error_message":null,"response":{"cp":"59500",
              "asentamiento":"A","municipio":"Sahuayo","estado":"Michoacán","ciudad":"","pais":"México"}}]
        """.trimIndent()
        val info = interpretarRespuestaCopomex("59500", json)!!
        assertEquals("Sahuayo", info.ciudadOMunicipio)
        assertEquals(listOf("A", "B"), info.colonias)
    }

    @Test
    fun codigoQueNoExisteDevuelveNull() {
        val json = """{"error":true,"code_error":105,"error_message":"CP no encontrado","response":null}"""
        assertNull(interpretarRespuestaCopomex("00000", json))
    }

    @Test
    fun sinCreditosLanzaError() {
        val json = """{"error":true,"code_error":5,"error_message":"Sin créditos","response":null}"""
        assertFailsWith<ErrorDatos> { interpretarRespuestaCopomex("59510", json) }
    }

    @Test
    fun respuestaIlegibleLanzaError() {
        assertFailsWith<ErrorDatos> { interpretarRespuestaCopomex("59510", "<html>") }
    }
}
