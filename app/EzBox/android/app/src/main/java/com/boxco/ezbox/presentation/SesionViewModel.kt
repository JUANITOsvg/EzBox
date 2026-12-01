package com.boxco.ezbox.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.model.Sesion
import com.boxco.ezbox.domain.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Instant

data class EstadoApp(
    val cargando: Boolean = true,
    val sesion: Sesion? = null,
)

/** Estado global: decide si mostrar Login o Menú (RF01). */
class SesionViewModel(
    auth: AuthRepository,
    private val aperturaApp: Instant = Instant.now(),
) : ViewModel() {

    val estado: StateFlow<EstadoApp> = auth.sesionLista.map { sesion ->
        // RF01: al abrir la app se conserva la sesión mientras el token no haya vencido.
        // Si vence durante el uso, el trabajo local sigue y solo la sincronización pide reingresar.
        EstadoApp(cargando = false, sesion = sesion?.takeIf { !it.vencida(aperturaApp) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoApp())
}
