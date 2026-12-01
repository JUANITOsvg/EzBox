package com.boxco.ezbox.data.repository

import com.boxco.ezbox.data.local.AppDatabase
import com.boxco.ezbox.data.local.prefs.PreferenciasStore
import com.boxco.ezbox.data.remote.CredencialesInvalidasException
import com.boxco.ezbox.data.remote.NoAutorizadoException
import com.boxco.ezbox.data.remote.RemoteDataSource
import com.boxco.ezbox.data.remote.ServidorException
import com.boxco.ezbox.data.remote.TokenJwt
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.Sesion
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.domain.repository.ArticuloRepository
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.MovimientoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Clock
import java.time.Instant

class AuthRepositoryImpl(
    private val remote: RemoteDataSource,
    private val prefs: PreferenciasStore,
    private val clock: Clock = Clock.systemUTC(),
) : AuthRepository {

    override val sesion: Flow<Sesion?> = prefs.sesion
    override val sesionLista: Flow<Sesion?> = prefs.sesionLista
    override val requiereReautenticacion: Flow<Boolean> = prefs.requiereReautenticacion

    override suspend fun sesionActual(): Sesion? = prefs.sesionActual()
    override suspend fun marcarSesionLista() = prefs.marcarSesionLista()

    override suspend fun iniciarSesion(email: String, password: String): ResultadoLogin =
        try {
            val r = remote.login(email, password)
            val datos = TokenJwt.leer(r.token)
                ?: return ResultadoLogin.Error("El servidor devolvió un token inválido")
            val expira = datos.expEpochSegundos?.let(Instant::ofEpochSecond) ?: clock.instant().plusSeconds(r.expiraEn)
            val sesion = Sesion(datos.usuarioId, datos.nombre, r.token, expira)
            prefs.guardarSesion(sesion)
            ResultadoLogin.Exito(sesion)
        } catch (e: CredencialesInvalidasException) {
            ResultadoLogin.CredencialesInvalidas
        } catch (e: IOException) {
            ResultadoLogin.RequiereConexion
        } catch (e: ServidorException) {
            ResultadoLogin.Error("Error del servidor (${e.codigo})")
        }

    override suspend fun cerrarSesion() = prefs.limpiarSesion()
}

class ArticuloRepositoryImpl(
    db: AppDatabase,
    private val remote: RemoteDataSource,
    private val prefs: PreferenciasStore,
) : ArticuloRepository {

    private val dao = db.articuloDao()

    override fun observarStock(busqueda: String): Flow<List<StockArticulo>> =
        dao.observarConStock(busqueda).map { filas -> filas.map { it.aDominio() } }

    override fun observarPorId(id: Long): Flow<StockArticulo?> = dao.observarPorId(id).map { it?.aDominio() }
    override suspend fun obtenerPorId(id: Long): StockArticulo? = dao.obtenerPorId(id)?.aDominio()
    override suspend fun obtenerPorCodigo(codigo: String): StockArticulo? = dao.obtenerPorCodigo(codigo)?.aDominio()
    override suspend fun catalogoVacio(): Boolean = dao.contar() == 0

    override suspend fun buscarEnServidor(codigo: String): StockArticulo? =
        try {
            remote.articulo(codigo)?.let { dto ->
                dao.upsertAll(listOf(dto.aEntidad()))
                dao.obtenerPorCodigo(codigo)?.aDominio()
            }
        } catch (e: NoAutorizadoException) {
            prefs.marcarReautenticacion(true)
            null
        } catch (e: IOException) {
            null
        } catch (e: ServidorException) {
            null
        }
}

class MovimientoRepositoryImpl(db: AppDatabase) : MovimientoRepository {

    private val dao = db.movimientoDao()

    override suspend fun guardar(movimiento: Movimiento) = dao.insertar(movimiento.aEntidad())

    override fun observarHistorial(soloRequiereRevision: Boolean): Flow<List<Movimiento>> =
        dao.observarHistorial(soloRequiereRevision).map { filas -> filas.map { it.aDominio() } }

    override fun observarPorId(id: String): Flow<Movimiento?> = dao.observarPorId(id).map { it?.aDominio() }

    override fun observarUltimoDeArticulo(articuloId: Long): Flow<Movimiento?> =
        dao.observarUltimoDeArticulo(articuloId).map { it?.aDominio() }

    override fun observarCantidadEntre(usuarioId: Long, desde: Instant, hasta: Instant): Flow<Int> =
        dao.observarCantidadEntre(usuarioId, desde.toEpochMilli(), hasta.toEpochMilli())

    override fun observarCantidadPendientes(): Flow<Int> = dao.observarCantidadPendientes()
}
