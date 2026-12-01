package com.boxco.ezbox.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.model.Sesion
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.repository.MovimientoRepository
import com.boxco.ezbox.domain.repository.SyncRepository
import com.boxco.ezbox.domain.usecase.CerrarSesion
import com.boxco.ezbox.domain.usecase.SincronizarMovimientos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

data class EstadoApp(
    val cargando: Boolean = true,
    val sesion: Sesion? = null,
    val requiereReautenticacion: Boolean = false,
    val offline: Boolean = false,
    val pendientes: Int = 0,
    val ultimaSincronizacion: Instant? = null,
)

/** Estado global: decide si mostrar Login o Menú (RF01) y alimenta el indicador offline. */
class SesionViewModel(
    auth: AuthRepository,
    movimientos: MovimientoRepository,
    sync: SyncRepository,
    connectivity: ConnectivityObserver,
    private val sincronizar: SincronizarMovimientos,
    private val cerrarSesionUseCase: CerrarSesion,
    private val aperturaApp: java.time.Instant = java.time.Instant.now(),
) : ViewModel() {

    val estado: StateFlow<EstadoApp> = combine(
        auth.sesionLista,
        auth.requiereReautenticacion,
        connectivity.isOnline,
        movimientos.observarCantidadPendientes(),
        sync.ultimaSincronizacionFlow,
    ) { sesion, reauth, online, pendientes, ultima ->
        // RF01: al abrir la app se conserva la sesión mientras el token no haya vencido.
        // Si vence durante el uso, el trabajo local sigue y solo la sincronización pide reingresar.
        val vigente = sesion?.takeIf { !it.vencida(aperturaApp) }
        EstadoApp(false, vigente, reauth, !online, pendientes, ultima)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoApp())

    fun sincronizarAhora() = sincronizar.enSegundoPlano()

    fun cerrarSesion() {
        viewModelScope.launch { cerrarSesionUseCase() }
    }
}
