package com.boxco.ezbox.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxco.ezbox.presentation.theme.EzColor

val FormaTarjeta = RoundedCornerShape(16.dp)
val FormaBoton = RoundedCornerShape(12.dp)

/** Barra superior con botón atrás en recuadro lavanda (Detalle, Conteo, Información, Registrar). */
@Composable
fun EzTopBar(titulo: String, subtitulo: String, onAtras: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(52.dp).background(EzColor.Lavanda, FormaBoton).clickable(onClick = onAtras),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver", tint = EzColor.Ciruela)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(titulo, style = MaterialTheme.typography.headlineSmall)
                Text(subtitulo, color = EzColor.TextoSuave, fontSize = 14.sp)
            }
        }
        HorizontalDivider(color = EzColor.Borde)
    }
}

@Composable
fun EzTarjeta(
    modifier: Modifier = Modifier,
    fondo: Color = Color.White,
    borde: Color = EzColor.Borde,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = FormaTarjeta,
        color = fondo,
        border = BorderStroke(1.dp, borde),
    ) { Column(content = content) }
}

@Composable
fun BotonPrimario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false,
    icono: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        modifier = modifier.fillMaxWidth().height(58.dp),
        shape = FormaBoton,
        colors = ButtonDefaults.buttonColors(
            containerColor = EzColor.Ciruela,
            disabledContainerColor = if (cargando) EzColor.Ciruela else EzColor.Borde,
            disabledContentColor = if (cargando) Color.White else EzColor.TextoSuave,
        ),
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            icono?.let { Icon(it, null, Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    icono: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier.fillMaxWidth().height(58.dp),
        shape = FormaBoton,
        border = BorderStroke(1.dp, if (habilitado) EzColor.Ciruela else EzColor.Borde),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = EzColor.Ciruela),
    ) {
        icono?.let { Icon(it, null, Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun IconoCuadrado(icono: ImageVector, modifier: Modifier = Modifier, tam: Int = 46, tinte: Color = EzColor.Ciruela, fondo: Color = EzColor.Lavanda) {
    Box(modifier.size(tam.dp).background(fondo, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size((tam * 0.48).dp))
    }
}

@Composable
fun EtiquetaSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto.uppercase(),
        modifier = modifier,
        color = EzColor.TextoSuave,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.4.sp,
    )
}

/** Círculo con check + píldora "PRODUCTO ENCONTRADO" + nombre + SKU (Cantidad y Conteo rápido). */
@Composable
fun CabeceraProducto(etiqueta: String, nombre: String, detalle: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(78.dp).background(EzColor.Lavanda, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, null, tint = EzColor.Ciruela, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.background(EzColor.Lavanda, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(7.dp).background(EzColor.Verde, CircleShape))
            Spacer(Modifier.width(7.dp))
            Text(etiqueta.uppercase(), color = EzColor.Ciruela, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(nombre, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(detalle, color = EzColor.TextoSuave, fontSize = 14.sp)
    }
}

/** Grilla de 2 columnas con etiqueta en gris y valor en negrita (Detalle, Conteo, Información). */
@Composable
fun GrillaDatos(celdas: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    EzTarjeta(modifier.fillMaxWidth()) {
        celdas.chunked(2).forEachIndexed { i, fila ->
            if (i > 0) HorizontalDivider(color = EzColor.Borde)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                fila.forEachIndexed { j, (etiqueta, valor) ->
                    if (j > 0) VerticalDivider(color = EzColor.Borde)
                    Column(Modifier.weight(1f).padding(16.dp)) {
                        EtiquetaSeccion(etiqueta)
                        Spacer(Modifier.height(6.dp))
                        Text(valor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Campo de texto con el estilo de los inputs del prototipo. */
@Composable
fun CampoEz(
    valor: String,
    onCambio: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    habilitado: Boolean = true,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    trailing: @Composable (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
    relleno: Color = Color.White,
) {
    Column(modifier) {
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = EzColor.TextoSuave.copy(alpha = 0.7f)) },
            singleLine = true,
            enabled = habilitado,
            isError = error != null,
            shape = FormaBoton,
            keyboardOptions = keyboardOptions,
            trailingIcon = trailing,
            leadingIcon = leading,
            visualTransformation = visualTransformation,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = EzColor.Borde,
                focusedBorderColor = EzColor.Ciruela,
                unfocusedContainerColor = relleno,
                focusedContainerColor = Color.White,
                disabledContainerColor = EzColor.Campo,
            ),
        )
        error?.let { Text(it, color = EzColor.Rojo, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, start = 4.dp)) }
    }
}

enum class TonoAviso { EXITO, ADVERTENCIA, ERROR, NEUTRO }

/** Banda de estado (Movimiento sincronizado, Modo Offline, Requiere revisión...). */
@Composable
fun Aviso(
    titulo: String,
    modifier: Modifier = Modifier,
    detalle: String? = null,
    icono: ImageVector = Icons.Outlined.Check,
    tono: TonoAviso = TonoAviso.EXITO,
    accion: (@Composable RowScope.() -> Unit)? = null,
) {
    val (fondo, borde, tinte) = when (tono) {
        TonoAviso.EXITO -> Triple(EzColor.VerdeFondo, EzColor.VerdeBorde, EzColor.Verde)
        TonoAviso.ADVERTENCIA -> Triple(EzColor.AmbarFondo, EzColor.AmbarBorde, EzColor.Ambar)
        TonoAviso.ERROR -> Triple(EzColor.RojoFondo, EzColor.Rojo.copy(alpha = 0.3f), EzColor.Rojo)
        TonoAviso.NEUTRO -> Triple(EzColor.Campo, EzColor.Borde, EzColor.TextoSuave)
    }
    Row(
        modifier.fillMaxWidth().background(fondo, FormaTarjeta).border(1.dp, borde, FormaTarjeta).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconoCuadrado(icono, tam = 44, tinte = tinte, fondo = Color.White.copy(alpha = 0.6f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            detalle?.let { Text(it, color = EzColor.TextoSuave, fontSize = 13.sp) }
        }
        accion?.invoke(this)
    }
}

@Composable
fun AvisoOffline(modifier: Modifier = Modifier) {
    Aviso(
        titulo = "Modo Offline - Guardando en dispositivo",
        detalle = "Los movimientos se sincronizan al recuperar la conexión",
        icono = Icons.Outlined.CloudOff,
        tono = TonoAviso.ADVERTENCIA,
        modifier = modifier,
    )
}

/** Píldora "● Online" / "● Offline" del Inicio. */
@Composable
fun ChipConexion(online: Boolean) {
    Row(
        Modifier
            .background(if (online) EzColor.VerdeFondo else EzColor.AmbarFondo, RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val color = if (online) EzColor.Verde else EzColor.Ambar
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(if (online) "Online" else "Offline", color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}
