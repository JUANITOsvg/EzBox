package com.boxco.ezbox.servidor

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

/** Servidor central de EzBox: API REST con Spring Boot, Spring Security (JWT) y PostgreSQL. */
@SpringBootApplication(exclude = [UserDetailsServiceAutoConfiguration::class])
@ConfigurationPropertiesScan
class EzBoxServidor

fun main(args: Array<String>) {
    runApplication<EzBoxServidor>(*args)
}
