package com.boxco.ezbox.servidor

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.RepeatedTest
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * P12 / R8 / RNF06: lotes simultáneos sobre el mismo artículo. El stock final debe ser la suma
 * exacta de los movimientos aceptados en todas las repeticiones, también con reenvíos concurrentes.
 */
class ConcurrenciaIT : IntegracionBase() {

    @RepeatedTest(5)
    fun `lotes en paralelo sobre el mismo articulo no pierden actualizaciones`() {
        val (articuloId, _) = crearArticulo(100)
        val tokens = listOf(token(JUAN), token(PEDRO), token("laura.diaz@ezbox.com"))
        val hilos = 12
        val lotesPorHilo = 5
        val movimientosPorLote = 10

        // Cada hilo arma sus lotes: 3 ingresos de 2 unidades y 7 egresos de 1 unidad por lote.
        val lotes = (0 until hilos).map { h ->
            (0 until lotesPorHilo).map {
                (0 until movimientosPorLote).map { i ->
                    if (i < 3) movimiento(articuloId, "INGRESO", 2) else movimiento(articuloId, "EGRESO", 1)
                }
            }.also { _ -> }
                .let { lista -> h to lista }
        }
        // Además, el primer lote de cada hilo se reenvía desde otro hilo al mismo tiempo (duplicados concurrentes).
        val reenvios = lotes.map { (h, lista) -> ((h + 1) % hilos) to lista.first() }

        val largada = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(hilos * 2)
        val errores = java.util.concurrent.ConcurrentLinkedQueue<String>()
        lotes.forEach { (h, lista) ->
            pool.submit {
                largada.await()
                lista.forEach { l ->
                    val r = lote(tokens[h % tokens.size], "dev-$h", l)
                    if (r.statusCode.value() != 200) errores += "lote ${r.statusCode}"
                }
            }
        }
        reenvios.forEach { (h, l) ->
            pool.submit {
                largada.await()
                val r = lote(tokens[h % tokens.size], "dev-$h", l)
                if (r.statusCode.value() != 200) errores += "reenvío ${r.statusCode}"
            }
        }
        largada.countDown()
        pool.shutdown()
        assertThat(pool.awaitTermination(120, TimeUnit.SECONDS)).isTrue()
        assertThat(errores).isEmpty()

        val unicos = lotes.flatMap { it.second }.flatten().map { it["id"] as String }.toSet()
        val esperado = 100 + lotes.flatMap { it.second }.flatten().sumOf {
            val c = it["cantidad"] as Int
            if (it["tipo"] == "INGRESO") c else -c
        }
        val registrados = jdbc.queryForObject(
            "SELECT COUNT(*) FROM movimiento WHERE articulo_id = ? AND dispositivo_id <> 'prueba'", Int::class.java, articuloId,
        )
        assertThat(registrados).isEqualTo(unicos.size)
        assertThat(stock(articuloId)).isEqualTo(esperado)
        assertThat(stock(articuloId)).isEqualTo(sumaMovimientos(articuloId))
    }

    @RepeatedTest(3)
    fun `el mismo UUID enviado en paralelo se registra una sola vez`() {
        val (articuloId, _) = crearArticulo(10)
        val m = movimiento(articuloId, "EGRESO", 4, UUID.randomUUID())
        val t = token()
        val largada = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(8)
        val estados = java.util.concurrent.ConcurrentLinkedQueue<String>()
        repeat(8) {
            pool.submit {
                largada.await()
                estados += lote(t, "dev-A", listOf(m)).body!!["resultados"][0]["estado"].asText()
            }
        }
        largada.countDown()
        pool.shutdown()
        pool.awaitTermination(60, TimeUnit.SECONDS)

        assertThat(estados.count { it == "ACEPTADO" }).isEqualTo(1)
        assertThat(estados.count { it == "DUPLICADO" }).isEqualTo(7)
        assertThat(stock(articuloId)).isEqualTo(6)
    }
}
