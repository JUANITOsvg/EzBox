package com.boxco.ezbox.servidor

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import java.time.Instant

/** P11 / R6 / RNF05: sin token, con token vencido o alterado, todos los endpoints responden 401. */
class AccesoApiIT : IntegracionBase() {

    @Autowired lateinit var encoder: JwtEncoder

    private fun tokenConVencimiento(exp: Instant): String {
        val claims = JwtClaimsSet.builder().subject("1").issuedAt(exp.minusSeconds(60)).expiresAt(exp).build()
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).tokenValue
    }

    private fun tokensInvalidos(): Map<String, String?> {
        val valido = token()
        val (h, p, f) = valido.split('.')
        val payloadAlterado = String(java.util.Base64.getUrlDecoder().decode(p)).replaceFirst("\"sub\":\"1\"", "\"sub\":\"2\"")
        val alterado = "$h.${java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(payloadAlterado.toByteArray())}.$f"
        return mapOf(
            "sin token" to null,
            "vencido" to tokenConVencimiento(Instant.now().minusSeconds(5)),
            "alterado" to alterado,
            "firma de otra clave" to "$h.$p.${f.reversed()}",
        )
    }

    @Test
    fun `todos los endpoints salvo el login responden 401 y no realizan la accion`() {
        val (articuloId, codigo) = crearArticulo(10)
        val movimientosAntes = jdbc.queryForObject("SELECT COUNT(*) FROM movimiento", Long::class.java)

        tokensInvalidos().forEach { (caso, t) ->
            assertThat(get("/articulos", t).statusCode.value()).describedAs("GET /articulos $caso").isEqualTo(401)
            assertThat(get("/articulos/$codigo", t).statusCode.value()).describedAs("GET /articulos/{codigo} $caso").isEqualTo(401)
            assertThat(get("/movimientos", t).statusCode.value()).describedAs("GET /movimientos $caso").isEqualTo(401)
            assertThat(lote(t, "dev-X", listOf(movimiento(articuloId, "EGRESO", 3))).statusCode.value())
                .describedAs("POST /movimientos $caso").isEqualTo(401)
        }

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM movimiento", Long::class.java)).isEqualTo(movimientosAntes)
        assertThat(stock(articuloId)).isEqualTo(10)
    }

    @Test
    fun `R5 un token valido deja de servir apenas vence`() {
        val corto = tokenConVencimiento(Instant.now().plusSeconds(2))
        assertThat(get("/articulos", corto).statusCode.value()).isEqualTo(200)
        Thread.sleep(2500)
        assertThat(get("/articulos", corto).statusCode.value()).isEqualTo(401)
    }

    @Test
    fun `el usuario del movimiento se toma del token, no del cuerpo`() {
        val (articuloId, _) = crearArticulo(5)
        val m = movimiento(articuloId, "INGRESO", 1) + ("usuarioId" to 3)
        assertThat(lote(token(PEDRO), "dev-P", listOf(m)).statusCode.value()).isEqualTo(200)
        val usuario = jdbc.queryForObject(
            "SELECT u.email FROM movimiento m JOIN usuario u ON u.id = m.usuario_id WHERE m.id = ?::uuid", String::class.java, m["id"],
        )
        assertThat(usuario).isEqualTo(PEDRO)
    }
}
