package com.example.andari.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Indicador de carga circular colocado con coordenadas de Figma (x, y, tamaño). */
@Composable
fun Lienzo.Cargando(x: Float, y: Float, tam: Float, color: Color = Color.Black) {
    Box(Modifier.en(x, y, tam, tam)) {
        CircularProgressIndicator(
            modifier = Modifier.fillMaxSize(),
            color = color,
            strokeWidth = dp(2.5f)
        )
    }
}
