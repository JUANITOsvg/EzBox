package com.boxco.ezbox.servidor

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.OffsetDateTime
import java.util.UUID

/** Reglas de consistencia del inventario (casos 1 a 4, 7 y 8 de la tabla del documento). */
class ReglasDeConsistenciaIT : IntegracionBase() {

    @Test
    fun `P08 dos dispositivos sin conexion - stock final -1 y se marca el que llega ultimo`() {
        val (articuloId, _) = crearArticulo(10)
        val a = lote(token(JUAN), "dev-A", listOf(movimiento(articuloId, "EGRESO", 3))).body!!["resultados"][0]
        val b = lote(token(PEDRO), "dev-B", listOf(movimiento(articuloId, "EGRESO", 8))).body!!["resultados"][0]

        assertThat(a["estado"].asText()).isEqualTo("ACEPTADO")
        assertThat(a["requiereRevision"].asBoolean()).isFalse()
        assertThat(b["estado"].asText()).isEqualTo("ACEPTADO")
        assertThat(b["requiereRevision"].asBoolean()).isTrue()
        assertThat(stock(articuloId)).isEqualTo(-1)
        assertThat(sumaMovimientos(articuloId)).isEqualTo(-1)

        // El filtro "requiere revisión" del historial devuelve el movimiento marcado.
        val marcados = get("/movimientos?requiereRevision=true", token()).body!!.map { it["id"].asText() }
        assertThat(marcados).contains(b["id"].asText()).doesNotContain(a["id"].asText())
    }

    @Test
    fun `caso 1 sin cruzar cero el orden no importa`() {
        val (articuloId, _) = crearArticulo(10)
        lote(token(PEDRO), "dev-B", listOf(movimiento(articuloId, "EGRESO", 2)))
        lote(token(JUAN), "dev-A", listOf(movimiento(articuloId, "EGRESO", 3)))
        assertThat(stock(articuloId)).isEqualTo(5)
    }

    @Test
    fun `P09 reenviar el mismo lote responde DUPLICADO y el stock cambia una sola vez`() {
        val (articuloId, _) = crearArticulo(10)
        val movimientos = listOf(movimiento(articuloId, "EGRESO", 3), movimiento(articuloId, "INGRESO", 5))
        val t = token()

        val primero = lote(t, "dev-A", movimientos).body!!["resultados"].map { it["estado"].asText() }
        val segundo = lote(t, "dev-A", movimientos).body!!["resultados"].map { it["estado"].asText() }

        assertThat(primero).containsExactly("ACEPTADO", "ACEPTADO")
        assertThat(segundo).containsExactly("DUPLICADO", "DUPLICADO")
        assertThat(stock(articuloId)).isEqualTo(12)
        assertThat(sumaMovimientos(articuloId)).isEqualTo(12)
    }

    @Test
    fun `el reenvio de un movimiento marcado conserva la marca de revision`() {
        val (articuloId, _) = crearArticulo(1)
        val m = listOf(movimiento(articuloId, "EGRESO", 4))
        lote(token(), "dev-A", m)
        val reenvio = lote(token(), "dev-A", m).body!!["resultados"][0]
        assertThat(reenvio["estado"].asText()).isEqualTo("DUPLICADO")
        assertThat(reenvio["requiereRevision"].asBoolean()).isTrue()
    }

    @Test
    fun `caso 4 movimientos invalidos dentro del lote vuelven RECHAZADO con motivo y el lote responde 200`() {
        val (articuloId, _) = crearArticulo(10)
        val r = lote(
            token(), "dev-A",
            listOf(
                movimiento(articuloId, "INGRESO", 5),
                movimiento(articuloId, "EGRESO", 0),
                movimiento(999_999_999, "INGRESO", 1),
                movimiento(articuloId, "AJUSTE", 1),
            ),
        )
        assertThat(r.statusCode.value()).isEqualTo(200)
        val res = r.body!!["resultados"]
        assertThat(res.map { it["estado"].asText() }).containsExactly("ACEPTADO", "RECHAZADO", "RECHAZADO", "RECHAZADO")
        assertThat(res.drop(1).map { it["motivo"].asText() })
            .containsExactly("CANTIDAD_INVALIDA", "ARTICULO_INEXISTENTE", "TIPO_INVALIDO")
        assertThat(stock(articuloId)).isEqualTo(15)
    }

