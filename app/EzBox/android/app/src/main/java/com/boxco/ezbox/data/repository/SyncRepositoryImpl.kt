package com.boxco.ezbox.data.repository

import androidx.room.withTransaction
import com.boxco.ezbox.data.local.AppDatabase
import com.boxco.ezbox.data.local.prefs.PreferenciasStore
import com.boxco.ezbox.data.remote.EstadoServidor
import com.boxco.ezbox.data.remote.LoteMovimientosRequest
import com.boxco.ezbox.data.remote.NoAutorizadoException
import com.boxco.ezbox.data.remote.RemoteDataSource
import com.boxco.ezbox.data.remote.ResultadoMovimientoDto
import com.boxco.ezbox.data.remote.ServidorException
import com.boxco.ezbox.data.remote.textoMotivoRechazo
import com.boxco.ezbox.data.sync.SyncScheduler
import com.boxco.ezbox.domain.model.ResultadoSync
import com.boxco.ezbox.domain.model.ResumenSync
import com.boxco.ezbox.domain.repository.SyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.Clock
import java.time.Instant

/**
 * Circuito de sincronización (RF04, "Recuperación de conexión"):
 * 1. Envía en lotes los PENDIENTES del usuario con sesión activa (POST /movimientos).
 * 2. Descarga catálogo y stock, y movimientos de otros dispositivos, modificados desde la última vez.
 * 3. Aplica todo en UNA transacción de Room, así el stock mostrado no "salta".
 *
 * Un movimiento solo deja de estar PENDIENTE cuando el servidor lo confirma. Si algo falla,
 * queda pendiente y se reenvía; el UUID evita duplicados (respuesta DUPLICADO).
 */
class SyncRepositoryImpl(
    private val db: AppDatabase,
    private val remote: RemoteDataSource,
    private val prefs: PreferenciasStore,
    private val scheduler: SyncScheduler,
    private val clock: Clock = Clock.systemUTC(),
) : SyncRepository {

    private val movimientoDao = db.movimientoDao()
    private val articuloDao = db.articuloDao()
    private val mutex = Mutex()

    override val ultimaSincronizacionFlow: Flow<Instant?> = prefs.ultimaSincronizacion
    override suspend fun ultimaSincronizacion(): Instant? = prefs.ultimaSincronizacion.first()
    override fun programarSincronizacion() = scheduler.sincronizarAhora()

    override suspend fun sincronizar(): ResultadoSync = mutex.withLock {
        val sesion = prefs.sesionActual() ?: return@withLock ResultadoSync.SinSesion
        val resultados = mutableListOf<ResultadoMovimientoDto>()

        try {
            val dispositivoId = prefs.dispositivoId()
            val pendientes = movimientoDao.pendientesDeUsuario(sesion.usuarioId)
            for (lote in pendientes.chunked(TAMANO_LOTE)) {
                resultados += remote.enviarMovimientos(LoteMovimientosRequest(dispositivoId, lote.map { it.aDto() }))
            }

            val (cursorGuardadoArticulos, cursorGuardadoMovimientos) = prefs.cursores()
            // Si la base local está vacía (primera instalación o base recreada por una migración),
            // se descarga todo aunque DataStore conserve un cursor de una sincronización anterior.
            val cursorArticulos = cursorGuardadoArticulos.takeIf { articuloDao.contar() > 0 }
            val cursorMovimientos = cursorGuardadoMovimientos.takeIf { movimientoDao.contar() > 0 }
            // Se pide con un pequeño solapamiento: una transacción que confirmó tarde con una marca
            // de tiempo anterior no queda afuera. Lo que llega repetido se sobrescribe sin efecto.
            val articulos = remote.articulos(cursorArticulos?.let { Instant.ofEpochMilli(it - SOLAPAMIENTO_MS) })
            val movimientosServidor = remote.movimientos(cursorMovimientos?.let { Instant.ofEpochMilli(it - SOLAPAMIENTO_MS) })
            val entidadesArticulos = articulos.map { it.aEntidad() }
            val entidadesMovimientos = movimientosServidor.mapNotNull { it.aEntidadOrNull() }

            db.withTransaction {
                aplicarResultados(resultados)
                articuloDao.upsertAll(entidadesArticulos)
                movimientoDao.upsertAll(entidadesMovimientos)
            }
            prefs.guardarSincronizacion(
                momento = clock.instant(),
                cursorArticulos = entidadesArticulos.maxOfOrNull { it.actualizadoEn } ?: cursorArticulos,
                cursorMovimientos = entidadesMovimientos.mapNotNull { it.fechaServidor }.maxOrNull() ?: cursorMovimientos,
            )
            ResultadoSync.Exito(resumir(resultados))
        } catch (e: NoAutorizadoException) {
            persistirParciales(resultados)
            prefs.marcarReautenticacion(true)
            ResultadoSync.SesionVencida
        } catch (e: IOException) {
            persistirParciales(resultados)
            ResultadoSync.ErrorRed(e.message)
        } catch (e: ServidorException) {
            persistirParciales(resultados)
            ResultadoSync.ErrorServidor(e.codigo, e.message)
        }
    }

    /** Si los lotes llegaron pero falló la descarga posterior, igual se registran las confirmaciones. */
    private suspend fun persistirParciales(resultados: List<ResultadoMovimientoDto>) {
        if (resultados.isNotEmpty()) db.withTransaction { aplicarResultados(resultados) }
    }

    private suspend fun aplicarResultados(resultados: List<ResultadoMovimientoDto>) {
        for (r in resultados) {
            when (r.estado) {
                // La marca «requiere revisión» que asigna el servidor se guarda en el dispositivo.
                EstadoServidor.ACEPTADO, EstadoServidor.DUPLICADO ->
                    movimientoDao.marcarSincronizado(r.id, r.requiereRevision, null)
                EstadoServidor.RECHAZADO ->
                    movimientoDao.marcarRechazado(r.id, textoMotivoRechazo(r.motivo))
                else -> Unit // Estado desconocido: queda PENDIENTE y se reintenta.
            }
        }
    }

    private fun resumir(r: List<ResultadoMovimientoDto>) = ResumenSync(
        enviados = r.size,
        aceptados = r.count { it.estado == EstadoServidor.ACEPTADO },
        duplicados = r.count { it.estado == EstadoServidor.DUPLICADO },
        rechazados = r.count { it.estado == EstadoServidor.RECHAZADO },
        conRevision = r.count { it.requiereRevision && it.estado != EstadoServidor.RECHAZADO },
    )

    private companion object {
        const val TAMANO_LOTE = 50
        const val SOLAPAMIENTO_MS = 5_000L
    }
}
