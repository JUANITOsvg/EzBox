package com.boxco.ezbox

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.boxco.ezbox.data.local.AppDatabase
import com.boxco.ezbox.data.local.entity.ArticuloEntity
import com.boxco.ezbox.data.local.entity.MovimientoEntity
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.TipoMovimiento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Mediciones de RNF01 y RNF03. El mismo código corre:
 * - en el dispositivo virtual de Android Studio Emulator (como pide el documento):
 *   ./gradlew :app:connectedDebugAndroidTest   (tiempos en Logcat, etiqueta EzBoxMedicion)
 * - en la JVM con Robolectric, como referencia: ./gradlew :app:testDebugUnitTest
 */
@RunWith(AndroidJUnit4::class)
class RendimientoLocalTest {

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val nombreBase = "ezbox-medicion.db"
    private lateinit var db: AppDatabase

    @Before
    fun abrir() {
        contexto.deleteDatabase(nombreBase)
        db = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
    }

    @After
    fun cerrar() {
        db.close()
        contexto.deleteDatabase(nombreBase)
    }

    private fun medicion(texto: String) {
        Log.i("EzBoxMedicion", texto)
        println("MEDICION $texto")
    }

    private fun catalogo(n: Int) = (1..n).map {
        ArticuloEntity(it.toLong(), "COD-%05d".format(it), "Artículo $it", "Descripción $it", 100, System.currentTimeMillis())
    }

    private fun movimiento(articuloId: Long) = MovimientoEntity(
        id = UUID.randomUUID().toString(), articuloId = articuloId, usuarioId = 1, usuarioNombre = "Juan Pérez",
        tipo = TipoMovimiento.INGRESO, cantidad = 1, dispositivoId = "emulador", fechaDispositivo = System.currentTimeMillis(),
        fechaServidor = null, estado = EstadoSync.PENDIENTE, motivoRechazo = null, requiereRevision = false,
    )

    /** RNF01: consultar stock y guardar un movimiento en 2 s como máximo, con 1000 artículos (95% de 20). */
    @Test
    fun rnf01ConsultaYGuardadoConCatalogoDe1000() = runBlocking {
        db.articuloDao().upsertAll(catalogo(1000))
        val consultas = (1..20).map { i ->
            val t0 = System.nanoTime()
            val encontrado = db.articuloDao().obtenerPorCodigo("COD-%05d".format(i * 37 % 1000 + 1))
            assertTrue(encontrado != null)
            (System.nanoTime() - t0) / 1_000_000
        }
        val guardados = (1..20).map { i ->
            val t0 = System.nanoTime()
            db.movimientoDao().insertar(movimiento(i.toLong()))
            (System.nanoTime() - t0) / 1_000_000
        }
        val listados = (1..20).map {
            val t0 = System.nanoTime()
            db.articuloDao().observarConStock("").first()
            (System.nanoTime() - t0) / 1_000_000
        }
        medicion("RNF01 consulta por código ms=$consultas")
        medicion("RNF01 guardar movimiento ms=$guardados")
        medicion("RNF01 listar 1000 con stock ms=$listados")
        for (tiempos in listOf(consultas, guardados, listados)) {
            assertTrue("95% bajo 2000 ms: $tiempos", tiempos.count { it <= 2000 } >= 19)
        }
    }

    /** RNF03: 30 movimientos consecutivos en 5 s como máximo y disponibles tras cerrar y reabrir la base. */
    @Test
    fun rnf03TreintaMovimientosYPersistencia() = runBlocking {
        db.articuloDao().upsertAll(catalogo(1))
        val t0 = System.nanoTime()
        repeat(30) { db.movimientoDao().insertar(movimiento(1)) }
        val ms = (System.nanoTime() - t0) / 1_000_000
        medicion("RNF03 30 movimientos ms=$ms")
        assertTrue("30 movimientos en $ms ms", ms <= 5000)

        db.close()
        db = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
        assertEquals(30, db.movimientoDao().pendientesDeUsuario(1).size)
    }
}
