package com.boxco.ezbox.data.remote

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Fechas del contrato en ISO-8601 con zona: "2026-11-27T14:03:11-03:00". */
object Fechas {
    fun aIso(instante: Instant, zona: ZoneId = ZoneId.systemDefault()): String =
        instante.truncatedTo(ChronoUnit.MILLIS).atZone(zona).toOffsetDateTime()
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    fun desdeIso(texto: String): Instant = OffsetDateTime.parse(texto).toInstant()
}
