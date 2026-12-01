package com.boxco.ezbox

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.boxco.ezbox.data.local.AppDatabase
import com.boxco.ezbox.data.local.entity.ArticuloEntity
import com.boxco.ezbox.data.local.entity.MovimientoEntity
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.TipoMovimiento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * RNF04 / R4: los movimientos pendientes sobreviven al cierre forzado de la app y al reinicio
 * del emulador. Usa la base real de la app (ezbox.db). Lo maneja scripts/reinicio-emulador.sh:
 *   fase=preparar -> am force-stop -> adb reboot -> fase=verificar
 * Sin el argumento "fase" se omite, así no corre en connectedDebugAndroidTest.
 */
@RunWith(AndroidJUnit4::class)
class ReinicioEmuladorTest {

    private val fase = InstrumentationRegistry.getArguments().getString("fase")
    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun preparar() = conBase("preparar") { db ->
        db.articuloDao().upsertAll(listOf(ArticuloEntity(ARTICULO, "REINICIO-0001", "Prueba de reinicio", "", 0, 0)))
        repeat(CANTIDAD) { i ->
            db.movimientoDao().insertar(
                MovimientoEntity(
                    id = "reinicio-emulador-$i", articuloId = ARTICULO, usuarioId = USUARIO, usuarioNombre = "Prueba reinicio",
                    tipo = TipoMovimiento.INGRESO, cantidad = i + 1, dispositivoId = "emulador",
                    fechaDispositivo = System.currentTimeMillis(), fechaServidor = null,
                    estado = EstadoSync.PENDIENTE, motivoRechazo = null, requiereRevision = false,
                ),
            )
        }
        assertEquals(CANTIDAD, db.movimientoDao().pendientesDeUsuario(USUARIO).size)
    }

    @Test
    fun verificar() = conBase("verificar") { db ->
        val pendientes = db.movimientoDao().pendientesDeUsuario(USUARIO)
        assertEquals((1..CANTIDAD).toList(), pendientes.map { it.cantidad })
        // Limpieza: la prueba no deja datos en la base de la app.
        db.openHelper.writableDatabase.execSQL("DELETE FROM movimientos WHERE usuarioId = $USUARIO")
        db.openHelper.writableDatabase.execSQL("DELETE FROM articulos WHERE id = $ARTICULO")
    }

    private fun conBase(esperada: String, bloque: suspend (AppDatabase) -> Unit) {
        assumeTrue("Solo con -e fase $esperada", fase == esperada)
        val db = AppDatabase.crear(contexto)
        try {
            runBlocking { bloque(db) }
        } finally {
            db.close()
        }
    }

    private companion object {
        // Ids fuera del rango del servidor: no se mezclan con datos reales ni se sincronizan.
        const val USUARIO = 999_999L
        const val ARTICULO = 999_999L
        const val CANTIDAD = 5
    }
}
