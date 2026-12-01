package com.boxco.ezbox.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.boxco.ezbox.data.local.entity.MovimientoConArticuloRow
import com.boxco.ezbox.data.local.entity.MovimientoEntity
import kotlinx.coroutines.flow.Flow

private const val SELECT_CON_ARTICULO = """
    SELECT m.*, a.nombre AS articuloNombre, a.codigo AS articuloCodigo
    FROM movimientos m
    LEFT JOIN articulos a ON a.id = m.articuloId
"""

@Dao
interface MovimientoDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(movimiento: MovimientoEntity)

    /** Movimientos descargados del servidor (fuente de verdad). */
    @Upsert
    suspend fun upsertAll(movimientos: List<MovimientoEntity>)

    @Query(
        SELECT_CON_ARTICULO + """
        WHERE (:soloRevision = 0 OR m.requiereRevision = 1)
        ORDER BY m.fechaDispositivo DESC
        """
    )
    fun observarHistorial(soloRevision: Boolean): Flow<List<MovimientoConArticuloRow>>

    @Query(SELECT_CON_ARTICULO + " WHERE m.id = :id")
    fun observarPorId(id: String): Flow<MovimientoConArticuloRow?>

    @Query(SELECT_CON_ARTICULO + " WHERE m.articuloId = :articuloId ORDER BY m.fechaDispositivo DESC LIMIT 1")
    fun observarUltimoDeArticulo(articuloId: Long): Flow<MovimientoConArticuloRow?>

    /** Actividad del operario: sus movimientos (no rechazados) en el rango de fechas. */
    @Query("SELECT COUNT(*) FROM movimientos WHERE usuarioId = :usuarioId AND fechaDispositivo >= :desde AND fechaDispositivo < :hasta AND estado != 'RECHAZADO'")
    fun observarCantidadEntre(usuarioId: Long, desde: Long, hasta: Long): Flow<Int>

    /** Solo se envían los pendientes del usuario con sesión activa (el token identifica al autor). */
    @Query("SELECT * FROM movimientos WHERE estado = 'PENDIENTE' AND usuarioId = :usuarioId ORDER BY fechaDispositivo ASC")
    suspend fun pendientesDeUsuario(usuarioId: Long): List<MovimientoEntity>

    @Query("SELECT COUNT(*) FROM movimientos")
    suspend fun contar(): Int

    @Query("SELECT COUNT(*) FROM movimientos WHERE estado = 'PENDIENTE'")
    fun observarCantidadPendientes(): Flow<Int>

    @Query("UPDATE movimientos SET estado = 'SINCRONIZADO', requiereRevision = :requiereRevision, fechaServidor = :fechaServidor WHERE id = :id")
    suspend fun marcarSincronizado(id: String, requiereRevision: Boolean, fechaServidor: Long?)

    @Query("UPDATE movimientos SET estado = 'RECHAZADO', motivoRechazo = :motivo WHERE id = :id")
    suspend fun marcarRechazado(id: String, motivo: String)
}
