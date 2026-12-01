package com.boxco.ezbox.presentation

import com.boxco.ezbox.domain.model.Movimiento
import com.boxco.ezbox.domain.model.TipoMovimiento
import com.boxco.ezbox.domain.model.ResultadoSync
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ES = Locale.forLanguageTag("es-AR")
private val zona: ZoneId get() = ZoneId.systemDefault()
private val HORA = DateTimeFormatter.ofPattern("HH:mm", ES)
private val DIA_MES = DateTimeFormatter.ofPattern("d 'de' MMMM", ES)
private val FECHA_CORTA = DateTimeFormatter.ofPattern("d MMM", ES)
private val FECHA_COMPLETA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", ES)

fun formatearFecha(instante: Instant?): String =
    instante?.let { FECHA_COMPLETA.format(it.atZone(zona)) } ?: "nunca"

/** "10:42 hs" si es de hoy, "28 sep · 10:42 hs" si no. */
fun horaMovimiento(instante: Instant): String {
    val z = instante.atZone(zona)
    val hora = "${HORA.format(z)} hs"
    return if (z.toLocalDate() == LocalDate.now(zona)) hora else "${FECHA_CORTA.format(z).trimEnd('.')} · $hora"
}

/** "29 sep · 10:42" (Detalle del movimiento). */
fun fechaYHora(instante: Instant): String {
    val z = instante.atZone(zona)
    return "${FECHA_CORTA.format(z).trimEnd('.')} · ${HORA.format(z)}"
}

/** "Hoy · 10:42", "Ayer · 18:05" o "28 sep · 10:42". */
fun cuandoRelativo(instante: Instant): String {
    val z = instante.atZone(zona)
    val hoy = LocalDate.now(zona)
    val dia = when (z.toLocalDate()) {
        hoy -> "Hoy"
        hoy.minusDays(1) -> "Ayer"
        else -> FECHA_CORTA.format(z).trimEnd('.')
    }
    return "$dia · ${HORA.format(z)}"
}

/** "Hoy, 29 de septiembre". */
fun encabezadoHoy(): String = "Hoy, ${DIA_MES.format(LocalDate.now(zona))}"

fun cantidadConSigno(m: Movimiento): String =
    if (m.tipo == TipoMovimiento.INGRESO) "+${m.cantidad}" else "\u2212${m.cantidad}"

/** Nombre corto y legible del dispositivo a partir de su UUID: "EzBox-3F9A1C". */
fun nombreDispositivo(dispositivoId: String): String =
    if (dispositivoId.contains('-') && dispositivoId.length >= 32) {
        "EzBox-" + dispositivoId.replace("-", "").take(6).uppercase()
    } else dispositivoId

fun unidades(n: Int): String = if (n == 1) "1 unidad" else "$n unidades"

fun mensajeSync(r: ResultadoSync): String = when (r) {
    is ResultadoSync.Exito -> with(r.resumen) {
        when {
            enviados == 0 -> "Todo está sincronizado"
            else -> buildString {
                append("${aceptados + duplicados} sincronizados")
                if (rechazados > 0) append(" · $rechazados rechazados")
                if (conRevision > 0) append(" · $conRevision requieren revisión")
            }
        }
    }
    ResultadoSync.SinSesion -> "Iniciá sesión para sincronizar"
    ResultadoSync.SesionVencida -> "La sesión venció. Volvé a iniciar sesión para sincronizar"
    is ResultadoSync.ErrorRed -> "Sin conexión. Se reintentará automáticamente"
    is ResultadoSync.ErrorServidor -> "El servidor no respondió (${r.codigo}). Se reintentará automáticamente"
}
