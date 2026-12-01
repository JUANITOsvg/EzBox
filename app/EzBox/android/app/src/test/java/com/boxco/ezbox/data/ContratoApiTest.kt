package com.boxco.ezbox.data

import com.boxco.ezbox.data.remote.CredencialesInvalidasException
import com.boxco.ezbox.data.remote.Fechas
import com.boxco.ezbox.data.remote.LoteMovimientosRequest
import com.boxco.ezbox.data.remote.MovimientoDto
import com.boxco.ezbox.data.remote.NoAutorizadoException
import com.boxco.ezbox.data.remote.RetrofitFactory
import com.boxco.ezbox.data.remote.RetrofitRemoteDataSource
import com.boxco.ezbox.data.remote.TokenJwt
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64

/**
 * Verifica que la app habla exactamente el contrato del documento ("Contrato de sincronización"),
 * contra un servidor HTTP de prueba que registra lo que recibe.
 */
class ContratoApiTest {

    private val servidor = MockWebServer()
    private var token: String? = "token-de-prueba"
    private lateinit var remoto: RetrofitRemoteDataSource

    @Before
    fun preparar() {
        servidor.start()
        val api = RetrofitFactory.crear(servidor.url("/").toString(), setOf(servidor.hostName), tokenActual = { token })
        remoto = RetrofitRemoteDataSource(api)
    }

    @After
    fun cerrar() = servidor.shutdown()

    private fun cuerpoJson(json: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(json)

    @Test
    fun `login envia email y password, sin token, y lee token y expiraEn`() = runTest {
        servidor.enqueue(cuerpoJson("""{ "token": "<JWT>", "expiraEn": 86400 }"""))
        val r = remoto.login("operario@empresa.com", "secreto")

        val pedido = servidor.takeRequest()
        assertEquals("POST", pedido.method)
        assertEquals("/auth/login", pedido.path)
        assertNull(pedido.getHeader("Authorization"))
        val cuerpo = Json.parseToJsonElement(pedido.body.readUtf8()).jsonObject
        assertEquals("operario@empresa.com", cuerpo["email"]!!.jsonPrimitive.content)
        assertEquals(86400L, r.expiraEn)
    }

    @Test
    fun `login con 401 son credenciales invalidas`() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(401))
        try {
            remoto.login("x@ezbox.com", "mal"); fail()
        } catch (_: CredencialesInvalidasException) { }
    }

    @Test
    fun `el lote lleva dispositivoId, fechas ISO y el token por interceptor, y se lee el campo estado`() = runTest {
        servidor.enqueue(
            cuerpoJson(
                """{ "resultados": [
                    { "id": "6f1c-a1", "estado": "ACEPTADO", "requiereRevision": true },
                    { "id": "9b2e-c4", "estado": "RECHAZADO", "motivo": "ARTICULO_INEXISTENTE" } ] }""",
            ),
        )
        val fecha = Fechas.aIso(Instant.parse("2026-11-27T17:03:11Z"), ZoneOffset.ofHours(-3))
        val resultados = remoto.enviarMovimientos(
            LoteMovimientosRequest(
                "dev-B",
                listOf(
                    MovimientoDto("6f1c-a1", 12, "EGRESO", 8, fecha),
                    MovimientoDto("9b2e-c4", 99, "INGRESO", 5, fecha),
                ),
            ),
        )

        val pedido = servidor.takeRequest()
        assertEquals("/movimientos", pedido.path)
        assertEquals("Bearer token-de-prueba", pedido.getHeader("Authorization"))
        val cuerpo = Json.parseToJsonElement(pedido.body.readUtf8()).jsonObject
        assertEquals("dev-B", cuerpo["dispositivoId"]!!.jsonPrimitive.content)
        val primero = cuerpo["movimientos"]!!.jsonArray[0].jsonObject
        assertEquals("2026-11-27T14:03:11-03:00", primero["fechaDispositivo"]!!.jsonPrimitive.content)
        assertEquals(setOf("id", "articuloId", "tipo", "cantidad", "fechaDispositivo"), primero.keys)

        assertEquals("ACEPTADO", resultados[0].estado)
        assertTrue(resultados[0].requiereRevision)
        assertEquals("ARTICULO_INEXISTENTE", resultados[1].motivo)
    }

    @Test
    fun `token vencido o alterado (401) en cualquier endpoint es NoAutorizado`() = runTest {
        servidor.enqueue(MockResponse().setResponseCode(401))
        try {
            remoto.articulos(null); fail()
        } catch (_: NoAutorizadoException) { }
    }

    @Test
    fun `descarga incremental envia actualizadoDesde en ISO y el detalle por codigo devuelve null con 404`() = runTest {
        servidor.enqueue(cuerpoJson("[]"))
        remoto.articulos(Instant.parse("2026-11-27T17:00:00Z"))
        assertEquals("/articulos?actualizadoDesde=2026-11-27T17%3A00%3A00Z", servidor.takeRequest().path)

        servidor.enqueue(MockResponse().setResponseCode(404))
        assertNull(remoto.articulo("NO-EXISTE"))
        assertEquals("/articulos/NO-EXISTE", servidor.takeRequest().path)
    }

    @Test
    fun `sin sesion no se envia Authorization`() = runTest {
        token = null
        servidor.enqueue(cuerpoJson("[]"))
        remoto.articulos(null)
        assertNull(servidor.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `HTTP solo hacia el entorno local`() {
        try {
            RetrofitFactory.crear("http://api.ezbox.com/", setOf("10.0.2.2"), tokenActual = { null }); fail()
        } catch (_: IllegalArgumentException) { }
        RetrofitFactory.crear("http://10.0.2.2:8080/", setOf("10.0.2.2"), tokenActual = { null })
        RetrofitFactory.crear("https://api.ezbox.com/", setOf("10.0.2.2"), tokenActual = { null })
    }

    @Test
    fun `del JWT se leen el id, el nombre y el vencimiento`() {
        val payload = """{"iss":"ezbox","sub":"7","nombre":"Juan Pérez","exp":1795000000}"""
        val jwt = "e30." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray()) + ".firma"
        val datos = TokenJwt.leer(jwt)!!
        assertEquals(7L, datos.usuarioId)
        assertEquals("Juan Pérez", datos.nombre)
        assertEquals(1795000000L, datos.expEpochSegundos)
        assertNull(TokenJwt.leer("no-es-un-jwt"))
    }
}
