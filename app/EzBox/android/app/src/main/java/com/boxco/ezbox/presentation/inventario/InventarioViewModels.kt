package com.boxco.ezbox.presentation.inventario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.repository.SyncRepository
import com.boxco.ezbox.domain.usecase.ConsultarHistorial
import com.boxco.ezbox.domain.usecase.ConsultarStock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Instant

// ---------- Inventario (Buscar stock) ----------

data class InventarioUiState(
    val busqueda: String = "",
    val articulos: List<StockArticulo> = emptyList(),
    val ultimaSincronizacion: Instant? = null,
    val cargando: Boolean = true,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class InventarioViewModel(consultarStock: ConsultarStock, sync: SyncRepository) : ViewModel() {

    private val busqueda = MutableStateFlow("")

    val ui: StateFlow<InventarioUiState> = combine(
        busqueda,
        busqueda.debounce { if (it.isEmpty()) 0L else 200L }.flatMapLatest { consultarStock.observar(it) },
        sync.ultimaSincronizacionFlow,
    ) { q, lista, ultima -> InventarioUiState(q, lista, ultima, cargando = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InventarioUiState())

    fun onBusqueda(valor: String) {
        busqueda.value = valor
    }
}

// ---------- Ficha del artículo (Conteo rápido e Información del producto) ----------

data class FichaUiState(
    val cargando: Boolean = true,
    val articulo: StockArticulo? = null,
    val ultimoMovimiento: Movimiento? = null,
    val ultimaSincronizacion: Instant? = null,
    val online: Boolean = true,
)

/** Mismo estado para Conteo rápido e Información del producto: solo cambia la presentación. */
class FichaArticuloViewModel(
    articuloId: Long,
    consultarStock: ConsultarStock,
    consultarHistorial: ConsultarHistorial,
    sync: SyncRepository,
    connectivity: ConnectivityObserver,
) : ViewModel() {

    val ui: StateFlow<FichaUiState> = combine(
        consultarStock.observarArticulo(articuloId),
        consultarHistorial.ultimoDeArticulo(articuloId),
        sync.ultimaSincronizacionFlow,
        connectivity.isOnline,
    ) { articulo, ultimo, ultimaSync, online ->
        FichaUiState(false, articulo, ultimo, ultimaSync, online)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FichaUiState())
}
