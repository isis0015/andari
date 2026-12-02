package com.example.andari.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.andari.presentation.Aviso
import com.example.andari.ui.theme.AndariColores
import kotlinx.coroutines.delay

private const val DURACION_AVISO = 3500L

/** Pantalla completa mientras algo carga. */
@Composable
fun PantallaCargando() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = AndariColores.Cafe,
            strokeWidth = 3.dp,
            modifier = Modifier.size(40.dp)
        )
    }
}

/** Pantalla completa con un mensaje. [accion] null = solo el botón Regresar. */
@Composable
fun PantallaMensaje(mensaje: String, accion: String?, onAccion: () -> Unit, onRegresar: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(AndariColores.FondoArticulo).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(mensaje, fontSize = 15.sp, color = AndariColores.TextoOscuro, textAlign = TextAlign.Center)
        if (accion != null) Boton(accion, AndariColores.DoradoClaro, onAccion)
        Boton("Regresar", Color.White, onRegresar)
    }
}

@Composable
private fun Boton(texto: String, color: Color, onClick: () -> Unit) {
    Text(
        texto,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color)
            .clickable { onClick() }
            .padding(horizontal = 28.dp, vertical = 12.dp)
    )
}

/** Mensaje que aparece abajo unos segundos y se quita solo. */
@Composable
fun AvisoFlotante(aviso: Aviso?, onTerminar: (id: Int) -> Unit) {
    if (aviso == null) return
    LaunchedEffect(aviso.id) {
        delay(DURACION_AVISO)
        onTerminar(aviso.id)
    }
    Box(
        modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 96.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text(
            aviso.texto,
            fontSize = 14.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(AndariColores.Cafe)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}
