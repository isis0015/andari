package com.example.andari.ui.components

import androidx.compose.runtime.Composable
import com.example.andari.domain.CredencialGoogle
import com.example.andari.domain.ErrorAuth
import com.example.andari.domain.ProveedorGoogle
import com.example.andari.domain.TipoErrorAuth

/** En iPhone todavía no hay login con Google: el botón avisa "Próximamente". */
private object ProveedorGoogleIos : ProveedorGoogle {
    override suspend fun obtenerCredencial(): CredencialGoogle =
        throw ErrorAuth(TipoErrorAuth.GOOGLE_PROXIMAMENTE)
}

@Composable
actual fun recordarProveedorGoogle(): ProveedorGoogle = ProveedorGoogleIos
