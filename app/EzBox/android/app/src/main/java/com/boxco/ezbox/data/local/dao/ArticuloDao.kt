package com.boxco.ezbox.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.boxco.ezbox.data.local.entity.ArticuloConStockRow
import com.boxco.ezbox.data.local.entity.ArticuloEntity
import kotlinx.coroutines.flow.Flow

/** stock mostrado = stockConfirmado + suma con signo de los movimientos PENDIENTES. */
private const val SELECT_CON_STOCK = """
    SELECT a.*,
        COALESCE(SUM(CASE
            WHEN m.tipo = 'INGRESO' THEN m.cantidad
            WHEN m.tipo = 'EGRESO' THEN -m.cantidad
            ELSE 0 END), 0) AS ajustePendiente,
        COUNT(m.id) AS cantidadPendientes
    FROM articulos a
    LEFT JOIN movimientos m ON m.articuloId = a.id AND m.estado = 'PENDIENTE'
"""

@Dao
interface ArticuloDao {

    @Query(
        SELECT_CON_STOCK + """
        WHERE (:busqueda = ''
            OR a.nombre LIKE '%' || :busqueda || '%'
            OR a.descripcion LIKE '%' || :busqueda || '%'
            OR a.codigo LIKE '%' || :busqueda || '%')
        GROUP BY a.id
        ORDER BY a.nombre COLLATE NOCASE
        """
    )
    fun observarConStock(busqueda: String): Flow<List<ArticuloConStockRow>>

    @Query(SELECT_CON_STOCK + " WHERE a.id = :id GROUP BY a.id")
    fun observarPorId(id: Long): Flow<ArticuloConStockRow?>

    @Query(SELECT_CON_STOCK + " WHERE a.id = :id GROUP BY a.id")
    suspend fun obtenerPorId(id: Long): ArticuloConStockRow?

    @Query(SELECT_CON_STOCK + " WHERE a.codigo = :codigo GROUP BY a.id")
    suspend fun obtenerPorCodigo(codigo: String): ArticuloConStockRow?

    @Query("SELECT COUNT(*) FROM articulos")
    suspend fun contar(): Int

    @Upsert
    suspend fun upsertAll(articulos: List<ArticuloEntity>)
}
