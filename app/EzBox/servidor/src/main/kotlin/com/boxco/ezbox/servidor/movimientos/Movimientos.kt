package com.boxco.ezbox.servidor.movimientos

import com.boxco.ezbox.servidor.api.Estado
import com.boxco.ezbox.servidor.api.LoteRequest
import com.boxco.ezbox.servidor.api.LoteResponse
import com.boxco.ezbox.servidor.api.MotivoRechazo
import com.boxco.ezbox.servidor.api.MovimientoDto
import com.boxco.ezbox.servidor.api.MovimientoRequest
import com.boxco.ezbox.servidor.api.NoAutorizadoException
import com.boxco.ezbox.servidor.api.ResultadoDto
import com.boxco.ezbox.servidor.auth.UsuarioRepository
import com.boxco.ezbox.servidor.config.EzBoxProperties
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Repository
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime
import java.util.UUID

@Repository
class MovimientoRepository(private val jdbc: JdbcTemplate, private val props: EzBoxProperties) {

    /** requiereRevision del movimiento ya registrado, o null si el UUID no existe. */
    fun revisionDe(id: UUID): Boolean? =
        jdbc.queryForList("SELECT requiere_revision FROM movimiento WHERE id = ?", Boolean::class.java, id).firstOrNull()

    /**
     * Operación atómica: suma o resta en la propia sentencia, sin leer el valor en la aplicación.
     * Bloquea la fila del artículo hasta el fin de la transacción, por lo que dos lotes simultáneos
     * sobre el mismo artículo se serializan y ninguno sobrescribe al otro. null = artículo inexistente.
     */
    fun aplicarAlStock(articuloId: Long, delta: Int): Int? = jdbc.queryForList(
        "UPDATE articulo SET stock_actual = stock_actual + ?, actualizado_en = clock_timestamp() WHERE id = ? RETURNING stock_actual",
        Int::class.java, delta, articuloId,
    ).firstOrNull()

    /** false si el UUID ya existe (otro envío concurrente lo registró primero). */
    fun insertar(
        id: UUID, articuloId: Long, usuarioId: Long, tipo: String, cantidad: Int,
        dispositivoId: String, fechaDispositivo: OffsetDateTime, requiereRevision: Boolean,
    ): Boolean = jdbc.update(
        """INSERT INTO movimiento (id, articulo_id, usuario_id, tipo, cantidad, dispositivo_id, fecha_dispositivo, requiere_revision)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (id) DO NOTHING""",
        id, articuloId, usuarioId, tipo, cantidad, dispositivoId, fechaDispositivo, requiereRevision,
    ) == 1

    fun historial(desde: OffsetDateTime?, soloRevision: Boolean): List<MovimientoDto> {
        val condiciones = mutableListOf<String>()
        val args = mutableListOf<Any>()
        if (desde != null) { condiciones += "m.fecha_servidor > ?"; args += desde }
        if (soloRevision) condiciones += "m.requiere_revision"
        val where = if (condiciones.isEmpty()) "" else "WHERE " + condiciones.joinToString(" AND ")
        return jdbc.query(
            """SELECT m.id, m.articulo_id, a.codigo, a.nombre, m.usuario_id, u.nombre AS usuario_nombre, m.tipo, m.cantidad,
                      m.dispositivo_id, m.fecha_dispositivo, m.fecha_servidor, m.requiere_revision
               FROM movimiento m JOIN articulo a ON a.id = m.articulo_id JOIN usuario u ON u.id = m.usuario_id
               $where ORDER BY m.fecha_servidor LIMIT 5000""",
            { rs, _ ->
                MovimientoDto(
                    id = rs.getObject("id", UUID::class.java),
                    articuloId = rs.getLong("articulo_id"),
                    articuloCodigo = rs.getString("codigo"),
                    articuloNombre = rs.getString("nombre"),
                    usuarioId = rs.getLong("usuario_id"),
                    usuarioNombre = rs.getString("usuario_nombre"),
                    tipo = rs.getString("tipo"),
                    cantidad = rs.getInt("cantidad"),
                    dispositivoId = rs.getString("dispositivo_id"),
                    fechaDispositivo = rs.getObject("fecha_dispositivo", OffsetDateTime::class.java).enZona(),
                    fechaServidor = rs.getObject("fecha_servidor", OffsetDateTime::class.java).enZona(),
                    requiereRevision = rs.getBoolean("requiere_revision"),
                )
            },
            *args.toTypedArray(),
        )
    }

