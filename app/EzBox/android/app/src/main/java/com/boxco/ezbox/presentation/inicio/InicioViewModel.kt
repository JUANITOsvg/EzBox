package com.boxco.ezbox.presentation.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.usecase.CerrarSesion
import com.boxco.ezbox.domain.usecase.ConsultarHistorial
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.ZoneId

data class InicioUiState(
    val nombre: String = "",
    val iniciales: String = "",
    val turno: String = "",
    val online: Boolean = true,
    val actividadHoy: Int = 0,
    val pendientes: Int = 0,
    val requiereReautenticacion: Boolean = false,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class InicioViewModel(
    auth: AuthRepository,
    consultarHistorial: ConsultarHistorial,
    connectivity: ConnectivityObserver,
    private val cerrarSesionUseCase: CerrarSesion,
    clock: Clock,
) : ViewModel() {

    private val ahora = clock.instant().atZone(ZoneId.systemDefault())
    private val inicioDelDia = ahora.toLocalDate().atStartOfDay(ahora.zone)

    val ui: StateFlow<InicioUiState> = combine(
        auth.sesion,
        auth.requiereReautenticacion,
        connectivity.isOnline,
        // Actividad de hoy del operario con sesión (no incluye movimientos de otros dispositivos).
        auth.sesion.flatMapLatest { s ->
            if (s == null) flowOf(0)
            else consultarHistorial.cantidadEntre(s.usuarioId, inicioDelDia.toInstant(), inicioDelDia.plusDays(1).toInstant())
        },
        consultarHistorial.cantidadPendientes(),
    ) { sesion, reauth, online, hoy, pendientes ->
        val nombre = sesion?.nombre.orEmpty()
        InicioUiState(
            nombre = nombre.substringBefore(' '),
            iniciales = nombre.filter { it.isLetter() }.take(2).uppercase(),
            turno = turno(ahora.hour),
            online = online,
            actividadHoy = hoy,
            pendientes = pendientes,
            requiereReautenticacion = reauth,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState(turno = turno(ahora.hour)))

    fun cerrarSesion() {
        viewModelScope.launch { cerrarSesionUseCase() }
    }

    private fun turno(hora: Int) = when (hora) {
        in 6..13 -> "mañana"
        in 14..21 -> "tarde"
        else -> "noche"
    }
}
