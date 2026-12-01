package com.boxco.ezbox.presentation.cantidad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.model.ResultadoRegistro
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.usecase.ConsultarStock
import com.boxco.ezbox.domain.usecase.RegistrarMovimiento
import com.boxco.ezbox.presentation.formatearFecha
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CantidadUiState(
    val tipo: TipoMovimiento,
    val cargando: Boolean = true,
    val articulo: StockArticulo? = null,
    val cantidad: String = "",
    val guardando: Boolean = false,
    val error: String? = null,
    val online: Boolean = true,
)

private data class Formulario(val cantidad: String = "", val guardando: Boolean = false, val error: String? = null)

/**
 * Vista "Cantidad". RNF02: el flujo previsto es elegir ingreso o egreso, escanear, indicar la
 * cantidad y confirmar (4 interacciones). El campo arranca vacío: indicar la cantidad es un paso
 * explícito, y una cantidad vacía se rechaza con error de validación (P02).
 */
class CantidadViewModel(
    private val articuloId: Long,
    private val tipo: TipoMovimiento,
    consultarStock: ConsultarStock,
    private val registrarMovimiento: RegistrarMovimiento,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    private val form = MutableStateFlow(Formulario())

    private val _registrado = Channel<String>(Channel.BUFFERED)
    /** Mensaje para el snackbar; la vista vuelve al menú al recibirlo. */
    val registrado: Flow<String> = _registrado.receiveAsFlow()

    val ui: StateFlow<CantidadUiState> = combine(
        consultarStock.observarArticulo(articuloId), form, connectivity.isOnline,
    ) { articulo, f, online ->
        CantidadUiState(tipo, false, articulo, f.cantidad, f.guardando, f.error, online)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CantidadUiState(tipo))

    fun onCantidad(valor: String) = form.update { it.copy(cantidad = valor.take(6), error = null) }

    fun sumar() = form.update { it.copy(cantidad = (actual(it) + 1).toString(), error = null) }

    fun restar() = form.update { it.copy(cantidad = (actual(it) - 1).coerceAtLeast(1).toString(), error = null) }

    fun confirmar() {
        val f = form.value
        if (f.guardando) return
        form.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val error = when (val r = registrarMovimiento(articuloId, tipo, f.cantidad)) {
                is ResultadoRegistro.Registrado -> {
                    val sufijo = if (ui.value.online) "" else " · Modo Offline - Guardando en dispositivo"
                    _registrado.send("${tipo.etiqueta} de ${r.movimiento.cantidad} registrado. Stock: ${r.stockResultante}$sufijo")
                    null
                }
                is ResultadoRegistro.CantidadInvalida -> r.mensaje
                is ResultadoRegistro.StockInsuficiente ->
                    "Stock insuficiente. Disponible: ${r.disponible}. Última sincronización: ${formatearFecha(r.ultimaSincronizacion)}"
                ResultadoRegistro.ArticuloNoRegistrado -> "Artículo no registrado"
                ResultadoRegistro.SinSesion -> "Iniciá sesión para registrar movimientos"
            }
            form.update { it.copy(guardando = false, error = error) }
        }
    }

    private fun actual(f: Formulario) = f.cantidad.trim().toIntOrNull() ?: 0
}
