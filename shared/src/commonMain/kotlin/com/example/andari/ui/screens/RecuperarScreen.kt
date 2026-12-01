package com.example.andari.ui.screens

import andari.shared.generated.resources.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.andari.ui.components.Caja
import com.example.andari.ui.components.Campo
import com.example.andari.ui.components.Cargando
import com.example.andari.ui.components.Glifo
import com.example.andari.ui.components.Imagen
import com.example.andari.ui.components.Linea
import com.example.andari.ui.components.MarcoFigma
import com.example.andari.ui.components.Texto
import com.example.andari.ui.theme.AndariColores
import com.example.andari.ui.theme.Fuentes

/**
 * Dos modos con el mismo diseño:
 * - [modoNuevaClave] = false: pide el correo y envía el enlace de Supabase.
 * - [modoNuevaClave] = true: la app se abrió desde ese enlace; pide la nueva contraseña dos veces.
 */
@Composable
fun RecuperarScreen(
    onEnviarCorreo: (correo: String) -> Unit,
    onCambiarClave: (nueva: String, repetir: String) -> Unit,
    onRegresar: () -> Unit,
    onInicio: () -> Unit,
    modoNuevaClave: Boolean = false,
    cargando: Boolean = false,
    error: String? = null,
    aviso: String? = null
) {
    val nunito = Fuentes.nunito()
    val fa = Fuentes.fontAwesome()

    var correo by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }

    MarcoFigma(Color.White, Res.drawable.bg_recuperar, 361f, 800f) {

        Texto(
            "RECUPERER", 74f, 84f, 20f, Color.Black, nunito,
            w = 212f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )
        Texto(
            "CONTRASEÑA", 74f, 108f, 20f, Color.Black, nunito,
            w = 212f, peso = FontWeight.Bold, alinear = TextAlign.Center
        )


        Glifo("", 180.5f, 207f, 40f, Color.Black, fa)

        if (modoNuevaClave) {
            Campo(
                nueva, { nueva = it }, "Nueva Contraseña:", 60f, 304f, 160f, 25f, 15f,
                AndariColores.GrisEtiqueta, Color.Black, nunito, FontWeight.Bold,
                alinear = TextAlign.Center, esPassword = true
            )
            Glifo("", 262.5f, 308f, 15f, AndariColores.GrisEtiqueta, fa)
            Linea(74f, 335f, 210f, AndariColores.LineaCampo)


            Campo(
                repetir, { repetir = it }, "Repetir Contraseña:", 72f, 414f, 150f, 25f, 15f,
                AndariColores.GrisEtiqueta, Color.Black, nunito, FontWeight.Bold,
                alinear = TextAlign.Center, esPassword = true
            )
            Glifo("", 269.5f, 418f, 15f, AndariColores.GrisEtiqueta, fa)
            Linea(68f, 441.5f, 210f, AndariColores.LineaCampo)
        } else {
            // Mismo estilo que "Nueva Contraseña", con ícono de sobre
            Campo(
                correo, { correo = it }, "Correo:", 66f, 304f, 186f, 25f, 15f,
                AndariColores.GrisEtiqueta, Color.Black, nunito, FontWeight.Bold,
                alinear = TextAlign.Center
            )
            Glifo("", 262.5f, 308f, 15f, AndariColores.GrisEtiqueta, fa)
            Linea(74f, 335f, 210f, AndariColores.LineaCampo)
        }

        // Error (rojo) o aviso (verde), arriba del botón
        val mensaje = error ?: aviso
        if (mensaje != null) {
            Texto(
                mensaje, 50f, 466f, 12f,
                if (error != null) AndariColores.TextoError else AndariColores.TextoAviso, nunito,
                w = 261f, peso = FontWeight.Bold, alinear = TextAlign.Center, interlineado = 15f
            )
        }

        val accion = {
            if (!cargando) {
                if (modoNuevaClave) onCambiarClave(nueva, repetir) else onEnviarCorreo(correo)
            }
        }
        Caja(72f, 533f, 216f, 54f, AndariColores.DoradoClaro, 10f, onClick = accion)
        if (cargando) {
            Cargando(168f, 548f, 24f)
        } else {
            Texto(
                if (modoNuevaClave) "Cambiar contraseña" else "Enviar correo", 80.5f, 547f, 18f, Color.Black, nunito,
                w = 200f, peso = FontWeight.Bold, alinear = TextAlign.Center,
                subrayado = true, onClick = accion
            )
        }


        Imagen(Res.drawable.ic_home_recuperar, 37f, 704f, 45f, 39f, "Inicio", onClick = onInicio)
        Glifo("", 302f, 704f, 36f, Color.Black, fa, onClick = onRegresar)
    }
}
