package com.boxco.ezbox.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.boxco.ezbox.EzBoxApp
import com.boxco.ezbox.domain.model.ResultadoSync
import java.util.concurrent.TimeUnit

/** Ejecuta la sincronización en segundo plano. Sobrevive al cierre de la app (RNF04 / RNF07). */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as EzBoxApp).container.syncRepository
        return when (repo.sincronizar()) {
            is ResultadoSync.Exito, ResultadoSync.SinSesion -> Result.success()
            // 401: no tiene sentido reintentar hasta que el usuario vuelva a iniciar sesión.
            ResultadoSync.SesionVencida -> Result.failure()
            // Red caída, timeout o error del servidor: reintento con espera creciente.
            is ResultadoSync.ErrorRed, is ResultadoSync.ErrorServidor -> Result.retry()
        }
    }
}

class SyncScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    private val conRed = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Se llama después de cada registro y al iniciar sesión. Se ejecuta apenas haya red. */
    fun sincronizarAhora() {
        val trabajo = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(conRed)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(TRABAJO_INMEDIATO, ExistingWorkPolicy.APPEND_OR_REPLACE, trabajo)
    }

    /** Red de seguridad: descarga cambios de otros dispositivos aunque no haya registros nuevos. */
    fun programarPeriodica() {
        val trabajo = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(conRed)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(TRABAJO_PERIODICO, ExistingPeriodicWorkPolicy.KEEP, trabajo)
    }

    private companion object {
        const val TRABAJO_INMEDIATO = "ezbox-sync"
        const val TRABAJO_PERIODICO = "ezbox-sync-periodica"
    }
}
