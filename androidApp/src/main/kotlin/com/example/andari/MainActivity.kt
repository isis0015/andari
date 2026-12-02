package com.example.andari

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.andari.data.procesarEnlaceAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Enlaces de los correos de Supabase (confirmar cuenta / cambiar contraseña)
        // Solo la primera vez: al girar el teléfono, o al volver desde "recientes", Android entrega
        // otra vez el mismo enlace y no debe procesarse de nuevo.
        val desdeRecientes = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !desdeRecientes) procesarEnlaceAuth(intent)

        setContent {
            App()
        }
    }

    // La app ya estaba abierta y se tocó un enlace del correo
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarEnlaceAuth(intent)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}