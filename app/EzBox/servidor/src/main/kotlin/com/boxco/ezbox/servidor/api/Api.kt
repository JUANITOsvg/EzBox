package com.boxco.ezbox.servidor.api

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.time.OffsetDateTime
import java.util.UUID

// ---------- Contrato (ver "Contrato de sincronización" del documento) ----------

data class LoginRequest(
    @field:NotBlank val email: String?,
    @field:NotBlank val password: String?,
)

/** expiraEn: vigencia del token en segundos (86400 = 24 horas). */
data class LoginResponse(val token: String, val expiraEn: Long)

data class ArticuloDto(
    val id: Long,
    val codigo: String,
    val nombre: String,
    val descripcion: String,
    val stockActual: Int,
    val actualizadoEn: OffsetDateTime,
)

data class LoteRequest(
    @field:NotBlank @field:Size(max = 64) val dispositivoId: String?,
    @field:NotNull @field:Size(max = 500) @field:Valid val movimientos: List<MovimientoRequest>?,
)

/**
 * Campos ausentes o con formato inválido (UUID, fecha) hacen que el lote responda 400.
 * Un tipo desconocido, una cantidad no positiva o un artículo inexistente no invalidan el lote:
 * ese movimiento vuelve RECHAZADO con su motivo.
 */
data class MovimientoRequest(
    @field:NotNull val id: UUID?,
    @field:NotNull val articuloId: Long?,
    @field:NotBlank val tipo: String?,
    @field:NotNull val cantidad: Int?,
    @field:NotNull val fechaDispositivo: OffsetDateTime?,
)

enum class Estado { ACEPTADO, DUPLICADO, RECHAZADO }

enum class MotivoRechazo { ARTICULO_INEXISTENTE, CANTIDAD_INVALIDA, TIPO_INVALIDO }

data class ResultadoDto(
    val id: UUID,
    val estado: Estado,
    val requiereRevision: Boolean = false,
    val motivo: MotivoRechazo? = null,
)

data class LoteResponse(val resultados: List<ResultadoDto>)

data class MovimientoDto(
    val id: UUID,
    val articuloId: Long,
    val articuloCodigo: String,
    val articuloNombre: String,
    val usuarioId: Long,
    val usuarioNombre: String,
    val tipo: String,
    val cantidad: Int,
    val dispositivoId: String,
    val fechaDispositivo: OffsetDateTime,
    val fechaServidor: OffsetDateTime,
    val requiereRevision: Boolean,
)

data class ErrorDto(val error: String)

class CredencialesInvalidasException : RuntimeException()
class NoAutorizadoException : RuntimeException()
class ArticuloNoEncontradoException : RuntimeException()

@RestControllerAdvice
class ManejoErrores {
    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentNotValidException::class,
        MethodArgumentTypeMismatchException::class,
        MissingServletRequestParameterException::class,
        HttpMediaTypeNotSupportedException::class,
    )
    fun formatoInvalido(e: Exception): ResponseEntity<ErrorDto> {
        log.info("Solicitud con formato inválido: {}", e.javaClass.simpleName)
        return ResponseEntity.badRequest().body(ErrorDto("Solicitud con formato inválido"))
    }

    @ExceptionHandler(CredencialesInvalidasException::class)
    fun credenciales(): ResponseEntity<ErrorDto> =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErrorDto("Credenciales inválidas o usuario inactivo"))

    @ExceptionHandler(NoAutorizadoException::class)
    fun noAutorizado(): ResponseEntity<ErrorDto> =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErrorDto("No autorizado"))

    @ExceptionHandler(ArticuloNoEncontradoException::class)
    fun noEncontrado(): ResponseEntity<ErrorDto> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorDto("Artículo no registrado"))
}
