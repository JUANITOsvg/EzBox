package com.boxco.ezbox.domain.usecase

import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.domain.repository.ArticuloRepository
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.repository.MovimientoRepository
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** RF03: consulta de stock. Funciona siempre contra los datos locales. */
class ConsultarStock(
    private val articulos: ArticuloRepository,
    private val connectivity: ConnectivityObserver,
) {
    fun observar(busqueda: String = ""): Flow<List<StockArticulo>> = articulos.observarStock(busqueda.trim())
    fun observarArticulo(id: Long): Flow<StockArticulo?> = articulos.observarPorId(id)

    /**
     * Busca el código escaneado en el catálogo local. Si no está y hay conexión, consulta
     * GET /articulos/{codigo}, actualiza el catálogo y vuelve a buscar (caso 5 de las reglas).
     */
    suspend fun porCodigo(codigo: String): StockArticulo? {
        val limpio = codigo.trim()
        return articulos.obtenerPorCodigo(limpio)
            ?: if (connectivity.isOnline.value) articulos.buscarEnServidor(limpio) else null
    }
}

/** RF03: historial ordenado por fecha de la operación (más reciente primero). */
class ConsultarHistorial(private val movimientos: MovimientoRepository) {
    operator fun invoke(soloRequiereRevision: Boolean = false): Flow<List<Movimiento>> =
        movimientos.observarHistorial(soloRequiereRevision)

    fun movimiento(id: String): Flow<Movimiento?> = movimientos.observarPorId(id)
    fun ultimoDeArticulo(articuloId: Long): Flow<Movimiento?> = movimientos.observarUltimoDeArticulo(articuloId)
    fun cantidadEntre(usuarioId: Long, desde: Instant, hasta: Instant): Flow<Int> =
        movimientos.observarCantidadEntre(usuarioId, desde, hasta)
    fun cantidadPendientes(): Flow<Int> = movimientos.observarCantidadPendientes()
}
