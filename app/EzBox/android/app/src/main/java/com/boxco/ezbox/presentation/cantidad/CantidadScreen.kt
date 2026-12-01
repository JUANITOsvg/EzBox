package com.boxco.ezbox.presentation.cantidad

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.presentation.components.AvisoOffline
import com.boxco.ezbox.presentation.components.BotonPrimario
import com.boxco.ezbox.presentation.components.CabeceraProducto
import com.boxco.ezbox.presentation.components.EtiquetaSeccion
import com.boxco.ezbox.presentation.components.FormaBoton
import com.boxco.ezbox.presentation.theme.EzColor
import com.boxco.ezbox.presentation.unidades

/** Vista "Cantidad": indicar la cantidad y confirmar el ingreso o egreso del artículo escaneado. */
@Composable
fun CantidadScreen(vm: CantidadViewModel, onCerrar: () -> Unit, onRegistrado: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.registrado.collect(onRegistrado) }
    val esIngreso = ui.tipo == TipoMovimiento.INGRESO
    val foco = remember { FocusRequester() }

    Column(Modifier.fillMaxSize().background(EzColor.Ciruela).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).background(Color.White.copy(alpha = 0.12f), FormaBoton).clickable(onClick = onCerrar),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Volver", tint = Color.White) }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(if (esIngreso) "Ingreso de stock" else "Egreso de stock", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Código identificado", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            }
        }

        Surface(Modifier.fillMaxSize(), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = Color.White) {
            val articulo = ui.articulo
            if (ui.cargando) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                return@Surface
            }
            if (articulo == null) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Artículo no registrado", color = EzColor.TextoSuave)
                }
                return@Surface
            }
            // El cursor queda en la cantidad: el operario solo tiene que escribirla y confirmar.
            LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }

            Column(
                Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(4.dp).background(EzColor.Borde, RoundedCornerShape(2.dp)))
                Spacer(Modifier.height(24.dp))
                CabeceraProducto(
                    "Producto encontrado", articulo.articulo.nombre,
                    "Código: ${articulo.articulo.codigo}" + articulo.articulo.descripcion.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                )

                HorizontalDivider(Modifier.padding(vertical = 20.dp), color = EzColor.Borde)

                EtiquetaSeccion(if (esIngreso) "Cantidad a ingresar" else "Cantidad a egresar", Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BotonRedondo(Icons.Outlined.Remove, "Restar", relleno = false, onClick = vm::restar)
                    Column(
                        Modifier.background(EzColor.Lavanda, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (ui.cantidad.isEmpty()) {
                                Text("0", fontSize = 36.sp, fontWeight = FontWeight.Black, color = EzColor.Ciruela.copy(alpha = 0.25f))
                            }
                            BasicTextField(
                                value = ui.cantidad,
                                onValueChange = vm::onCantidad,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { vm.confirmar() }),
                                textStyle = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Black, color = EzColor.Ciruela, textAlign = TextAlign.Center),
                                modifier = Modifier.width(96.dp).focusRequester(foco),
                            )
                        }
                        Text("UNIDADES", color = EzColor.Ciruela, fontSize = 13.sp)
                    }
                    BotonRedondo(Icons.Outlined.Add, "Sumar", relleno = true, onClick = vm::sumar)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Stock actual: ${unidades(articulo.stockMostrado)}" + if (articulo.incluyePendientes) " (incluye pendientes)" else "",
                    color = EzColor.TextoSuave, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                if (!ui.online) { Spacer(Modifier.height(20.dp)); AvisoOffline() }
                ui.error?.let {
                    Spacer(Modifier.height(14.dp))
                    Text(it, color = EzColor.Rojo, fontSize = 14.sp)
                }

                Spacer(Modifier.height(24.dp))
                BotonPrimario(
                    if (esIngreso) "Confirmar ingreso" else "Confirmar egreso",
                    vm::confirmar, cargando = ui.guardando, icono = Icons.Outlined.Check,
                )
                TextButton(onClick = onCerrar, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text("Cancelar", color = EzColor.Texto, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BotonRedondo(icono: ImageVector, descripcion: String, relleno: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(68.dp)
            .background(if (relleno) EzColor.Ciruela else Color.White, CircleShape)
            .border(BorderStroke(1.5.dp, EzColor.Ciruela), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, contentDescription = descripcion, tint = if (relleno) Color.White else EzColor.Ciruela, modifier = Modifier.size(28.dp)) }
}
