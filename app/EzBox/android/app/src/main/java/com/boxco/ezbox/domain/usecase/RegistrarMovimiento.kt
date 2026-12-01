package com.boxco.ezbox.domain.usecase

import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.ResultadoRegistro
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.domain.repository.ArticuloRepository
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.DispositivoProvider
import com.boxco.ezbox.domain.repository.MovimientoRepository
import com.boxco.ezbox.domain.repository.SyncRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.util.UUID

/**
 * RF02 / RF04. Regla del egreso: se bloquea un egreso mayor al stock que conoce el
 * dispositivo (último confirmado + pendientes). Se guarda SIEMPRE primero en Room como PENDIENTE.
 */
class RegistrarMovimiento(
    private val articulos: ArticuloRepository,
    private val movimientos: MovimientoRepository,
    private val auth: AuthRepository,
    private val sync: SyncRepository,
    private val dispositivo: DispositivoProvider,
    private val clock: Clock = Clock.systemUTC(),
    private val generarId: () -> String = { UUID.randomUUID().toString() },
) {
    private val mutex = Mutex()

    suspend operator fun invoke(articuloId: Long, tipo: TipoMovimiento, cantidadTexto: String): ResultadoRegistro {
        val sesion = auth.sesionActual() ?: return ResultadoRegistro.SinSesion
        val cantidad = validarCantidad(cantidadTexto) ?: return ResultadoRegistro.CantidadInvalida()

        val resultado = mutex.withLock {
            val stock = articulos.obtenerPorId(articuloId)
                ?: return@withLock ResultadoRegistro.ArticuloNoRegistrado

            if (tipo == TipoMovimiento.EGRESO && cantidad > stock.stockMostrado) {
                return@withLock ResultadoRegistro.StockInsuficiente(
                    disponible = stock.stockMostrado,
                    ultimaSincronizacion = sync.ultimaSincronizacion(),
                )
            }

            val movimiento = Movimiento(
                id = generarId(),
                articuloId = articuloId,
                usuarioId = sesion.usuarioId,
                usuarioNombre = sesion.nombre,
                tipo = tipo,
                cantidad = cantidad,
                dispositivoId = dispositivo.dispositivoId(),
                fechaDispositivo = clock.instant(),
                estado = EstadoSync.PENDIENTE,
                articuloNombre = stock.articulo.nombre,
                articuloCodigo = stock.articulo.codigo,
            )
            movimientos.guardar(movimiento)
            ResultadoRegistro.Registrado(movimiento, stock.stockMostrado + movimiento.cantidadConSigno)
        }

        if (resultado is ResultadoRegistro.Registrado) sync.programarSincronizacion()
        return resultado
    }

    companion object {
        /** Cantidad entera positiva. Rechaza vacío, 0, negativos y decimales ("2,5", "2.5"). */
        fun validarCantidad(texto: String): Int? {
            val t = texto.trim()
            if (t.isEmpty() || !t.all { it.isDigit() }) return null
            return t.toIntOrNull()?.takeIf { it > 0 }
        }
    }
}
