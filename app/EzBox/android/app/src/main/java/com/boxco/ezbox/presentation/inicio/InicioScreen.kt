package com.boxco.ezbox.presentation.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boxco.ezbox.presentation.EzBoxViewModelFactory
import com.boxco.ezbox.presentation.components.Aviso
import com.boxco.ezbox.presentation.components.BotonSecundario
import com.boxco.ezbox.presentation.components.ChipConexion
import com.boxco.ezbox.presentation.components.EzTarjeta
import com.boxco.ezbox.presentation.components.FormaBoton
import com.boxco.ezbox.presentation.components.IconoCuadrado
import com.boxco.ezbox.presentation.components.TonoAviso
import com.boxco.ezbox.presentation.theme.EzColor

/** Vista "Inicio": centro de operaciones del operario. */
@Composable
fun InicioScreen(
    onIngreso: () -> Unit,
    onEgreso: () -> Unit,
    onConsultarStock: () -> Unit,
    vm: InicioViewModel = viewModel(factory = EzBoxViewModelFactory.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var menuAbierto by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(if (ui.nombre.isEmpty()) "Hola" else "Hola, ${ui.nombre}", style = MaterialTheme.typography.headlineLarge)
                Text("Operario · Turno ${ui.turno}", color = EzColor.TextoSuave)
            }
            Box {
                Box(
                    Modifier.size(60.dp).background(EzColor.Ciruela, CircleShape).clickable { menuAbierto = true },
                    contentAlignment = Alignment.Center,
                ) {
                    if (ui.iniciales.isEmpty()) Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White)
                    else Text(ui.iniciales, color = Color.White, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    DropdownMenuItem(
                        text = { Text("Cerrar sesión") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, null) },
                        onClick = { menuAbierto = false; vm.cerrarSesion() },
                    )
                }
            }
        }

        ChipConexion(ui.online)

        if (ui.requiereReautenticacion) {
            Aviso(
                titulo = "La sesión venció",
                detalle = "Tus movimientos siguen guardados. Volvé a ingresar para sincronizarlos.",
                icono = Icons.Outlined.Lock,
                tono = TonoAviso.ADVERTENCIA,
                accion = { TextButton(onClick = vm::cerrarSesion) { Text("Ingresar") } },
            )
        }

        Surface(color = EzColor.Ciruela, shape = FormaBoton, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(EzColor.Verde, CircleShape))
                Spacer(Modifier.width(12.dp))
                Text("Actividad de hoy", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    if (ui.actividadHoy == 1) "1 movimiento" else "${ui.actividadHoy} movimientos",
                    color = Color.White, fontWeight = FontWeight.Bold,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaAccion(Icons.Outlined.ArrowDownward, "Ingreso de Stock", "Registrá mercadería recibida", onIngreso, Modifier.weight(1f))
            TarjetaAccion(Icons.Outlined.ArrowUpward, "Egreso de Stock", "Prepará una salida", onEgreso, Modifier.weight(1f))
        }

        BotonSecundario("Consultar Stock", onConsultarStock, icono = Icons.Outlined.QrCodeScanner)

        if (ui.pendientes > 0) {
            Text(
                if (ui.pendientes == 1) "1 movimiento pendiente de sincronizar" else "${ui.pendientes} movimientos pendientes de sincronizar",
                color = EzColor.TextoSuave, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun TarjetaAccion(icono: ImageVector, titulo: String, detalle: String, onClick: () -> Unit, modifier: Modifier) {
    EzTarjeta(modifier.height(186.dp), onClick = onClick) {
        Column(Modifier.padding(18.dp)) {
            IconoCuadrado(icono, tam = 58)
            Spacer(Modifier.height(26.dp))
            Text(titulo, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(detalle, color = EzColor.TextoSuave, fontSize = 14.sp)
        }
    }
}
