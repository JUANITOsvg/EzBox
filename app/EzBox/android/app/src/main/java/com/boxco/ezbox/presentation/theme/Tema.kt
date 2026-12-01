package com.boxco.ezbox.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Paleta tomada del prototipo de Figma. */
object EzColor {
    val Ciruela = Color(0xFF3D0050)
    val CiruelaSuave = Color(0xFF5B2A6E)
    val Lavanda = Color(0xFFF5EDF8)
    val Verde = Color(0xFF0E9F6E)
    val VerdeFondo = Color(0xFFEDFAF4)
    val VerdeBorde = Color(0xFFBFEBD8)
    val Ambar = Color(0xFF9A5B00)
    val AmbarFondo = Color(0xFFFFF6E5)
    val AmbarBorde = Color(0xFFF5DDAE)
    val Rojo = Color(0xFFE0151F)
    val RojoFondo = Color(0xFFFDECEC)
    val Texto = Color(0xFF16121A)
    val TextoSuave = Color(0xFF6E6875)
    val Borde = Color(0xFFE6E2EA)
    val Campo = Color(0xFFF7F6F8)
    val Escaner = Color(0xFF050507)
    val LineaEscaner = Color(0xFFFF5A1F)
}

private val esquema = lightColorScheme(
    primary = EzColor.Ciruela,
    onPrimary = Color.White,
    primaryContainer = EzColor.Lavanda,
    onPrimaryContainer = EzColor.Ciruela,
    secondary = EzColor.Verde,
    background = Color.White,
    onBackground = EzColor.Texto,
    surface = Color.White,
    onSurface = EzColor.Texto,
    onSurfaceVariant = EzColor.TextoSuave,
    outline = EzColor.Borde,
    error = EzColor.Rojo,
)

private val tipografia = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, color = EzColor.Texto),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = EzColor.Texto),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun EzBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, typography = tipografia, content = content)
}
