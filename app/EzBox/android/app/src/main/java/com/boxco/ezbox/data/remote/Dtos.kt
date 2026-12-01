package com.boxco.ezbox.data.remote

import kotlinx.serialization.Serializable

// Contrato del documento ("Contrato de sincronización"). Las fechas viajan en ISO-8601
// con zona horaria, por ejemplo "2026-11-27T14:03:11-03:00".

@Serializable
data class LoginRequest(val email: String, val password: String)

/** expiraEn: vigencia del token en segundos. El id y el nombre del usuario vienen dentro del JWT. */
@Serializable
data class LoginResponse(val token: String, val expiraEn: Long)

@Serializable
data class ArticuloDto(
    val id: Long,
    val codigo: String,
    val nombre: String,
    val descripcion: String = "",
    val stockActual: Int,
    val actualizadoEn: String,
)

/** Movimiento enviado. No lleva usuario: el servidor lo toma del token. */
@Serializable
data class MovimientoDto(
    val id: String,
    val articuloId: Long,
    val tipo: String,
    val cantidad: Int,
    val fechaDispositivo: String,
)

@Serializable
data class LoteMovimientosRequest(val dispositivoId: String, val movimientos: List<MovimientoDto>)

@Serializable
data class ResultadoMovimientoDto(
    val id: String,
    /** ACEPTADO | DUPLICADO | RECHAZADO */
    val estado: String,
    val requiereRevision: Boolean = false,
    /** Solo en RECHAZADO: ARTICULO_INEXISTENTE | CANTIDAD_INVALIDA | TIPO_INVALIDO */
    val motivo: String? = null,
)

@Serializable
data class LoteMovimientosResponse(val resultados: List<ResultadoMovimientoDto>)

/** Elemento del historial (GET /movimientos). */
@Serializable
data class MovimientoServidorDto(
    val id: String,
    val articuloId: Long,
    val articuloCodigo: String = "",
    val articuloNombre: String = "",
    val usuarioId: Long,
    val usuarioNombre: String,
    val tipo: String,
    val cantidad: Int,
    val dispositivoId: String,
    val fechaDispositivo: String,
    val fechaServidor: String,
    val requiereRevision: Boolean,
)

object EstadoServidor {
    const val ACEPTADO = "ACEPTADO"
    const val DUPLICADO = "DUPLICADO"
    const val RECHAZADO = "RECHAZADO"
}

/** Texto para el operario según el código de rechazo del servidor. */
fun textoMotivoRechazo(codigo: String?): String = when (codigo) {
    "ARTICULO_INEXISTENTE" -> "Artículo inexistente en el servidor"
    "CANTIDAD_INVALIDA" -> "Cantidad inválida"
    "TIPO_INVALIDO" -> "Tipo de movimiento inválido"
    null -> "Rechazado por el servidor"
    else -> codigo
}
