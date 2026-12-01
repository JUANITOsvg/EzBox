package com.boxco.ezbox.presentation.historial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.usecase.ConsultarHistorial
import com.boxco.ezbox.domain.usecase.SincronizarMovimientos
import com.boxco.ezbox.presentation.mensajeSync
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistorialUiState(
    val cargando: Boolean = true,
    val soloRevision: Boolean = false,
    val movimientos: List<Movimiento> = emptyList(),
    val pendientes: Int = 0,
    val online: Boolean = true,
    val sincronizando: Boolean = false,
    val mensaje: String? = null,
)

private data class EstadoSyncUi(val sincronizando: Boolean = false, val mensaje: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModel(
    private val consultarHistorial: ConsultarHistorial,
    connectivity: ConnectivityObserver,
    private val sincronizar: SincronizarMovimientos,
) : ViewModel() {

    private val soloRevision = MutableStateFlow(false)
    private val sync = MutableStateFlow(EstadoSyncUi())

    val ui: StateFlow<HistorialUiState> = combine(
        soloRevision.flatMapLatest { filtro -> consultarHistorial(filtro).map { filtro to it } },
        consultarHistorial.cantidadPendientes(),
        connectivity.isOnline,
        sync,
    ) { (filtro, lista), pendientes, online, s ->
        HistorialUiState(false, filtro, lista, pendientes, online, s.sincronizando, s.mensaje)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialUiState())

    fun alternarFiltroRevision() = soloRevision.update { !it }

    fun sincronizarAhora() {
        if (sync.value.sincronizando) return
        sync.value = EstadoSyncUi(sincronizando = true)
        viewModelScope.launch {
            val r = sincronizar()
            if (r !is com.boxco.ezbox.domain.model.ResultadoSync.Exito) sincronizar.enSegundoPlano()
            sync.value = EstadoSyncUi(mensaje = mensajeSync(r))
        }
    }

    fun mensajeMostrado() = sync.update { it.copy(mensaje = null) }
}

data class DetalleUiState(val cargando: Boolean = true, val movimiento: Movimiento? = null)

class DetalleMovimientoViewModel(consultarHistorial: ConsultarHistorial, movimientoId: String) : ViewModel() {
    val ui: StateFlow<DetalleUiState> = consultarHistorial.movimiento(movimientoId)
        .map { DetalleUiState(false, it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleUiState())
}
