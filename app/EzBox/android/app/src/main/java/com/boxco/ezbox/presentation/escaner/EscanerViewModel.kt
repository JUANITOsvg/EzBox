package com.boxco.ezbox.presentation.escaner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.usecase.ConsultarStock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Para qué se abrió el escáner. Define a qué vista se sigue después de la lectura. */
enum class ModoEscaner(val titulo: String) {
    INGRESO("Escanear ingreso"),
    EGRESO("Escanear egreso"),
    CONSULTA("Consultar stock"),
}

sealed interface EventoEscaner {
    data class Encontrado(val articuloId: Long) : EventoEscaner
}

data class EscanerUiState(
    val buscando: Boolean = false,
    /** Código leído que no está en el catálogo local ni en el servidor: no se registra el movimiento. */
    val noRegistrado: String? = null,
    val errorLectura: Boolean = false,
)

class EscanerViewModel(
    private val consultarStock: ConsultarStock,
    val modo: ModoEscaner,
) : ViewModel() {

    private val _ui = MutableStateFlow(EscanerUiState())
    val ui: StateFlow<EscanerUiState> = _ui.asStateFlow()

    private val _eventos = Channel<EventoEscaner>(Channel.BUFFERED)
    val eventos: Flow<EventoEscaner> = _eventos.receiveAsFlow()

    private var resuelto = false

    fun onCodigo(codigo: String) {
        val limpio = codigo.trim()
        if (limpio.isEmpty() || resuelto || _ui.value.buscando || _ui.value.noRegistrado != null) return
        _ui.update { it.copy(buscando = true, errorLectura = false) }
        viewModelScope.launch {
            // Catálogo local; si no está y hay conexión, GET /articulos/{codigo} (caso 5 de las reglas).
            val articulo = consultarStock.porCodigo(limpio)
            if (articulo != null) {
                resuelto = true
                _eventos.send(EventoEscaner.Encontrado(articulo.articulo.id))
            } else {
                _ui.update { it.copy(noRegistrado = limpio) }
            }
            _ui.update { it.copy(buscando = false) }
        }
    }

    fun onErrorLectura() = _ui.update { it.copy(errorLectura = true) }

    /** "Escanear de nuevo": vuelve a aceptar lecturas sin perder la operación en curso. */
    fun reintentar() = _ui.update { EscanerUiState() }
}
