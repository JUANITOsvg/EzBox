package com.boxco.ezbox

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.ResultadoSync
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * R9 desde el dispositivo: la app instalada inicia sesión, sincroniza y busca un artículo contra
 * el servidor de BuildConfig.API_BASE_URL (10.0.2.2 en el emulador, ezbox.apiUrl en un físico).
 * Requiere el servidor en ejecución (docker compose up) y se activa con -e servidor 1:
 *   ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.servidor=1
 */
@RunWith(AndroidJUnit4::class)
class ConexionServidorTest {

    @Test
    fun loginSincronizacionYBusquedaContraElServidor() = runBlocking {
        assumeTrue(
            "Indicar -e servidor 1 con el servidor en ${BuildConfig.API_BASE_URL}",
            InstrumentationRegistry.getArguments().getString("servidor") == "1",
        )
        val c = ApplicationProvider.getApplicationContext<EzBoxApp>().container
        try {
            val login = c.iniciarSesion("juan.perez@ezbox.com", "ezbox123")
            assertTrue("Login en ${BuildConfig.API_BASE_URL}: $login", login is ResultadoLogin.Exito)

            val sync = c.syncRepository.sincronizar()
            assertTrue("Sincronización: $sync", sync is ResultadoSync.Exito)

            // UPC-A de 12 dígitos, como lo informa el lector, contra el EAN-13 del catálogo.
            val articulo = c.consultarStock.porCodigo("196800411204")
            assertEquals("0196800411204", articulo?.articulo?.codigo)
        } finally {
            c.cerrarSesion()
        }
    }
}
