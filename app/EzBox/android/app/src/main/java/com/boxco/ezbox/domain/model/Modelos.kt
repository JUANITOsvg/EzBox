package com.boxco.ezbox.domain.model

import java.time.Instant

enum class TipoMovimiento(val etiqueta: String) { INGRESO("Ingreso"), EGRESO("Egreso") }

/** Estados de un movimiento en el dispositivo (Estrategia Offline First). */
enum class EstadoSync { PENDIENTE, SINCRONIZADO, RECHAZADO }

/** Artículo del catálogo (entidad Artículo del documento). */
data class Articulo(
    val id: Long,
    /** Código único: código de barras, QR o SKU. */
    val codigo: String,
    val nombre: String,
    val descripcion: String,
    /** Último stock confirmado por el servidor (stockActual). */
    val stockConfirmado: Int,
    val actualizadoEn: Instant? = null,
)

/**
 * Stock mostrado en el dispositivo: último stock confirmado por el servidor
 * más la suma de los movimientos PENDIENTES del propio dispositivo.
 * Es una estimación: el stock definitivo lo determina el servidor.
 */
data class StockArticulo(
    val articulo: Articulo,
    val ajustePendiente: Int,
    val movimientosPendientes: Int,
) {
    val stockMostrado: Int get() = articulo.stockConfirmado + ajustePendiente
    val incluyePendientes: Boolean get() = movimientosPendientes > 0
}

/** Movimiento (entidad Movimiento del documento) más su estado local de sincronización. */
data class Movimiento(
    /** UUID generado en el dispositivo: vuelve idempotente el envío. */
    val id: String,
    val articuloId: Long,
    val usuarioId: Long,
    val usuarioNombre: String,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val dispositivoId: String,
    val fechaDispositivo: Instant,
    val estado: EstadoSync,
    val motivoRechazo: String? = null,
    val requiereRevision: Boolean = false,
    /** Fecha de recepción asignada por el servidor. */
    val fechaServidor: Instant? = null,
    val articuloNombre: String? = null,
    val articuloCodigo: String? = null,
) {
    val cantidadConSigno: Int get() = if (tipo == TipoMovimiento.INGRESO) cantidad else -cantidad
}

/** Sesión emitida por el servidor: el token JWT y los datos que trae (id y nombre del usuario). */
data class Sesion(
    val usuarioId: Long,
    val nombre: String,
    val token: String,
    val expiraEn: Instant,
) {
    fun vencida(ahora: Instant): Boolean = !ahora.isBefore(expiraEn)
}
