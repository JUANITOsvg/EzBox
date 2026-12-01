package com.boxco.ezbox.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.presentation.EzBoxViewModelFactory
import com.boxco.ezbox.presentation.SesionViewModel
import com.boxco.ezbox.presentation.cantidad.CantidadScreen
import com.boxco.ezbox.presentation.cantidad.CantidadViewModel
import com.boxco.ezbox.presentation.escaner.EscanerScreen
import com.boxco.ezbox.presentation.escaner.EscanerViewModel
import com.boxco.ezbox.presentation.escaner.ModoEscaner
import com.boxco.ezbox.presentation.historial.DetalleMovimientoScreen
import com.boxco.ezbox.presentation.historial.DetalleMovimientoViewModel
import com.boxco.ezbox.presentation.historial.HistorialScreen
import com.boxco.ezbox.presentation.inicio.InicioScreen
import com.boxco.ezbox.presentation.inventario.ConteoRapidoScreen
import com.boxco.ezbox.presentation.inventario.FichaArticuloViewModel
import com.boxco.ezbox.presentation.inventario.InfoProductoScreen
import com.boxco.ezbox.presentation.inventario.InventarioScreen
import com.boxco.ezbox.presentation.login.LoginScreen
import com.boxco.ezbox.presentation.theme.EzColor
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

// ---------- Rutas (Navigation Compose con tipos) ----------
@Serializable object RutaInicio
@Serializable object RutaHistorial
@Serializable object RutaInventario
@Serializable data class RutaEscaner(val modo: String)
@Serializable data class RutaCantidad(val articuloId: Long, val tipo: String)
@Serializable data class RutaConteoRapido(val articuloId: Long)
@Serializable data class RutaInfoProducto(val articuloId: Long)
@Serializable data class RutaDetalleMovimiento(val movimientoId: String)

internal class Pestania(
    val ruta: Any,
    val etiqueta: String,
    val icono: ImageVector,
    val esDestino: (NavDestination) -> Boolean,
)

internal val pestanias = listOf(
    Pestania(RutaInicio, "Inicio", Icons.Outlined.Home) { it.hasRoute<RutaInicio>() },
    Pestania(RutaHistorial, "Historial", Icons.Outlined.History) { it.hasRoute<RutaHistorial>() },
    Pestania(RutaInventario, "Inventario", Icons.Outlined.Search) { it.hasRoute<RutaInventario>() },
)

internal fun Pestania.activa(destino: NavDestination?) = destino?.hierarchy?.any(esDestino) == true

/** Raíz: sin sesión muestra Acceso; con sesión, la navegación del operario. */
@Composable
fun EzBoxRaiz(vm: SesionViewModel = viewModel(factory = EzBoxViewModelFactory.Factory)) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    when {
        estado.cargando -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        estado.sesion == null -> LoginScreen()
        else -> NavegacionOperario()
    }
}

/**
 * Mapa de vistas del operario:
 *
 *  Inicio ──Ingreso/Egreso──▶ Escáner ──▶ Cantidad
 *    │  └──Consultar stock──▶ Escáner ──▶ Conteo rápido ──Ingreso/Egreso──▶ Cantidad
 *    │                                         └──Ver información──▶ Información del producto
 *  Historial ──▶ Detalle del movimiento
 *  Inventario ──🔍 escanear──▶ Escáner ──▶ Conteo rápido
 *    └──tocar artículo──▶ Información del producto ──Ingreso/Egreso──▶ Cantidad
 *  Escáner: código no registrado ──▶ "Artículo no registrado" (no se registra el movimiento)
 */
