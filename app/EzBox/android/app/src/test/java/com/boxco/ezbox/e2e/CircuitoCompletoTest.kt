package com.boxco.ezbox.e2e

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.boxco.ezbox.EzBoxApp
import com.boxco.ezbox.data.repository.aDto
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.ResultadoRegistro
import com.boxco.ezbox.domain.model.ResultadoSync
import com.boxco.ezbox.domain.model.TipoMovimiento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Circuito completo escaneo → Room → sincronización → servidor, con la app real (repositorios,
 * Room, DataStore, Retrofit) contra el servidor Spring Boot y PostgreSQL en ejecución.
 * Cada prueba arranca con la app recién instalada (Robolectric aísla el almacenamiento).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class CircuitoCompletoTest {

    private val c get() = ApplicationProvider.getApplicationContext<EzBoxApp>().container
    private val caja = "7790001000019"

    @Before
    fun preparar() {
        ServidorReal.requerir()
        // DataStore es un singleton del proceso: se limpia para que cada prueba sea una instalación nueva.
        runBlocking { c.preferencias.reiniciar() }
        ServidorReal.simularRedValidada()
    }

    private fun <T> bloquear(b: suspend () -> T): T = runBlocking { b() }

    private fun ingresar(email: String = "juan.perez@ezbox.com", clave: String = "ezbox123") =
        bloquear { c.iniciarSesion(email, clave) }

    private fun articuloId(codigo: String) = bloquear { c.articuloRepository.obtenerPorCodigo(codigo)!!.articulo.id }

    private fun registrar(tipo: TipoMovimiento, cantidad: Int, codigo: String = caja) =
        bloquear { c.registrarMovimiento(articuloId(codigo), tipo, cantidad.toString()) }

    private fun pendientes(usuarioId: Long = 1) = bloquear { c.database.movimientoDao().pendientesDeUsuario(usuarioId) }

    @Test
    fun p10_login_valido_descarga_catalogo_e_invalido_o_inactivo_no_accede() {
        assertEquals(ResultadoLogin.CredencialesInvalidas, ingresar(clave = "incorrecta"))
        assertEquals(ResultadoLogin.CredencialesInvalidas, ingresar(email = "inactivo@ezbox.com"))
        assertTrue(bloquear { c.articuloRepository.catalogoVacio() })

        val r = ingresar()
        assertTrue(r is ResultadoLogin.Exito)
        assertEquals("Juan Pérez", (r as ResultadoLogin.Exito).sesion.nombre)
        assertEquals("La UI pasa a Inicio con el catálogo listo", r.sesion, bloquear { c.authRepository.sesionLista.first() })

        val token = ServidorReal.login("pedro.gomez@ezbox.com")
        val local = bloquear { c.articuloRepository.obtenerPorCodigo(caja)!! }
        assertEquals(ServidorReal.stock(caja, token), local.stockMostrado)
        assertTrue(bloquear { c.syncRepository.ultimaSincronizacion() } != null)
    }

    @Test
    fun p06_cinco_pendientes_pasan_a_sincronizado_y_el_servidor_los_refleja() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        val token = ServidorReal.login("pedro.gomez@ezbox.com")
        val antes = ServidorReal.stock(caja, token)

        repeat(5) { assertTrue(registrar(TipoMovimiento.INGRESO, 1) is ResultadoRegistro.Registrado) }
        assertEquals(5, pendientes().size)
        assertEquals(antes + 5, bloquear { c.articuloRepository.obtenerPorCodigo(caja)!!.stockMostrado })

        val r = bloquear { c.syncRepository.sincronizar() }
        assertTrue(r is ResultadoSync.Exito)
        assertEquals(5, (r as ResultadoSync.Exito).resumen.aceptados)
        assertEquals(0, pendientes().size)
        assertEquals(antes + 5, ServidorReal.stock(caja, token))
        val local = bloquear { c.articuloRepository.obtenerPorCodigo(caja)!! }
        assertEquals("El stock confirmado ya incluye los 5", antes + 5, local.articulo.stockConfirmado)
        assertEquals(0, local.movimientosPendientes)
    }

    @Test
    fun rnf08_r7_un_lote_de_30_pendientes_se_sincroniza_en_menos_de_5_segundos() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        repeat(30) { registrar(TipoMovimiento.INGRESO, 1) }
        assertEquals(30, pendientes().size)

        val t0 = System.nanoTime()
        val r = bloquear { c.syncRepository.sincronizar() }
        val ms = (System.nanoTime() - t0) / 1_000_000
        println("MEDICION RNF08 sincronizar 30 movimientos ms=$ms")

        assertTrue(r is ResultadoSync.Exito)
        assertEquals(0, pendientes().size)
        assertTrue("RNF08: $ms ms", ms <= 5_000)
    }

    @Test
    fun p08_la_marca_requiere_revision_llega_al_dispositivo_que_envio_el_ultimo_egreso() {
        val tokenB = ServidorReal.login("pedro.gomez@ezbox.com")
        val idCaja = ServidorReal.articulo(caja, tokenB).getValue("id").jsonPrimitive.long
        // Se deja el artículo en 10, como en el ejemplo del documento (el servidor de prueba acumula estado).
        val inicial = ServidorReal.stock(caja, tokenB)
        if (inicial != 10) ServidorReal.lote(tokenB, "ajuste-prueba", Triple(idCaja, if (inicial < 10) "INGRESO" else "EGRESO", kotlin.math.abs(10 - inicial)))

        // Dispositivo A (la app) conoce stock 10 y queda "sin conexión" con ese dato.
        assertTrue(ingresar() is ResultadoLogin.Exito)
        assertEquals(10, bloquear { c.articuloRepository.obtenerPorCodigo(caja)!!.stockMostrado })

        // Dispositivo B sincroniza primero un egreso de 8.
        val rB = ServidorReal.lote(tokenB, "dev-B", Triple(idCaja, "EGRESO", 8))[0].jsonObject
        assertEquals("ACEPTADO", rB.getValue("estado").jsonPrimitive.content)

        // A registra un egreso de 3, válido con el stock 10 que conocía, y sincroniza después.
        val registro = registrar(TipoMovimiento.EGRESO, 3) as ResultadoRegistro.Registrado
        assertTrue(bloquear { c.syncRepository.sincronizar() } is ResultadoSync.Exito)

        assertEquals(-1, ServidorReal.stock(caja, tokenB))
        val local = bloquear { c.movimientoRepository.observarPorId(registro.movimiento.id).first()!! }
        assertEquals(EstadoSync.SINCRONIZADO, local.estado)
        assertTrue("La marca llega al dispositivo", local.requiereRevision)
        val filtrados = bloquear { c.consultarHistorial(soloRequiereRevision = true).first() }
        assertTrue(filtrados.any { it.id == registro.movimiento.id })
        assertEquals(-1, bloquear { c.articuloRepository.obtenerPorCodigo(caja)!!.stockMostrado })
    }

    @Test
    fun p07_r2_si_el_servidor_ya_recibio_el_movimiento_el_reintento_vuelve_duplicado_sin_duplicar_stock() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        val token = bloquear { c.authRepository.sesionActual()!!.token }
        val antes = ServidorReal.stock(caja, token)
        val registro = registrar(TipoMovimiento.INGRESO, 4) as ResultadoRegistro.Registrado

        // Corte de conexión después de que el servidor recibió el lote y antes de que la app viera la respuesta:
        // el lote llega al servidor, pero el movimiento sigue PENDIENTE en el dispositivo.
        val entidad = pendientes().single()
        val dto = entidad.aDto()
        val enviado = ServidorReal.loteCrudo(
            token,
            """{"dispositivoId":"${entidad.dispositivoId}","movimientos":[{"id":"${dto.id}","articuloId":${dto.articuloId},"tipo":"${dto.tipo}","cantidad":${dto.cantidad},"fechaDispositivo":"${dto.fechaDispositivo}"}]}""",
        )
        assertEquals("ACEPTADO", enviado[0].jsonObject.getValue("estado").jsonPrimitive.content)
        assertEquals(EstadoSync.PENDIENTE, bloquear { c.movimientoRepository.observarPorId(registro.movimiento.id).first()!!.estado })

        // Reintento automático: el servidor responde DUPLICADO y la app lo marca SINCRONIZADO.
        val r = bloquear { c.syncRepository.sincronizar() } as ResultadoSync.Exito
        assertEquals(1, r.resumen.duplicados)
        assertEquals(EstadoSync.SINCRONIZADO, bloquear { c.movimientoRepository.observarPorId(registro.movimiento.id).first()!!.estado })
        assertEquals("El stock cambió una sola vez", antes + 4, ServidorReal.stock(caja, token))
    }

    @Test
    fun p13_r5_con_el_token_vencido_los_movimientos_siguen_pendientes_y_se_envian_al_reingresar() {
        val vigencia = System.getProperty("ezbox.e2e.vigenciaSegundos")?.toLongOrNull()
        org.junit.Assume.assumeTrue("Servidor con EZBOX_JWT_VIGENCIA corta (-Dezbox.e2e.vigenciaSegundos)", vigencia != null && vigencia <= 60)

        assertTrue(ingresar() is ResultadoLogin.Exito)
        repeat(2) { registrar(TipoMovimiento.INGRESO, 1) }
        Thread.sleep((vigencia!! + 2) * 1000)

        val vencida = bloquear { c.syncRepository.sincronizar() }
        assertEquals(ResultadoSync.SesionVencida, vencida)
        assertEquals("Siguen PENDIENTES", 2, pendientes().size)
        assertTrue(bloquear { c.authRepository.requiereReautenticacion.first() })

        assertTrue(ingresar() is ResultadoLogin.Exito)
        assertTrue(bloquear { c.syncRepository.sincronizar() } is ResultadoSync.Exito)
        assertEquals(0, pendientes().size)
    }

    @Test
    fun r6_el_servidor_rechaza_un_token_alterado_y_el_trabajo_local_no_se_pierde() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        registrar(TipoMovimiento.INGRESO, 1)
        val sesion = bloquear { c.authRepository.sesionActual()!! }
        bloquear { c.preferencias.guardarSesion(sesion.copy(token = sesion.token.dropLast(3) + "abc")) }

        assertEquals(ResultadoSync.SesionVencida, bloquear { c.syncRepository.sincronizar() })
        assertEquals(1, pendientes().size)
    }

    @Test
    fun caso5_un_codigo_fuera_del_catalogo_local_se_busca_en_el_servidor() {
        assertTrue(ingresar() is ResultadoLogin.Exito)
        val token = bloquear { c.authRepository.sesionActual()!!.token }
        val dto = ServidorReal.articulo("7798123456783", token)
        // Se simula un catálogo local desactualizado borrando el artículo del dispositivo.
        bloquear { c.database.openHelper.writableDatabase.execSQL("DELETE FROM articulos WHERE codigo = '7798123456783'") }
        assertEquals(null, bloquear { c.articuloRepository.obtenerPorCodigo("7798123456783") })

        val encontrado = bloquear { c.consultarStock.porCodigo("7798123456783") }
        assertEquals(dto.getValue("id").jsonPrimitive.long, encontrado!!.articulo.id)
        assertEquals(null, bloquear { c.consultarStock.porCodigo("NO-EXISTE-999") })
    }
}
