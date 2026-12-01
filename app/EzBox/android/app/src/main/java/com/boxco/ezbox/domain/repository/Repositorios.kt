package com.boxco.ezbox.domain.repository

import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.ResultadoSync
import com.boxco.ezbox.domain.model.Sesion
import com.boxco.ezbox.domain.model.StockArticulo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant

interface AuthRepository {
    /** Sesión guardada (con token). La usa la sincronización. */
    val sesion: Flow<Sesion?>
    /** Sesión con la configuración inicial terminada. La usa la UI para pasar del Acceso al Inicio. */
    val sesionLista: Flow<Sesion?>
    val requiereReautenticacion: Flow<Boolean>
    suspend fun sesionActual(): Sesion?
    /** Inicio de sesión contra el servidor (POST /auth/login). */
    suspend fun iniciarSesion(email: String, password: String): ResultadoLogin
    suspend fun marcarSesionLista()
    suspend fun cerrarSesion()
}

interface ArticuloRepository {
    fun observarStock(busqueda: String): Flow<List<StockArticulo>>
    fun observarPorId(id: Long): Flow<StockArticulo?>
    suspend fun obtenerPorId(id: Long): StockArticulo?
    suspend fun obtenerPorCodigo(codigo: String): StockArticulo?
    /** GET /articulos/{codigo}: trae el artículo del servidor y lo guarda en el catálogo local. */
    suspend fun buscarEnServidor(codigo: String): StockArticulo?
    suspend fun catalogoVacio(): Boolean
}

interface MovimientoRepository {
    /** Guarda el movimiento en Room como PENDIENTE (primera escritura, haya conexión o no). */
    suspend fun guardar(movimiento: Movimiento)
    fun observarHistorial(soloRequiereRevision: Boolean): Flow<List<Movimiento>>
    fun observarPorId(id: String): Flow<Movimiento?>
    fun observarUltimoDeArticulo(articuloId: Long): Flow<Movimiento?>
    fun observarCantidadEntre(usuarioId: Long, desde: Instant, hasta: Instant): Flow<Int>
    fun observarCantidadPendientes(): Flow<Int>
}

interface SyncRepository {
    val ultimaSincronizacionFlow: Flow<Instant?>
    suspend fun ultimaSincronizacion(): Instant?
    suspend fun sincronizar(): ResultadoSync
    fun programarSincronizacion()
}

interface DispositivoProvider {
    suspend fun dispositivoId(): String
}

interface ConnectivityObserver {
    val isOnline: StateFlow<Boolean>
}
