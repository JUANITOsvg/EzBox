package com.boxco.ezbox.servidor.auth

import com.boxco.ezbox.servidor.api.CredencialesInvalidasException
import com.boxco.ezbox.servidor.api.LoginRequest
import com.boxco.ezbox.servidor.api.LoginResponse
import com.boxco.ezbox.servidor.config.EzBoxProperties
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import java.time.Clock

data class Usuario(val id: Long, val nombre: String, val email: String, val passwordHash: String, val activo: Boolean)

@Service
class UsuarioRepository(private val jdbc: JdbcTemplate) {
    fun porEmail(email: String): Usuario? = jdbc.query(
        "SELECT id, nombre, email, password_hash, activo FROM usuario WHERE lower(email) = lower(?)",
        { rs, _ -> Usuario(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getBoolean(5)) },
        email.trim(),
    ).firstOrNull()

    fun estaActivo(id: Long): Boolean =
        jdbc.queryForList("SELECT activo FROM usuario WHERE id = ?", Boolean::class.java, id).firstOrNull() == true
}

@Service
class AuthService(
    private val usuarios: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtEncoder: JwtEncoder,
    private val props: EzBoxProperties,
    private val reloj: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun login(email: String, password: String): LoginResponse {
        val usuario = usuarios.porEmail(email)
        if (usuario == null || !usuario.activo || !passwordEncoder.matches(password, usuario.passwordHash)) {
            // Se registra el intento fallido, nunca la contraseña.
            log.warn("Inicio de sesión fallido para {}", email.trim().lowercase())
            throw CredencialesInvalidasException()
        }
        val ahora = reloj.instant()
        val claims = JwtClaimsSet.builder()
            .issuer("ezbox")
            .subject(usuario.id.toString())
            .claim("nombre", usuario.nombre)
            .issuedAt(ahora)
            .expiresAt(ahora.plus(props.jwt.vigencia))
            .build()
        val token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).tokenValue
        log.info("Inicio de sesión de usuario {}", usuario.id)
        return LoginResponse(token = token, expiraEn = props.jwt.vigencia.seconds)
    }
}

@RestController
class AuthController(private val auth: AuthService) {
    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody body: LoginRequest): LoginResponse = auth.login(body.email!!, body.password!!)
}
