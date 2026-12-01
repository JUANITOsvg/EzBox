package com.boxco.ezbox.servidor.config

import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@ConfigurationProperties("ezbox")
data class EzBoxProperties(
    val jwt: Jwt,
    val zonaHoraria: String = "America/Argentina/Buenos_Aires",
) {
    data class Jwt(val secreto: String, val vigencia: Duration = Duration.ofHours(24))

    val zona: ZoneId get() = ZoneId.of(zonaHoraria)
}

/**
 * Seguridad: todas las rutas salvo POST /auth/login exigen un JWT válido (HS256).
 * Si falta, está vencido o fue alterado, Spring Security responde 401 sin ejecutar la acción.
 */
@Configuration
class Seguridad(private val props: EzBoxProperties) {

    private val clave: SecretKey by lazy {
        val bytes = props.jwt.secreto.toByteArray()
        require(bytes.size >= 32) { "EZBOX_JWT_SECRETO debe tener al menos 32 caracteres" }
        SecretKeySpec(bytes, "HmacSHA256")
    }

    @Bean
    fun cadenaDeSeguridad(http: HttpSecurity): SecurityFilterChain = http
        .csrf { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests {
            it.requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
            it.requestMatchers("/error").permitAll()
            it.anyRequest().authenticated()
        }
        .oauth2ResourceServer { it.jwt { } }
        .exceptionHandling { it.authenticationEntryPoint(BearerTokenAuthenticationEntryPoint()) }
        .build()

    @Bean
    fun jwtDecoder(): JwtDecoder =
        NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build().apply {
            // Sin tolerancia de reloj: un token vencido se rechaza en cuanto vence.
            setJwtValidator(JwtTimestampValidator(Duration.ZERO))
        }

    @Bean
    fun jwtEncoder(): JwtEncoder = NimbusJwtEncoder(ImmutableSecret(clave))

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun reloj(): Clock = Clock.systemUTC()
}