@Composable
private fun NavegacionOperario() {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val mostrar: (String) -> Unit = { m -> scope.launch { snackbar.showSnackbar(m) } }

    val entrada by nav.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val enPestania = pestanias.any { it.activa(destino) }

    Scaffold(
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        // Sobre la barra inferior cuando está visible (la barra es parte de cada pestaña).
        snackbarHost = {
            SnackbarHost(snackbar, if (enPestania) Modifier.navigationBarsPadding().padding(bottom = AltoBarra) else Modifier)
        },
    ) { padding ->
        NavHost(
            nav,
            startDestination = RutaInicio,
            modifier = Modifier.padding(padding),
            enterTransition = entrar,
            exitTransition = quedarDebajo,
            popEnterTransition = reaparecer,
            popExitTransition = salir,
        ) {

            composable<RutaInicio> {
                ConBarra(nav) {
                    InicioScreen(
                        onIngreso = { nav.navigate(RutaEscaner(ModoEscaner.INGRESO.name)) },
                        onEgreso = { nav.navigate(RutaEscaner(ModoEscaner.EGRESO.name)) },
                        onConsultarStock = { nav.navigate(RutaEscaner(ModoEscaner.CONSULTA.name)) },
                    )
                }
            }

            composable<RutaHistorial> {
                ConBarra(nav) {
                    HistorialScreen(onMovimiento = { nav.navigate(RutaDetalleMovimiento(it)) }, mostrarMensaje = mostrar)
                }
            }

            composable<RutaInventario> {
                ConBarra(nav) {
                    InventarioScreen(
                        onEscanear = { nav.navigate(RutaEscaner(ModoEscaner.CONSULTA.name)) },
                        onArticulo = { nav.navigate(RutaInfoProducto(it)) },
                    )
                }
            }

            composable<RutaEscaner>(enterTransition = entrarEscaner, popExitTransition = salirEscaner) { e ->
                val modo = ModoEscaner.valueOf(e.toRoute<RutaEscaner>().modo)
                val vm: EscanerViewModel = viewModel(factory = EzBoxViewModelFactory.escaner(modo))
                EscanerScreen(
                    vm = vm,
                    onCerrar = { nav.popBackStack() },
                    onEncontrado = { id ->
                        val siguiente: Any = when (modo) {
                            ModoEscaner.INGRESO -> RutaCantidad(id, TipoMovimiento.INGRESO.name)
                            ModoEscaner.EGRESO -> RutaCantidad(id, TipoMovimiento.EGRESO.name)
                            ModoEscaner.CONSULTA -> RutaConteoRapido(id)
                        }
                        nav.reemplazarEscaner(siguiente)
                    },
                )
            }

            composable<RutaCantidad> { e ->
                val r = e.toRoute<RutaCantidad>()
                val vm: CantidadViewModel = viewModel(factory = EzBoxViewModelFactory.cantidad(r.articuloId, TipoMovimiento.valueOf(r.tipo)))
                // Al confirmar se vuelve a la vista de origen (Inicio, Conteo rápido o Información).
                CantidadScreen(vm, onCerrar = { nav.popBackStack() }, onRegistrado = { m -> nav.popBackStack(); mostrar(m) })
            }

            composable<RutaConteoRapido> { e ->
                val id = e.toRoute<RutaConteoRapido>().articuloId
                val vm: FichaArticuloViewModel = viewModel(factory = EzBoxViewModelFactory.ficha(id))
                ConteoRapidoScreen(
                    vm = vm,
                    onAtras = { nav.popBackStack() },
                    onMovimiento = { tipo -> nav.navigate(RutaCantidad(id, tipo.name)) },
                    onVerInformacion = { nav.navigate(RutaInfoProducto(id)) },
                    onEscanearOtro = {
                        nav.navigate(RutaEscaner(ModoEscaner.CONSULTA.name)) { popUpTo<RutaConteoRapido> { inclusive = true } }
                    },
                )
            }

            composable<RutaInfoProducto> { e ->
                val id = e.toRoute<RutaInfoProducto>().articuloId
                val vm: FichaArticuloViewModel = viewModel(factory = EzBoxViewModelFactory.ficha(id))
                InfoProductoScreen(
                    vm = vm,
                    onAtras = { nav.popBackStack() },
                    onMovimiento = { tipo -> nav.navigate(RutaCantidad(id, tipo.name)) },
                )
            }

            composable<RutaDetalleMovimiento> { e ->
                val id = e.toRoute<RutaDetalleMovimiento>().movimientoId
                val vm: DetalleMovimientoViewModel = viewModel(factory = EzBoxViewModelFactory.detalle(id))
                DetalleMovimientoScreen(vm, onAtras = { nav.popBackStack() })
            }
        }
    }
}

/** El escáner no queda en la pila: "atrás" desde la vista siguiente vuelve al origen. */
private fun NavHostController.reemplazarEscaner(ruta: Any) {
    navigate(ruta) { popUpTo<RutaEscaner> { inclusive = true } }
}

/** Alto de la barra inferior con su divisor, sin contar la barra de navegación del sistema. */
private val AltoBarra = 81.dp

/**
 * La barra inferior va dentro de cada pestaña y no en el Scaffold: así, al abrir una vista sin barra
 * (escáner, cantidad) la pestaña de abajo no cambia de tamaño en medio de la transición.
 */
@Composable
private fun ConBarra(nav: NavHostController, contenido: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { contenido() }
        BarraInferior(nav)
    }
}

@Composable
private fun BarraInferior(nav: NavHostController) {
    val entrada by nav.currentBackStackEntryAsState()
    val destino = entrada?.destination
    Column {
        HorizontalDivider(color = EzColor.Borde)
        NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
            pestanias.forEach { p ->
                val seleccionada = p.activa(destino)
                NavigationBarItem(
                    selected = seleccionada,
                    onClick = {
                        nav.navigate(p.ruta) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(p.icono, contentDescription = null) },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(p.etiqueta, fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Normal)
                            // Subrayado de la pestaña activa, como en el prototipo.
                            Box(
                                Modifier.padding(top = 4.dp).size(width = 32.dp, height = 3.dp)
                                    .background(if (seleccionada) EzColor.Ciruela else Color.Transparent, RoundedCornerShape(2.dp)),
                            )
                        }
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EzColor.Ciruela,
                        selectedTextColor = EzColor.Ciruela,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = EzColor.TextoSuave,
                        unselectedTextColor = EzColor.TextoSuave,
                    ),
                )
            }
        }
    }
}
