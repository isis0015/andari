package com.example.andari.ui.screens

import com.example.andari.model.Pedido
import com.example.andari.presentation.EstadoCarga
import com.example.andari.ui.diseno.formatoFecha
import com.example.andari.ui.diseno.formatoPrecio
import com.example.andari.ui.diseno.textoEstado



import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


private val GradientTop = Color(0xFFF5D9A8)
private val GradientBottom = Color(0xFFFFF8EE)
private val SoftYellow = Color(0xFFF8D9A0)
private val CardBackground = Color.White
private val TextDark = Color(0xFF2C2C2C)
private val TextHint = Color(0xFF9E9E9E)


@Composable
fun PerfilScreen(
    nombreUsuario: String = "NombreUser",
    fotoPerfilUrl: String? = null,
    pedidos: EstadoCarga<List<Pedido>> = EstadoCarga.Vacio,
    onReintentar: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onCerrarSesion: () -> Unit = {},
    cerrandoSesion: Boolean = false,
    error: String? = null
) {

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GradientTop, GradientBottom)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Regresar",
                        tint = TextDark,
                        modifier = Modifier.size(24.dp)
                    )
                }


                Text(
                    text = "Perfil",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )


                IconButton(
                    onClick = onLogoClick,
                    modifier = Modifier.size(40.dp)
                ) {

                    Text(
                        text = "",
                        fontSize = 22.sp
                    )

                }
            }

            Spacer(Modifier.height(24.dp))


            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                if (fotoPerfilUrl != null) {

                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Foto de perfil",
                        tint = TextDark.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                } else {

                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Foto de perfil",
                        tint = TextDark.copy(alpha = 0.45f),
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))


            Text(
                text = nombreUsuario,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(28.dp))


            Text(
                text = "Compras Realizadas:",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = TextDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 12.dp)
            )

            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (pedidos) {
                    EstadoCarga.Cargando -> CircularProgressIndicator(
                        color = TextDark, strokeWidth = 2.5.dp, modifier = Modifier.size(32.dp)
                    )

                    EstadoCarga.Vacio -> Text(
                        text = "Aún no has realizado ninguna compra",
                        fontSize = 14.sp, color = TextHint, textAlign = TextAlign.Center
                    )

                    is EstadoCarga.Error -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = pedidos.mensaje, fontSize = 14.sp, color = TextDark, textAlign = TextAlign.Center)
                        Text(
                            text = "Reintentar",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(SoftYellow)
                                .clickable { onReintentar() }
                                .padding(horizontal = 24.dp, vertical = 10.dp)
                        )
                    }

                    is EstadoCarga.Exito -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(pedidos.datos, key = { it.id }) { pedido -> PedidoFila(pedido) }
                    }
                }
            }

            if (error != null) {
                Text(
                    text = error,
                    fontSize = 13.sp,
                    color = Color(0xFFB3261E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }

            // Cerrar sesión
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftYellow)
                    .clickable(enabled = !cerrandoSesion) { onCerrarSesion() },
                contentAlignment = Alignment.Center
            ) {
                if (cerrandoSesion) {
                    CircularProgressIndicator(
                        color = TextDark,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = "Cerrar sesión",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
            }
        }
    }
}

/** Un pedido: número y fecha a la izquierda; total y estado a la derecha. */
@Composable
private fun PedidoFila(pedido: Pedido) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = pedido.numero, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(4.dp))
            Text(text = formatoFecha(pedido.fecha), fontSize = 12.sp, color = TextHint)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(text = formatoPrecio(pedido.total), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(4.dp))
            Text(
                text = textoEstado(pedido.estado),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextDark,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(SoftYellow)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}
