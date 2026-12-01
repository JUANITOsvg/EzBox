package com.boxco.ezbox.data.repository

import com.boxco.ezbox.data.local.entity.ArticuloConStockRow
import com.boxco.ezbox.data.local.entity.ArticuloEntity
import com.boxco.ezbox.data.local.entity.MovimientoConArticuloRow
import com.boxco.ezbox.data.local.entity.MovimientoEntity
import com.boxco.ezbox.data.remote.ArticuloDto
import com.boxco.ezbox.data.remote.Fechas
import com.boxco.ezbox.data.remote.MovimientoDto
import com.boxco.ezbox.data.remote.MovimientoServidorDto
import com.boxco.ezbox.domain.model.Articulo
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.domain.model.TipoMovimiento
import java.time.Instant

internal fun ArticuloEntity.aDominio() = Articulo(
    id = id, codigo = codigo, nombre = nombre, descripcion = descripcion,
    stockConfirmado = stockConfirmado, actualizadoEn = Instant.ofEpochMilli(actualizadoEn),
)

internal fun ArticuloConStockRow.aDominio() = StockArticulo(
    articulo = articulo.aDominio(),
    ajustePendiente = ajustePendiente,
    movimientosPendientes = cantidadPendientes,
)

internal fun MovimientoConArticuloRow.aDominio() = with(movimiento) {
    Movimiento(
        id = id, articuloId = articuloId, usuarioId = usuarioId, usuarioNombre = usuarioNombre,
        tipo = tipo, cantidad = cantidad, dispositivoId = dispositivoId,
        fechaDispositivo = Instant.ofEpochMilli(fechaDispositivo), estado = estado,
        motivoRechazo = motivoRechazo, requiereRevision = requiereRevision,
        fechaServidor = fechaServidor?.let(Instant::ofEpochMilli),
        articuloNombre = articuloNombre, articuloCodigo = articuloCodigo,
    )
}

internal fun Movimiento.aEntidad() = MovimientoEntity(
    id = id, articuloId = articuloId, usuarioId = usuarioId, usuarioNombre = usuarioNombre,
    tipo = tipo, cantidad = cantidad, dispositivoId = dispositivoId,
    fechaDispositivo = fechaDispositivo.toEpochMilli(), fechaServidor = fechaServidor?.toEpochMilli(),
    estado = estado, motivoRechazo = motivoRechazo, requiereRevision = requiereRevision,
)

internal fun MovimientoEntity.aDto() = MovimientoDto(
    id = id, articuloId = articuloId, tipo = tipo.name, cantidad = cantidad,
    fechaDispositivo = Fechas.aIso(Instant.ofEpochMilli(fechaDispositivo)),
)

internal fun ArticuloDto.aEntidad() = ArticuloEntity(
    id = id, codigo = codigo, nombre = nombre, descripcion = descripcion,
    stockConfirmado = stockActual, actualizadoEn = Fechas.desdeIso(actualizadoEn).toEpochMilli(),
)

internal fun MovimientoServidorDto.aEntidadOrNull(): MovimientoEntity? {
    val tipoMov = TipoMovimiento.entries.firstOrNull { it.name == tipo } ?: return null
    return MovimientoEntity(
        id = id, articuloId = articuloId, usuarioId = usuarioId, usuarioNombre = usuarioNombre,
        tipo = tipoMov, cantidad = cantidad, dispositivoId = dispositivoId,
        fechaDispositivo = Fechas.desdeIso(fechaDispositivo).toEpochMilli(),
        fechaServidor = Fechas.desdeIso(fechaServidor).toEpochMilli(),
        estado = EstadoSync.SINCRONIZADO, motivoRechazo = null, requiereRevision = requiereRevision,
    )
}
