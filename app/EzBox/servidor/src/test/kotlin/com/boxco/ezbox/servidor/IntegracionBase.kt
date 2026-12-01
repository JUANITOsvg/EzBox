package com.boxco.ezbox.servidor

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.MountableFile
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Pruebas de integración del backend contra PostgreSQL real, inicializado con db/init.sql.
 * - Sin variables: Testcontainers levanta postgres:16-alpine (requiere Docker), igual que Docker Compose.
 * - Con EZBOX_TEST_DB_URL: usa esa base, ya inicializada con db/init.sql.
 * Cada prueba crea sus propios artículos, así no depende del estado previo de la base.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegracionBase {

    @Autowired lateinit var rest: TestRestTemplate
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var json: ObjectMapper

    companion object {
        const val CLAVE = "ezbox123"
        const val JUAN = "juan.perez@ezbox.com"
        const val PEDRO = "pedro.gomez@ezbox.com"

        private val urlExterna: String? = System.getenv("EZBOX_TEST_DB_URL")

        private val contenedor: PostgreSQLContainer<*>? by lazy {
            if (urlExterna != null) null
            else PostgreSQLContainer("postgres:16-alpine")
                .withDatabaseName("ezbox")
                .withCopyFileToContainer(MountableFile.forHostPath("../db/init.sql"), "/docker-entrypoint-initdb.d/01-init.sql")
                .also { it.start() }
        }

        @JvmStatic
        @DynamicPropertySource
        fun baseDeDatos(r: DynamicPropertyRegistry) {
            val c = contenedor
            if (c != null) {
                r.add("spring.datasource.url") { c.jdbcUrl }
                r.add("spring.datasource.username") { c.username }
                r.add("spring.datasource.password") { c.password }
            } else {
                r.add("spring.datasource.url") { urlExterna }
                r.add("spring.datasource.username") { System.getenv("EZBOX_TEST_DB_USUARIO") ?: "ezbox" }
                r.add("spring.datasource.password") { System.getenv("EZBOX_TEST_DB_PASSWORD") ?: "ezbox" }
            }
        }
    }

    fun token(email: String = JUAN): String {
        val r = post("/auth/login", mapOf("email" to email, "password" to CLAVE))
        check(r.statusCode.value() == 200) { "login falló: ${r.statusCode}" }
        return r.body!!["token"].asText()
    }

    /** Crea un artículo con stock de apertura registrado como movimiento (mantiene stock = suma). */
    fun crearArticulo(stock: Int): Pair<Long, String> {
        val codigo = "TEST-" + UUID.randomUUID().toString().take(12)
        val id = jdbc.queryForObject(
            "INSERT INTO articulo (codigo, nombre) VALUES (?, ?) RETURNING id", Long::class.java, codigo, "Artículo de prueba",
        )!!
        if (stock > 0) {
            jdbc.update(
                """INSERT INTO movimiento (id, articulo_id, usuario_id, tipo, cantidad, dispositivo_id, fecha_dispositivo)
                   VALUES (?, ?, (SELECT id FROM usuario WHERE email = 'carga.inicial@ezbox.com'), 'INGRESO', ?, 'prueba', now())""",
                UUID.randomUUID(), id, stock,
            )
            jdbc.update("UPDATE articulo SET stock_actual = ? WHERE id = ?", stock, id)
        }
        return id to codigo
    }

    fun stock(articuloId: Long): Int =
        jdbc.queryForObject("SELECT stock_actual FROM articulo WHERE id = ?", Int::class.java, articuloId)!!

    fun sumaMovimientos(articuloId: Long): Int = jdbc.queryForObject(
        "SELECT COALESCE(SUM(CASE WHEN tipo = 'INGRESO' THEN cantidad ELSE -cantidad END), 0) FROM movimiento WHERE articulo_id = ?",
        Int::class.java, articuloId,
    )!!

    fun movimiento(articuloId: Long, tipo: String, cantidad: Int, id: UUID = UUID.randomUUID()) = mapOf(
        "id" to id.toString(), "articuloId" to articuloId, "tipo" to tipo, "cantidad" to cantidad,
        "fechaDispositivo" to OffsetDateTime.now().toString(),
    )

    fun lote(token: String?, dispositivo: String, movimientos: List<Map<String, Any>>): ResponseEntity<JsonNode> =
        post("/movimientos", mapOf("dispositivoId" to dispositivo, "movimientos" to movimientos), token)

    fun post(ruta: String, cuerpo: Any, token: String? = null): ResponseEntity<JsonNode> =
        postCrudo(ruta, json.writeValueAsString(cuerpo), token)

    fun postCrudo(ruta: String, cuerpo: String, token: String? = null): ResponseEntity<JsonNode> =
        rest.exchange(ruta, HttpMethod.POST, HttpEntity(cuerpo, cabeceras(token)), JsonNode::class.java)

    fun get(ruta: String, token: String?): ResponseEntity<JsonNode> =
        rest.exchange(ruta, HttpMethod.GET, HttpEntity<Void>(cabeceras(token)), JsonNode::class.java)

    private fun cabeceras(token: String?) = HttpHeaders().apply {
        contentType = MediaType.APPLICATION_JSON
        if (token != null) setBearerAuth(token)
    }
}
