package com.boxco.ezbox.data.remote

import java.time.Instant

/**
 * Contrato con el servidor central. El token se adjunta en el interceptor de Retrofit.
 * Las implementaciones lanzan:
 * - [CredencialesInvalidasException] en login con credenciales inválidas o usuario inactivo.
 * - [NoAutorizadoException] (401) si falta el token, está vencido o fue alterado.
 * - [java.io.IOException] ante problemas de red (se reintenta).
 * - [ServidorException] ante otros errores del servidor.
 */
interface RemoteDataSource {
    suspend fun login(email: String, password: String): LoginResponse
    suspend fun articulos(actualizadoDesde: Instant?): List<ArticuloDto>
    /** null si el servidor responde 404. */
    suspend fun articulo(codigo: String): ArticuloDto?
    suspend fun enviarMovimientos(lote: LoteMovimientosRequest): List<ResultadoMovimientoDto>
    suspend fun movimientos(desde: Instant?): List<MovimientoServidorDto>
}

class CredencialesInvalidasException : Exception("Credenciales inválidas")
class NoAutorizadoException : Exception("401 No autorizado")
class ServidorException(val codigo: Int, mensaje: String?) : Exception(mensaje)
