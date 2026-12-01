package com.boxco.ezbox.e2e

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.boxco.ezbox.EzBoxApp
import com.boxco.ezbox.data.local.AppDatabase
import com.boxco.ezbox.data.sync.SyncWorker
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.ResultadoRegistro
import com.boxco.ezbox.domain.model.ResultadoSync
import com.boxco.ezbox.domain.model.TipoMovimiento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Escenarios sin conexión contra el servidor real, con un proxy que corta la red de la app.
 * Requiere -Dezbox.e2e=<URL del servidor> -Dezbox.e2e.proxy=<puerto> y la app compilada con
 * -Pezbox.apiUrl=http://127.0.0.1:<puerto>/.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SinConexionTest {

    private val contexto get() = ApplicationProvider.getApplicationContext<Context>()
    private val c get() = ApplicationProvider.getApplicationContext<EzBoxApp>().container
    private lateinit var proxy: ProxyRed
    private val caja = "7790001000019"

    @Before
    fun preparar() {
        ServidorReal.requerir(conProxy = true)
        proxy = ProxyRed(ServidorReal.puertoProxy!!).also { it.conectar() }
        // DataStore es un singleton del proceso: se limpia para que cada prueba sea una instalación nueva.
        bloquear { c.preferencias.reiniciar() }
        ServidorReal.simularRedValidada()
    }

    @After
    fun cerrar() {
        if (::proxy.isInitialized) proxy.close()
    }

    private fun <T> bloquear(b: suspend () -> T): T = runBlocking { b() }
    private fun ingresar() = bloquear { c.iniciarSesion("juan.perez@ezbox.com", "ezbox123") }
    private fun articuloId(codigo: String = caja) = bloquear { c.articuloRepository.obtenerPorCodigo(codigo)!!.articulo.id }
    private fun registrar(tipo: TipoMovimiento, cantidad: Int) = bloquear { c.registrarMovimiento(articuloId(), tipo, cantidad.toString()) }
    private fun pendientes() = bloquear { c.database.movimientoDao().pendientesDeUsuario(1) }
    private fun stockServidor() = ServidorReal.stock(caja, ServidorReal.login("pedro.gomez@ezbox.com"))

    /** El dispositivo pierde la red: el servidor deja de ser alcanzable y el indicador pasa a offline. */
    private fun cortarRed() {
        proxy.sinRed()
        ServidorReal.simularSinRed()
        // El estado de red se publica de forma asíncrona.
        repeat(50) { if (!c.connectivity.isOnline.value) return; Thread.sleep(20) }
    }

    @Test
    fun p10_primer_inicio_sin_conexion_informa_que_se_requiere_conexion() {
        cortarRed()
        assertEquals(ResultadoLogin.RequiereConexion, ingresar())
        assertNull("No pasa al menú principal", bloquear { c.authRepository.sesionLista.first() })
        assertTrue(bloquear { c.articuloRepository.catalogoVacio() })

        proxy.conectar()
        ServidorReal.simularRedValidada()
        repeat(50) { if (c.connectivity.isOnline.value) return@repeat; Thread.sleep(20) }
        assertTrue("Con conexión inicia sesión", ingresar() is ResultadoLogin.Exito)
        assertTrue("Descargó el catálogo", !bloquear { c.articuloRepository.catalogoVacio() })
    }

    @Test
    fun p05_sin_conexion_funcionan_la_consulta_el_registro_y_el_filtro() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        val antes = bloquear { c.articuloRepository.obtenerPorCodigo(caja)!!.stockMostrado }
        cortarRed()
        assertFalse("Indicador «Modo Offline»", c.connectivity.isOnline.value)

        // Consulta con datos locales.
        assertTrue(bloquear { c.consultarStock.observar("").first() }.size >= 7)
        assertEquals(antes, bloquear { c.consultarStock.porCodigo(caja)!!.stockMostrado })
        assertNull("Sin conexión no se consulta al servidor", bloquear { c.consultarStock.porCodigo("NO-EXISTE-1") })
        assertTrue("Se informa la última sincronización", bloquear { c.syncRepository.ultimaSincronizacion() } != null)

        // Registro sin conexión: queda PENDIENTE en Room y el stock mostrado lo incluye.
        val r = registrar(TipoMovimiento.EGRESO, 1) as ResultadoRegistro.Registrado
        val local = bloquear { c.articuloRepository.obtenerPorCodigo(caja)!! }
        assertEquals(antes - 1, local.stockMostrado)
        assertTrue("Indica que incluye pendientes", local.incluyePendientes)
        val historial = bloquear { c.consultarHistorial().first() }
        assertEquals("El más reciente primero", r.movimiento.id, historial.first().id)
        assertEquals(EstadoSync.PENDIENTE, historial.first().estado)

        // El filtro «requiere revisión» devuelve solo los movimientos marcados.
        val marcados = bloquear { c.consultarHistorial(soloRequiereRevision = true).first() }
        assertTrue(marcados.all { it.requiereRevision })

        // Intentar sincronizar sin red no pierde nada.
        assertTrue(bloquear { c.syncRepository.sincronizar() } is ResultadoSync.ErrorRed)
        assertEquals(1, pendientes().size)
    }

    @Test
    fun p07_r2_corte_durante_el_envio_sin_perdidas_ni_duplicados() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        val antes = stockServidor()
        repeat(3) { registrar(TipoMovimiento.INGRESO, 1) }

        // El lote llega al servidor, pero la conexión se corta antes de la respuesta.
        proxy.cortarRespuestas()
        assertTrue(bloquear { c.syncRepository.sincronizar() } is ResultadoSync.ErrorRed)
        assertEquals("Sin confirmación siguen PENDIENTES", 3, pendientes().size)
        assertEquals("El servidor ya los registró", antes + 3, stockServidor())

        // Al restablecerse la red se reintenta: el servidor responde DUPLICADO y el stock no cambia.
        proxy.conectar()
        val r = bloquear { c.syncRepository.sincronizar() } as ResultadoSync.Exito
        assertEquals(3, r.resumen.duplicados)
        assertEquals(0, pendientes().size)
        assertEquals("Sin duplicados", antes + 3, stockServidor())
    }

    @Test
    fun rnf07_con_el_servidor_inaccesible_el_worker_reintenta_y_luego_sincroniza() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        val antes = stockServidor()
        repeat(2) { registrar(TipoMovimiento.INGRESO, 1) }
        val worker = TestListenableWorkerBuilder<SyncWorker>(contexto).build()

        proxy.sinRed()
        assertEquals("Pide reintento (WorkManager aplica la espera creciente)", ListenableWorker.Result.retry(), bloquear { worker.doWork() })
        assertEquals(2, pendientes().size)

        proxy.conectar()
        assertEquals(ListenableWorker.Result.success(), bloquear { worker.doWork() })
        assertEquals(0, pendientes().size)
        assertEquals(antes + 2, stockServidor())
    }

    @Test
    fun r4_rnf04_los_pendientes_sobreviven_al_cierre_de_la_base() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        cortarRed()
        repeat(5) { registrar(TipoMovimiento.INGRESO, 1) }
        assertEquals(5, pendientes().size)

        // Cierre de la app: se cierra la base y se vuelve a abrir el archivo desde cero.
        c.database.close()
        val reabierta = AppDatabase.crear(contexto)
        val conservados = bloquear { reabierta.movimientoDao().pendientesDeUsuario(1) }
        reabierta.close()
        assertEquals("5 de 5 conservados", 5, conservados.size)
        assertTrue(conservados.all { it.estado == EstadoSync.PENDIENTE })
    }
}
