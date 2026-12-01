package com.boxco.ezbox.servidor

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.util.Base64

/** RF01 / P10 (lado servidor): inicio de sesión. */
class AutenticacionIT : IntegracionBase() {

    @Test
    fun `credenciales validas devuelven un JWT con vigencia de 24 horas`() {
        val r = post("/auth/login", mapOf("email" to JUAN, "password" to CLAVE))
        assertThat(r.statusCode.value()).isEqualTo(200)
        assertThat(r.body!!["expiraEn"].asLong()).isEqualTo(86400)
        val partes = r.body!!["token"].asText().split('.')
        assertThat(partes).hasSize(3)
        val claims = json.readTree(Base64.getUrlDecoder().decode(partes[1]))
        assertThat(claims["nombre"].asText()).isEqualTo("Juan Pérez")
        assertThat(claims["exp"].asLong() - claims["iat"].asLong()).isEqualTo(86400)
    }

    @Test
    fun `el email no distingue mayusculas`() {
        assertThat(post("/auth/login", mapOf("email" to "JUAN.Perez@EzBox.com", "password" to CLAVE)).statusCode.value()).isEqualTo(200)
    }

    @Test
    fun `contrasena incorrecta, usuario inexistente o inactivo responden 401`() {
        assertThat(post("/auth/login", mapOf("email" to JUAN, "password" to "incorrecta")).statusCode.value()).isEqualTo(401)
        assertThat(post("/auth/login", mapOf("email" to "nadie@ezbox.com", "password" to CLAVE)).statusCode.value()).isEqualTo(401)
        assertThat(post("/auth/login", mapOf("email" to "inactivo@ezbox.com", "password" to CLAVE)).statusCode.value()).isEqualTo(401)
    }

    @Test
    fun `solicitud mal formada responde 400`() {
        assertThat(post("/auth/login", mapOf("email" to JUAN)).statusCode.value()).isEqualTo(400)
        assertThat(postCrudo("/auth/login", "{ no es json").statusCode.value()).isEqualTo(400)
    }

    @Test
    fun `la contrasena se almacena con hash BCrypt`() {
        val hash = jdbc.queryForObject("SELECT password_hash FROM usuario WHERE email = ?", String::class.java, JUAN)!!
        assertThat(hash).startsWith("\$2").doesNotContain(CLAVE)
    }
}
