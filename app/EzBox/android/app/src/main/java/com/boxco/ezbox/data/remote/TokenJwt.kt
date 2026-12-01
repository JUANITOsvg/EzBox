package com.boxco.ezbox.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Base64

/**
 * Lee (sin verificar la firma, eso lo hace el servidor) los datos que el JWT trae para la app:
 * el id del usuario (sub), su nombre y el vencimiento (exp, en segundos).
 */
data class DatosToken(val usuarioId: Long, val nombre: String, val expEpochSegundos: Long?)

object TokenJwt {
    fun leer(token: String): DatosToken? = runCatching {
        val partes = token.split('.')
        require(partes.size == 3)
        val payload = String(Base64.getUrlDecoder().decode(partes[1].padEnd((partes[1].length + 3) / 4 * 4, '=')))
        val claims = Json.parseToJsonElement(payload).jsonObject
        DatosToken(
            usuarioId = claims.getValue("sub").jsonPrimitive.content.toLong(),
            nombre = claims["nombre"]?.jsonPrimitive?.content.orEmpty(),
            expEpochSegundos = claims["exp"]?.jsonPrimitive?.longOrNull,
        )
    }.getOrNull()
}
