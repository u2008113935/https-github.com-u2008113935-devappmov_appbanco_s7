package com.example.appbanco_s7.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NavyPrimary = Color(0xFF1A3A6B)
private val GoldAccent  = Color(0xFFC8983A)

/**
 * Botón primario reutilizable con la identidad visual de Mi Banco.
 * Útil para mantener consistencia entre pantallas.
 */
@Composable
fun BotonPrimario(
    texto:    String,
    onClick:  () -> Unit,
    modifier: Modifier = Modifier,
    enabled:  Boolean  = true
) {
    Button(
        onClick  = onClick,
        modifier = modifier.fillMaxWidth().height(52.dp),
        enabled  = enabled,
        colors   = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
        shape    = RoundedCornerShape(10.dp)
    ) {
        Text(texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Etiqueta de sección con estilo dorado, para encabezar bloques en el Dashboard.
 */
@Composable
fun EtiquetaSeccion(texto: String) {
    Text(
        text       = texto.uppercase(),
        color      = GoldAccent,
        fontSize   = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp
    )
}