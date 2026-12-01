package com.boxco.ezbox.presentation.historial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.presentation.components.Aviso
import com.boxco.ezbox.presentation.components.EzTarjeta
import com.boxco.ezbox.presentation.components.EzTopBar
import com.boxco.ezbox.presentation.components.GrillaDatos
import com.boxco.ezbox.presentation.components.IconoCuadrado
import com.boxco.ezbox.presentation.components.TonoAviso
import com.boxco.ezbox.presentation.fechaYHora
import com.boxco.ezbox.presentation.nombreDispositivo
import com.boxco.ezbox.presentation.unidades
import com.boxco.ezbox.presentation.cantidadConSigno

/** Vista "Detalle del movimiento". */
@Composable
fun DetalleMovimientoScreen(vm: DetalleMovimientoViewModel, onAtras: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding()) {
        EzTopBar("Detalle del movimiento", "Información de la operación", onAtras)
        val m = ui.movimiento
        if (ui.cargando) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        if (m == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Text("El movimiento ya no está disponible.") }
            return@Column
        }

        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (m.estado) {
                EstadoSync.SINCRONIZADO -> Aviso("Movimiento sincronizado", tono = TonoAviso.EXITO)
                EstadoSync.PENDIENTE -> Aviso(
                    "Pendiente de sincronización", detalle = "Guardado en el dispositivo",
                    icono = Icons.Outlined.History, tono = TonoAviso.ADVERTENCIA,
                )
                EstadoSync.RECHAZADO -> Aviso(
                    "Movimiento rechazado", detalle = m.motivoRechazo, icono = Icons.Outlined.Close, tono = TonoAviso.ERROR,
                )
            }
            if (m.requiereRevision) {
                Aviso(
                    "Requiere revisión",
                    detalle = "Este egreso dejó el stock por debajo de cero. Registrá el movimiento que falta para corregirlo.",
                    icono = Icons.Outlined.WarningAmber, tono = TonoAviso.ADVERTENCIA,
                )
            }

            EzTarjeta(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconoCuadrado(Icons.Outlined.ViewInAr)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(m.articuloNombre ?: "Artículo ${m.articuloId}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(
                            "Código: ${m.articuloCodigo ?: "—"}",
                            color = com.boxco.ezbox.presentation.theme.EzColor.TextoSuave, fontSize = 14.sp,
                        )
                    }
                }
            }

            GrillaDatos(
                listOf(
                    "Tipo" to m.tipo.etiqueta,
                    "Cantidad" to "${cantidadConSigno(m).first()}${unidades(m.cantidad)}",
                    "Fecha de la operación" to fechaYHora(m.fechaDispositivo),
                    "Recepción en el servidor" to (m.fechaServidor?.let { fechaYHora(it) } ?: "Pendiente"),
                    "Operario" to m.usuarioNombre,
                    "Dispositivo" to nombreDispositivo(m.dispositivoId),
                ),
            )
        }
    }
}
