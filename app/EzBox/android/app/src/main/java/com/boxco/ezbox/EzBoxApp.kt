package com.boxco.ezbox

import android.app.Application
import androidx.work.Configuration
import com.boxco.ezbox.di.AppContainer

/**
 * Implementa Configuration.Provider: WorkManager se inicializa bajo demanda (el inicializador
 * automático se quita en el manifest). Evita depender del orden de arranque de App Startup.
 */
class EzBoxApp : Application(), Configuration.Provider {

    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncScheduler.programarPeriodica()
        // Al abrir la app se intenta enviar lo que haya quedado pendiente.
        container.syncScheduler.sincronizarAhora()
    }
}
