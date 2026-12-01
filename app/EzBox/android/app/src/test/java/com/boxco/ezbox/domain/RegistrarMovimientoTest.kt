package com.boxco.ezbox.domain

import com.boxco.ezbox.domain.model.Articulo
import com.boxco.ezbox.domain.model.EstadoSync
import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.ResultadoRegistro
import com.boxco.ezbox.domain.model.ResultadoSync
import com.boxco.ezbox.domain.model.ResumenSync
import com.boxco.ezbox.domain.model.Sesion
import com.boxco.ezbox.domain.model.StockArticulo
import com.boxco.ezbox.domain.model.TipoMovimiento.EGRESO
import com.boxco.ezbox.domain.model.TipoMovimiento.INGRESO
import com.boxco.ezbox.domain.repository.ArticuloRepository
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.DispositivoProvider
import com.boxco.ezbox.domain.repository.MovimientoRepository
import com.boxco.ezbox.domain.repository.SyncRepository
import com.boxco.ezbox.domain.usecase.RegistrarMovimiento
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** P01, P02 y P03: la regla del egreso vive en el dominio y se prueba sin celular. */
class RegistrarMovimientoTest {

    private val ahora = Instant.parse("2026-11-27T17:03:11Z")
    private val sesion = Sesion(1, "Juan Pérez", "token", ahora.plusSeconds(3600))
    private val movimientos = FakeMovimientos()
    private val articulos = FakeArticulos(
        listOf(Articulo(id = 1, codigo = "7790001000019", nombre = "Caja de cartón", descripcion = "", stockConfirmado = 10)),
        movimientos,
    )
    private val sync = FakeSync()

    private fun casoDeUso(sesionActiva: Sesion? = sesion) = RegistrarMovimiento(
        articulos = articulos,
        movimientos = movimientos,
        auth = FakeAuth(sesionActiva),
        sync = sync,
        dispositivo = object : DispositivoProvider { override suspend fun dispositivoId() = "dev-A" },
        clock = Clock.fixed(ahora, ZoneOffset.UTC),
    )

    @Test
    fun `P01 egreso valido queda PENDIENTE y el stock mostrado pasa a 7`() = runTest {
        val r = casoDeUso()(1, EGRESO, "3")

        assertTrue(r is ResultadoRegistro.Registrado)
        r as ResultadoRegistro.Registrado
        assertEquals(7, r.stockResultante)
        assertEquals(EstadoSync.PENDIENTE, r.movimiento.estado)
        assertEquals(7, articulos.obtenerPorId(1)!!.stockMostrado)
        assertEquals(1, movimientos.guardados.size)
        assertEquals("dev-A", r.movimiento.dispositivoId)
        assertEquals(1, sync.programadas)
    }

    @Test
    fun `P02 cantidades invalidas no registran el movimiento`() = runTest {
        val uc = casoDeUso()
        for (cantidad in listOf("", "   ", "0", "-1", "2,5", "2.5", "abc", "99999999999")) {
            val r = uc(1, INGRESO, cantidad)
            assertTrue("'$cantidad' debería ser inválida", r is ResultadoRegistro.CantidadInvalida)
        }
        assertTrue(movimientos.guardados.isEmpty())
    }

    @Test
    fun `P03 egreso mayor al stock se bloquea e informa disponible y ultima sincronizacion`() = runTest {
        val r = casoDeUso()(1, EGRESO, "11")

        assertTrue(r is ResultadoRegistro.StockInsuficiente)
        assertEquals(10, (r as ResultadoRegistro.StockInsuficiente).disponible)
        assertNull(r.ultimaSincronizacion) // nunca sincronizó
        assertTrue(movimientos.guardados.isEmpty())
    }

    @Test
    fun `el bloqueo considera los pendientes del dispositivo`() = runTest {
        val uc = casoDeUso()
        uc(1, EGRESO, "3") // stock mostrado 7
        assertEquals(7, (uc(1, EGRESO, "8") as ResultadoRegistro.StockInsuficiente).disponible)

        uc(1, INGRESO, "5") // stock mostrado 12
        assertTrue(uc(1, EGRESO, "8") is ResultadoRegistro.Registrado)
        assertEquals(4, articulos.obtenerPorId(1)!!.stockMostrado)
    }

    @Test
    fun `articulo inexistente y sin sesion`() = runTest {
        assertEquals(ResultadoRegistro.ArticuloNoRegistrado, casoDeUso()(99, INGRESO, "1"))
        assertEquals(ResultadoRegistro.SinSesion, casoDeUso(sesionActiva = null)(1, INGRESO, "1"))
        assertTrue(movimientos.guardados.isEmpty())
    }

    // ---- Fakes en memoria ----

    private class FakeMovimientos : MovimientoRepository {
        val guardados = mutableListOf<Movimiento>()
        override suspend fun guardar(movimiento: Movimiento) { guardados += movimiento }
        override fun observarHistorial(soloRequiereRevision: Boolean): Flow<List<Movimiento>> = flowOf(guardados)
        override fun observarPorId(id: String): Flow<Movimiento?> = flowOf(guardados.firstOrNull { it.id == id })
        override fun observarUltimoDeArticulo(articuloId: Long): Flow<Movimiento?> = flowOf(guardados.lastOrNull())
        override fun observarCantidadEntre(usuarioId: Long, desde: Instant, hasta: Instant): Flow<Int> = flowOf(guardados.size)
        override fun observarCantidadPendientes(): Flow<Int> = flowOf(guardados.size)
    }

    private class FakeArticulos(private val catalogo: List<Articulo>, private val movs: FakeMovimientos) : ArticuloRepository {
        private fun stock(a: Articulo): StockArticulo {
            val pendientes = movs.guardados.filter { it.articuloId == a.id && it.estado == EstadoSync.PENDIENTE }
            return StockArticulo(a, pendientes.sumOf { it.cantidadConSigno }, pendientes.size)
        }
        override fun observarStock(busqueda: String) = flowOf(catalogo.map(::stock))
        override fun observarPorId(id: Long) = flowOf(catalogo.firstOrNull { it.id == id }?.let(::stock))
        override suspend fun obtenerPorId(id: Long) = catalogo.firstOrNull { it.id == id }?.let(::stock)
        override suspend fun obtenerPorCodigo(codigo: String) = catalogo.firstOrNull { it.codigo == codigo }?.let(::stock)
        override suspend fun buscarEnServidor(codigo: String): StockArticulo? = null
        override suspend fun catalogoVacio() = catalogo.isEmpty()
    }

    private class FakeAuth(private val s: Sesion?) : AuthRepository {
        override val sesion: Flow<Sesion?> = flowOf(s)
        override val sesionLista: Flow<Sesion?> = flowOf(s)
        override val requiereReautenticacion: Flow<Boolean> = flowOf(false)
        override suspend fun sesionActual() = s
        override suspend fun iniciarSesion(email: String, password: String): ResultadoLogin = ResultadoLogin.CredencialesInvalidas
        override suspend fun marcarSesionLista() = Unit
        override suspend fun cerrarSesion() = Unit
    }

    private class FakeSync : SyncRepository {
        var programadas = 0
        override val ultimaSincronizacionFlow: Flow<Instant?> = flowOf(null)
        override suspend fun ultimaSincronizacion(): Instant? = null
        override suspend fun sincronizar(): ResultadoSync = ResultadoSync.Exito(ResumenSync())
        override fun programarSincronizacion() { programadas++ }
    }
}
