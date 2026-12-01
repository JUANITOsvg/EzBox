package com.boxco.ezbox.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.usecase.IniciarSesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
)

/** Al iniciar sesión, EzBoxRaiz detecta la sesión y muestra Inicio: no hace falta navegar. */
class LoginViewModel(private val iniciarSesion: IniciarSesion) : ViewModel() {

    private val _ui = MutableStateFlow(LoginUiState())
    val ui: StateFlow<LoginUiState> = _ui.asStateFlow()

    fun onEmail(valor: String) = _ui.update { it.copy(email = valor.trim().take(160), error = null) }
    fun onPassword(valor: String) = _ui.update { it.copy(password = valor, error = null) }

    fun ingresar() {
        val actual = _ui.value
        if (actual.cargando) return
        _ui.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val r = iniciarSesion(actual.email, actual.password)
            _ui.update {
                when (r) {
                    is ResultadoLogin.Exito -> it.copy(cargando = false, password = "")
                    ResultadoLogin.CredencialesInvalidas -> it.copy(cargando = false, error = "Correo o contraseña incorrectos, o usuario inactivo")
                    ResultadoLogin.RequiereConexion -> it.copy(
                        cargando = false,
                        error = "Se requiere conexión con el servidor para iniciar sesión",
                    )
                    is ResultadoLogin.Error -> it.copy(cargando = false, error = r.mensaje)
                }
            }
        }
    }
}