    @Test
    fun `lote mal formado responde 400 y no registra nada`() {
        val (articuloId, _) = crearArticulo(10)
        val t = token()
        assertThat(post("/movimientos", mapOf("dispositivoId" to "dev-A"), t).statusCode.value()).isEqualTo(400)
        assertThat(post("/movimientos", mapOf("movimientos" to emptyList<Any>()), t).statusCode.value()).isEqualTo(400)
        val idInvalido = movimiento(articuloId, "INGRESO", 1) + ("id" to "no-es-un-uuid")
        assertThat(lote(t, "dev-A", listOf(idInvalido)).statusCode.value()).isEqualTo(400)
        val sinFecha = movimiento(articuloId, "INGRESO", 1) - "fechaDispositivo"
        assertThat(lote(t, "dev-A", listOf(sinFecha)).statusCode.value()).isEqualTo(400)
        assertThat(stock(articuloId)).isEqualTo(10)
    }

    @Test
    fun `caso 7 se guardan la fecha del dispositivo y la de recepcion en formato ISO`() {
        val (articuloId, _) = crearArticulo(10)
        val id = UUID.randomUUID()
        val m = movimiento(articuloId, "INGRESO", 1, id) + ("fechaDispositivo" to "2026-11-27T14:03:11-03:00")
        lote(token(), "dev-A", listOf(m))

        val h = get("/movimientos", token()).body!!.first { it["id"].asText() == id.toString() }
        assertThat(OffsetDateTime.parse(h["fechaDispositivo"].asText()).toInstant())
            .isEqualTo(OffsetDateTime.parse("2026-11-27T14:03:11-03:00").toInstant())
        assertThat(h["fechaServidor"].asText()).matches(".*[+-]\\d{2}:\\d{2}$")
        assertThat(h["usuarioNombre"].asText()).isEqualTo("Juan Pérez")
        assertThat(h["dispositivoId"].asText()).isEqualTo("dev-A")
    }

    @Test
    fun `caso 8 la descarga incremental trae solo los articulos modificados, con el stock nuevo`() {
        val (articuloId, _) = crearArticulo(10)
        val t = token()
        Thread.sleep(20)
        val desde = OffsetDateTime.now()
        Thread.sleep(20)
        lote(t, "dev-A", listOf(movimiento(articuloId, "INGRESO", 2)))

        val cambios = get("/articulos?actualizadoDesde=${desde.toString().replace("+", "%2B")}", t).body!!
        assertThat(cambios.map { it["id"].asLong() }).contains(articuloId)
        assertThat(cambios.first { it["id"].asLong() == articuloId }["stockActual"].asInt()).isEqualTo(12)
    }

    @Test
    fun `detalle de un articulo por codigo y 404 si no existe`() {
        val (_, codigo) = crearArticulo(7)
        val t = token()
        val r = get("/articulos/$codigo", t)
        assertThat(r.statusCode.value()).isEqualTo(200)
        assertThat(r.body!!["stockActual"].asInt()).isEqualTo(7)
        assertThat(get("/articulos/NO-EXISTE-123", t).statusCode.value()).isEqualTo(404)
    }

    @Test
    fun `los movimientos son inmutables en la base`() {
        val (articuloId, _) = crearArticulo(3)
        val ok = runCatching { jdbc.update("UPDATE movimiento SET cantidad = 99 WHERE articulo_id = ?", articuloId) }
        assertThat(ok.isFailure).isTrue()
    }
}
