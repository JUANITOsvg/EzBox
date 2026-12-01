package com.boxco.ezbox.presentation.historial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.presentation.EzBoxViewModelFactory
import com.boxco.ezbox.presentation.cantidadConSigno
import com.boxco.ezbox.presentation.components.BotonPrimario
import com.boxco.ezbox.presentation.components.EtiquetaSeccion
import com.boxco.ezbox.presentation.components.EzTarjeta
import com.boxco.ezbox.presentation.components.IconoCuadrado
import com.boxco.ezbox.presentation.encabezadoHoy
import com.boxco.ezbox.presentation.horaMovimiento
import com.boxco.ezbox.presentation.theme.EzColor

/** Vista "Movimientos": historial y sincronización. */
@Composable
fun HistorialScreen(
    onMovimiento: (String) -> Unit,
    mostrarMensaje: (String) -> Unit,
    vm: HistorialViewModel = viewModel(factory = EzBoxViewModelFactory.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(ui.mensaje) { ui.mensaje?.let { mostrarMensaje(it); vm.mensajeMostrado() } }

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text("Movimientos", style = MaterialTheme.typography.headlineLarge)
            Text(encabezadoHoy(), color = EzColor.TextoSuave)
        }
        HorizontalDivider(color = EzColor.Borde)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaSeccion("Movimientos recientes", Modifier.weight(1f))
                    FilterChip(
                        selected = ui.soloRevision,
                        onClick = vm::alternarFiltroRevision,
                        label = { Text("Requiere revisión") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EzColor.Lavanda, selectedLabelColor = EzColor.Ciruela,
                        ),
                    )
                }
            }
            when {
                ui.cargando -> item { Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { CircularProgressIndicator() } }
                ui.movimientos.isEmpty() -> item {
                    Text(
                        if (ui.soloRevision) "No hay movimientos que requieran revisión."
                        else "Todavía no hay movimientos. Registrá un ingreso o egreso desde Inicio.",
                        color = EzColor.TextoSuave, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    )
                }
                else -> items(ui.movimientos, key = { it.id }) { m -> FilaMovimiento(m) { onMovimiento(m.id) } }
            }
        }

        if (ui.pendientes > 0) {
            EzTarjeta(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoCuadrado(Icons.Outlined.Sync, tam = 44)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (ui.pendientes == 1) "1 movimiento pendiente" else "${ui.pendientes} movimientos pendientes",
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (ui.online) "Sincronización automática disponible" else "Se enviarán al recuperar la conexión",
                                color = EzColor.TextoSuave, fontSize = 14.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    BotonPrimario("Sincronizar Ahora", vm::sincronizarAhora, habilitado = ui.online, cargando = ui.sincronizando)
                }
            }
        }
    }
}

@Composable
private fun FilaMovimiento(m: Movimiento, onClick: () -> Unit) {
    val (icono, colorEstado, etiqueta) = when {
        m.estado == EstadoSync.RECHAZADO -> Triple(Icons.Outlined.Close, EzColor.Rojo, "RECHAZADO")
        m.requiereRevision -> Triple(Icons.Outlined.WarningAmber, EzColor.Ambar, "REVISIÓN")
        m.estado == EstadoSync.PENDIENTE -> Triple(Icons.Outlined.History, EzColor.Ciruela, "PENDIENTE")
        else -> Triple(Icons.Outlined.Check, EzColor.Ciruela, "SINCRONIZADO")
    }
    EzTarjeta(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoCuadrado(icono, tam = 42, tinte = colorEstado)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(m.articuloNombre ?: "Artículo ${m.articuloId}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("${m.articuloCodigo ?: "—"} · ${horaMovimiento(m.fechaDispositivo)}", color = EzColor.TextoSuave, fontSize = 13.sp)
                Text("${m.tipo.etiqueta} · Operario: ${m.usuarioNombre}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                m.motivoRechazo?.takeIf { m.estado == EstadoSync.RECHAZADO }?.let {
                    Text(it, color = EzColor.Rojo, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(cantidadConSigno(m), color = EzColor.Ciruela, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(etiqueta, color = colorEstado, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
