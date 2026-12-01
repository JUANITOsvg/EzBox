package com.boxco.ezbox.presentation.inventario

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.presentation.components.Aviso
import com.boxco.ezbox.presentation.components.BotonPrimario
import com.boxco.ezbox.presentation.components.BotonSecundario
import com.boxco.ezbox.presentation.components.CabeceraProducto
import com.boxco.ezbox.presentation.components.EtiquetaSeccion
import com.boxco.ezbox.presentation.components.EzTarjeta
import com.boxco.ezbox.presentation.components.EzTopBar
import com.boxco.ezbox.presentation.components.FormaBoton
import com.boxco.ezbox.presentation.components.GrillaDatos
import com.boxco.ezbox.presentation.components.IconoCuadrado
import com.boxco.ezbox.presentation.components.TonoAviso
import com.boxco.ezbox.presentation.cuandoRelativo
import com.boxco.ezbox.presentation.formatearFecha
import com.boxco.ezbox.presentation.theme.EzColor
import com.boxco.ezbox.presentation.unidades

/**
 * Vista "Conteo rápido": resultado de escanear desde "Consultar stock" (RF03).
 * Muestra el stock, si incluye movimientos pendientes y la fecha de la última sincronización.
 */
@Composable
fun ConteoRapidoScreen(
    vm: FichaArticuloViewModel,
    onAtras: () -> Unit,
    onMovimiento: (TipoMovimiento) -> Unit,
    onVerInformacion: () -> Unit,
    onEscanearOtro: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        EzTopBar("Conteo rápido", "Resultado del escaneo", onAtras)
        val s = ui.articulo
        if (ui.cargando || s == null) {
            Estado(ui.cargando)
            return@Column
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CabeceraProducto(
                "Producto identificado", s.articulo.nombre,
                "Código: ${s.articulo.codigo}" + s.articulo.descripcion.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
            )

            Surface(color = EzColor.Lavanda, shape = FormaBoton, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("STOCK DISPONIBLE", color = EzColor.Ciruela, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("${s.stockMostrado}", color = if (s.stockMostrado < 0) EzColor.Rojo else EzColor.Ciruela, fontWeight = FontWeight.Black, fontSize = 54.sp)
                    Text("UNIDADES", color = EzColor.Ciruela, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            GrillaDatos(
                listOf(
                    "Confirmado por el servidor" to unidades(s.articulo.stockConfirmado),
                    "Pendientes" to unidades(s.ajustePendiente).let { if (s.ajustePendiente > 0) "+$it" else it },
                    "Última sincronización" to (ui.ultimaSincronizacion?.let { cuandoRelativo(it) } ?: "Nunca"),
                    "Último movimiento" to (ui.ultimoMovimiento?.let { cuandoRelativo(it.fechaDispositivo) } ?: "Sin movimientos"),
                ),
            )

            EtiquetaSeccion("¿Qué querés hacer?")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonPrimario("Ingreso", { onMovimiento(TipoMovimiento.INGRESO) }, Modifier.weight(1f), icono = Icons.Outlined.Add)
                BotonSecundario("Egreso", { onMovimiento(TipoMovimiento.EGRESO) }, Modifier.weight(1f), icono = Icons.Outlined.Remove)
            }
            BotonSecundario("Ver información", onVerInformacion, icono = Icons.Outlined.ViewInAr)

            when {
                !ui.online -> Aviso(
                    "Sin conexión", detalle = "Datos locales · Última sincronización: ${formatearFecha(ui.ultimaSincronizacion)}",
                    icono = Icons.Outlined.CloudOff, tono = TonoAviso.ADVERTENCIA,
                )
                s.incluyePendientes -> Aviso(
                    "Incluye movimientos pendientes", detalle = "Se confirmará al sincronizar con el inventario central",
                    icono = Icons.Outlined.Sync, tono = TonoAviso.ADVERTENCIA,
                )
                else -> Aviso(
                    "Cantidad actualizada", detalle = "Sincronizada con el inventario central · ${formatearFecha(ui.ultimaSincronizacion)}",
                    icono = Icons.Outlined.Sync, tono = TonoAviso.EXITO,
                )
            }
            BotonPrimario("Escanear otro producto", onEscanearOtro, icono = Icons.Outlined.QrCodeScanner)
        }
    }
}

/**
 * Vista "Información del producto": ficha del artículo. Se llega desde Inventario (tocando un
 * artículo) y desde Conteo rápido ("Ver información").
 */
@Composable
fun InfoProductoScreen(
    vm: FichaArticuloViewModel,
    onAtras: () -> Unit,
    onMovimiento: (TipoMovimiento) -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        EzTopBar("Información del producto", "Ficha de inventario", onAtras)
        val s = ui.articulo
        if (ui.cargando || s == null) {
            Estado(ui.cargando)
            return@Column
        }
        val a = s.articulo
        Column(
            Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EzTarjeta(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconoCuadrado(Icons.Outlined.ViewInAr, tam = 58)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(a.nombre, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Código: ${a.codigo}", color = EzColor.TextoSuave, fontSize = 14.sp)
                    }
                }
            }

            Surface(color = EzColor.Ciruela, shape = FormaBoton, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    CeldaStock("Stock total", s.stockMostrado, Modifier.weight(1f))
                    VerticalDivider(color = Color.White.copy(alpha = 0.2f))
                    CeldaStock("Confirmado", a.stockConfirmado, Modifier.weight(1f))
                }
            }

            EtiquetaSeccion("Datos del producto")
            GrillaDatos(
                listOf(
                    "Código" to a.codigo,
                    "Descripción" to a.descripcion.ifBlank { "—" },
                    "Pendientes" to if (s.incluyePendientes) "${s.movimientosPendientes} sin sincronizar" else "Ninguno",
                    "Última sincronización" to (ui.ultimaSincronizacion?.let { cuandoRelativo(it) } ?: "Nunca"),
                ),
            )

            EtiquetaSeccion("Último movimiento")
            val ultimo = ui.ultimoMovimiento
            if (ultimo == null) {
                Text("Todavía no hay movimientos de este artículo.", color = EzColor.TextoSuave)
            } else {
                EzTarjeta(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconoCuadrado(
                            if (ultimo.tipo == TipoMovimiento.INGRESO) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                            tam = 44,
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("${ultimo.tipo.etiqueta} · ${unidades(ultimo.cantidad)}", fontWeight = FontWeight.Bold)
                            Text(
                                "${ultimo.usuarioNombre} · ${cuandoRelativo(ultimo.fechaDispositivo)} hs",
                                color = EzColor.TextoSuave, fontSize = 14.sp,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonPrimario("Ingreso", { onMovimiento(TipoMovimiento.INGRESO) }, Modifier.weight(1f), icono = Icons.Outlined.Add)
                BotonSecundario("Egreso", { onMovimiento(TipoMovimiento.EGRESO) }, Modifier.weight(1f), icono = Icons.Outlined.Remove)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CeldaStock(etiqueta: String, valor: Int, modifier: Modifier) {
    Column(modifier.padding(18.dp)) {
        Text(etiqueta.uppercase(), color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text("$valor", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 30.sp)
        Text("unidades", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
    }
}

@Composable
private fun Estado(cargando: Boolean) {
    Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
        if (cargando) CircularProgressIndicator()
        else Text("El artículo todavía no está en el catálogo del dispositivo. Sincronizá y volvé a intentar.", color = EzColor.TextoSuave)
    }
}
