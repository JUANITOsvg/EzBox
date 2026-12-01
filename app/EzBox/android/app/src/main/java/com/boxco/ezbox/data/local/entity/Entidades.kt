package com.boxco.ezbox.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.TipoMovimiento

/** Réplica local del catálogo con el último stock confirmado por el servidor. */
@Entity(tableName = "articulos", indices = [Index(value = ["codigo"], unique = true)])
data class ArticuloEntity(
    @PrimaryKey val id: Long,
    val codigo: String,
    val nombre: String,
    val descripcion: String,
    val stockConfirmado: Int,
    val actualizadoEn: Long,
)

/**
 * Movimiento local: UUID, artículo, tipo, cantidad, usuario, fecha del dispositivo, estado de
 * sincronización, motivo de rechazo y marca de revisión (Almacenamiento local, documento).
 */
@Entity(
    tableName = "movimientos",
    indices = [Index("articuloId"), Index("estado"), Index("usuarioId"), Index("fechaDispositivo")],
)
data class MovimientoEntity(
    @PrimaryKey val id: String,
    val articuloId: Long,
    val usuarioId: Long,
    val usuarioNombre: String,
    val tipo: TipoMovimiento,
    val cantidad: Int,
    val dispositivoId: String,
    val fechaDispositivo: Long,
    val fechaServidor: Long?,
    val estado: EstadoSync,
    val motivoRechazo: String?,
    val requiereRevision: Boolean,
)

data class ArticuloConStockRow(
    @Embedded val articulo: ArticuloEntity,
    val ajustePendiente: Int,
    val cantidadPendientes: Int,
)

data class MovimientoConArticuloRow(
    @Embedded val movimiento: MovimientoEntity,
    val articuloNombre: String?,
    val articuloCodigo: String?,
)
