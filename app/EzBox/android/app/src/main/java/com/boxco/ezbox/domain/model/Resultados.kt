package com.boxco.ezbox.domain.model

import java.time.Instant

sealed interface ResultadoRegistro {
    data class Registrado(val movimiento: Movimiento, val stockResultante: Int) : ResultadoRegistro
    data object SinSesion : ResultadoRegistro
    data object ArticuloNoRegistrado : ResultadoRegistro
    data class CantidadInvalida(
        val mensaje: String = "La cantidad debe ser un número entero mayor que 0",
    ) : ResultadoRegistro
    /** RF02: egreso mayor al stock mostrado. Se informa stock disponible y última sincronización. */
    data class StockInsuficiente(val disponible: Int, val ultimaSincronizacion: Instant?) : ResultadoRegistro
}

sealed interface ResultadoLogin {
    data class Exito(val sesion: Sesion) : ResultadoLogin
    /** Credenciales inválidas o usuario inactivo (401). */
    data object CredencialesInvalidas : ResultadoLogin
    /** Sin conexión con el servidor: el inicio de sesión requiere conexión. */
    data object RequiereConexion : ResultadoLogin
    data class Error(val mensaje: String) : ResultadoLogin
}

data class ResumenSync(
    val enviados: Int = 0,
    val aceptados: Int = 0,
    val duplicados: Int = 0,
    val rechazados: Int = 0,
    val conRevision: Int = 0,
)

sealed interface ResultadoSync {
    data class Exito(val resumen: ResumenSync) : ResultadoSync
    data object SinSesion : ResultadoSync
    /** El servidor respondió 401: los movimientos siguen PENDIENTES hasta reingresar. */
    data object SesionVencida : ResultadoSync
    data class ErrorRed(val mensaje: String?) : ResultadoSync
    data class ErrorServidor(val codigo: Int, val mensaje: String?) : ResultadoSync
}
