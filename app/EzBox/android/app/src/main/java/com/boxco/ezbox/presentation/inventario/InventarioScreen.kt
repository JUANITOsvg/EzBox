package com.boxco.ezbox.presentation.inventario

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.presentation.EzBoxViewModelFactory
import com.boxco.ezbox.presentation.components.CampoEz
import com.boxco.ezbox.presentation.components.EzTarjeta
import com.boxco.ezbox.presentation.components.IconoCuadrado
import com.boxco.ezbox.presentation.formatearFecha
import com.boxco.ezbox.presentation.theme.EzColor

/** Vista "Inventario" (Buscar stock). */
@Composable
fun InventarioScreen(
    onEscanear: () -> Unit,
    onArticulo: (Long) -> Unit,
    vm: InventarioViewModel = viewModel(factory = EzBoxViewModelFactory.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding()) {
        Text("Buscar stock", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
        HorizontalDivider(color = EzColor.Borde)

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                CampoEz(
                    valor = ui.busqueda,
                    onCambio = vm::onBusqueda,
                    placeholder = "Buscar por nombre o código",
                    leading = { Icon(Icons.Outlined.Search, null, tint = EzColor.TextoSuave) },
                    trailing = {
                        Box(
                            Modifier.padding(end = 6.dp).size(44.dp).background(EzColor.Lavanda, RoundedCornerShape(10.dp))
                                .clickable(onClick = onEscanear),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Escanear código", tint = EzColor.Ciruela) }
                    },
                )
                Spacer(Modifier.height(12.dp))
                if (!ui.cargando) {
                    Text(
                        if (ui.articulos.size == 1) "1 producto encontrado" else "${ui.articulos.size} productos encontrados",
                        color = EzColor.TextoSuave, fontSize = 14.sp,
                    )
                    Text(
                        "Última sincronización: ${formatearFecha(ui.ultimaSincronizacion)}",
                        color = EzColor.TextoSuave, fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            when {
                ui.cargando -> item { Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { CircularProgressIndicator() } }
                ui.articulos.isEmpty() -> item {
                    Text(
                        "No hay productos que coincidan con “${ui.busqueda}”. Probá con el código o escaneá el artículo.",
                        color = EzColor.TextoSuave, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                }
                else -> items(ui.articulos, key = { it.articulo.id }) { FilaArticulo(it) { onArticulo(it.articulo.id) } }
            }
        }
    }
}

@Composable
private fun FilaArticulo(s: StockArticulo, onClick: () -> Unit) {
    val a = s.articulo
    EzTarjeta(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoCuadrado(Icons.Outlined.ViewInAr, tam = 44)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(a.nombre, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(a.codigo, color = EzColor.TextoSuave, fontSize = 13.sp)
                if (a.descripcion.isNotBlank()) Text(a.descripcion, color = EzColor.Ciruela, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                // El stock negativo solo se produce por egresos marcados «requiere revisión».
                val color = if (s.stockMostrado < 0) EzColor.Rojo else EzColor.Ciruela
                Text("${s.stockMostrado}", color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("DISPONIBLE", color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                if (s.incluyePendientes) Text("incluye pendientes", color = EzColor.TextoSuave, fontSize = 11.sp)
            }
        }
    }
}
