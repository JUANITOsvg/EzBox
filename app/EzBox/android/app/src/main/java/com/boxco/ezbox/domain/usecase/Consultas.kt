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
        val variantes = variantesCodigo(codigo)
        return variantes.firstNotNullOfOrNull { articulos.obtenerPorCodigo(it) }
            ?: if (connectivity.isOnline.value) variantes.firstNotNullOfOrNull { articulos.buscarEnServidor(it) } else null
    }
}

/**
 * Formas equivalentes de un mismo código. Un EAN-13 que empieza con 0 es un UPC-A, y el lector
 * lo informa con 12 dígitos: se prueba también con el 0 adelante (y al revés).
 */
fun variantesCodigo(codigo: String): List<String> {
    val limpio = codigo.trim()
    if (!limpio.all(Char::isDigit)) return listOf(limpio)
    return when {
        limpio.length == 12 -> listOf(limpio, "0$limpio")
        limpio.length == 13 && limpio.startsWith('0') -> listOf(limpio, limpio.drop(1))
        else -> listOf(limpio)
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