    private fun OffsetDateTime.enZona() = atZoneSameInstant(props.zona).toOffsetDateTime()
}

/**
 * Reglas de consistencia del inventario:
 * 1. El dispositivo envía movimientos, nunca el stock final: el stock es la suma de los movimientos.
 * 2. El UUID tiene restricción de unicidad: reenviar un movimiento responde DUPLICADO sin tocar el stock.
 * 3. Cada egreso que, al aplicarse, deja el stock por debajo de cero se ACEPTA y se marca requiereRevision.
 * 4. La inserción y la actualización del stock se confirman en la misma transacción.
 */
@Service
class MovimientoService(
    private val repo: MovimientoRepository,
    private val usuarios: UsuarioRepository,
    private val tx: TransactionTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun procesarLote(usuarioId: Long, lote: LoteRequest): LoteResponse {
        // Un usuario desactivado después de emitido el token ya no puede sincronizar.
        if (!usuarios.estaActivo(usuarioId)) throw NoAutorizadoException()
        val dispositivoId = lote.dispositivoId!!.trim()
        val resultados = lote.movimientos!!.map { procesar(usuarioId, dispositivoId, it) }

        log.info(
            "Lote de {} movimientos (usuario {}, dispositivo {}): {} aceptados, {} duplicados, {} rechazados",
            resultados.size, usuarioId, dispositivoId,
            resultados.count { it.estado == Estado.ACEPTADO },
            resultados.count { it.estado == Estado.DUPLICADO },
            resultados.count { it.estado == Estado.RECHAZADO },
        )
        resultados.filter { it.estado == Estado.ACEPTADO && it.requiereRevision }
            .forEach { log.warn("Movimiento {} marcado «requiere revisión»: el egreso dejó el stock por debajo de cero", it.id) }
        return LoteResponse(resultados)
    }

    private fun procesar(usuarioId: Long, dispositivoId: String, m: MovimientoRequest): ResultadoDto {
        val id = m.id!!
        val tipo = m.tipo!!.trim().uppercase()
        if (tipo != "INGRESO" && tipo != "EGRESO") return rechazado(id, MotivoRechazo.TIPO_INVALIDO)
        val cantidad = m.cantidad!!
        if (cantidad <= 0) return rechazado(id, MotivoRechazo.CANTIDAD_INVALIDA)
        val articuloId = m.articuloId!!

        // Camino rápido para reenvíos: no bloquea la fila del artículo.
        repo.revisionDe(id)?.let { return ResultadoDto(id, Estado.DUPLICADO, requiereRevision = it) }

        return tx.execute { estado ->
            val delta = if (tipo == "INGRESO") cantidad else -cantidad
            val nuevoStock = repo.aplicarAlStock(articuloId, delta)
                ?: return@execute rechazado(id, MotivoRechazo.ARTICULO_INEXISTENTE)
            val requiereRevision = tipo == "EGRESO" && nuevoStock < 0
            val insertado = repo.insertar(
                id, articuloId, usuarioId, tipo, cantidad, dispositivoId, m.fechaDispositivo!!, requiereRevision,
            )
            if (insertado) {
                ResultadoDto(id, Estado.ACEPTADO, requiereRevision = requiereRevision)
            } else {
                // Otro envío concurrente con el mismo UUID ganó: se deshace la suma al stock.
                estado.setRollbackOnly()
                ResultadoDto(id, Estado.DUPLICADO, requiereRevision = repo.revisionDe(id) ?: false)
            }
        }!!
    }

    private fun rechazado(id: UUID, motivo: MotivoRechazo) = ResultadoDto(id, Estado.RECHAZADO, motivo = motivo)
}

@RestController
class MovimientoController(private val service: MovimientoService, private val repo: MovimientoRepository) {

    /** El usuario se toma del token (claim sub), nunca del contenido de la solicitud. */
    @PostMapping("/movimientos")
    fun recibirLote(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody lote: LoteRequest): LoteResponse =
        service.procesarLote(jwt.subject.toLong(), lote)

    @GetMapping("/movimientos")
    fun historial(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) desde: OffsetDateTime?,
        @RequestParam(required = false, defaultValue = "false") requiereRevision: Boolean,
    ): List<MovimientoDto> = repo.historial(desde, requiereRevision)
}
