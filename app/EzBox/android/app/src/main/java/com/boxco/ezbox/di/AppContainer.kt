package com.boxco.ezbox.di

import android.content.Context
import com.boxco.ezbox.BuildConfig
import com.boxco.ezbox.data.connectivity.AndroidConnectivityObserver
import com.boxco.ezbox.data.local.AppDatabase
import com.boxco.ezbox.data.local.prefs.PreferenciasStore
import com.boxco.ezbox.data.remote.RemoteDataSource
import com.boxco.ezbox.data.remote.RetrofitFactory
import com.boxco.ezbox.data.remote.RetrofitRemoteDataSource
import com.boxco.ezbox.data.repository.ArticuloRepositoryImpl
import com.boxco.ezbox.data.repository.AuthRepositoryImpl
import com.boxco.ezbox.data.repository.MovimientoRepositoryImpl
import com.boxco.ezbox.data.repository.SyncRepositoryImpl
import com.boxco.ezbox.data.sync.SyncScheduler
import com.boxco.ezbox.domain.repository.ArticuloRepository
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.repository.MovimientoRepository
import com.boxco.ezbox.domain.repository.SyncRepository
import com.boxco.ezbox.domain.usecase.CerrarSesion
import com.boxco.ezbox.domain.usecase.ConsultarHistorial
import com.boxco.ezbox.domain.usecase.ConsultarStock
import com.boxco.ezbox.domain.usecase.IniciarSesion
import com.boxco.ezbox.domain.usecase.RegistrarMovimiento
import com.boxco.ezbox.domain.usecase.SincronizarMovimientos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import java.time.Clock

/**
 * DI manual (sin Hilt) para mantener el proyecto simple. Un único grafo por proceso,
 * creado en [com.boxco.ezbox.EzBoxApp].
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock: Clock = Clock.systemUTC()

    // ---- Infraestructura ----
    val database: AppDatabase = AppDatabase.crear(appContext)
    val preferencias = PreferenciasStore(appContext)
    val connectivity: ConnectivityObserver = AndroidConnectivityObserver(appContext, appScope)
    val syncScheduler = SyncScheduler(appContext)

    /** API REST del servidor central. El interceptor adjunta el token guardado en DataStore. */
    val remote: RemoteDataSource = RetrofitRemoteDataSource(
        RetrofitFactory.crear(
            baseUrl = BuildConfig.API_BASE_URL,
            hostsHttpPermitidos = BuildConfig.HOSTS_HTTP_PERMITIDOS.split(',').map { it.trim() }.toSet(),
            // Se ejecuta en un hilo de OkHttp; DataStore mantiene el valor en caché tras la primera lectura.
            tokenActual = { runBlocking { preferencias.sesionActual()?.token } },
        ),
    )

    // ---- Repositorios ----
    val authRepository: AuthRepository = AuthRepositoryImpl(remote, preferencias, clock)
    val articuloRepository: ArticuloRepository = ArticuloRepositoryImpl(database, remote, preferencias)
    val movimientoRepository: MovimientoRepository = MovimientoRepositoryImpl(database)
    val syncRepository: SyncRepository = SyncRepositoryImpl(database, remote, preferencias, syncScheduler, clock)

    // ---- Casos de uso ----
    val iniciarSesion = IniciarSesion(authRepository, articuloRepository, syncRepository, connectivity)
    val cerrarSesion = CerrarSesion(authRepository)
    val registrarMovimiento = RegistrarMovimiento(
        articulos = articuloRepository,
        movimientos = movimientoRepository,
        auth = authRepository,
        sync = syncRepository,
        dispositivo = preferencias,
        clock = clock,
    )
    val consultarStock = ConsultarStock(articuloRepository, connectivity)
    val consultarHistorial = ConsultarHistorial(movimientoRepository)
    val sincronizarMovimientos = SincronizarMovimientos(syncRepository)
}
