package com.boxco.ezbox.servidor.articulos

import com.boxco.ezbox.servidor.api.ArticuloDto
import com.boxco.ezbox.servidor.api.ArticuloNoEncontradoException
import com.boxco.ezbox.servidor.config.EzBoxProperties
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime

/** Catálogo de solo lectura: las altas y modificaciones se hacen directamente en el servidor. */
@Repository
class ArticuloRepository(private val jdbc: JdbcTemplate, private val props: EzBoxProperties) {

    private val mapper = RowMapper { rs, _ ->
        ArticuloDto(
            id = rs.getLong("id"),
            codigo = rs.getString("codigo"),
            nombre = rs.getString("nombre"),
            descripcion = rs.getString("descripcion"),
            stockActual = rs.getInt("stock_actual"),
            actualizadoEn = rs.getObject("actualizado_en", OffsetDateTime::class.java)
                .atZoneSameInstant(props.zona).toOffsetDateTime(),
        )
    }

    private val columnas = "id, codigo, nombre, descripcion, stock_actual, actualizado_en"

    fun modificadosDesde(desde: OffsetDateTime?): List<ArticuloDto> =
        if (desde == null) jdbc.query("SELECT $columnas FROM articulo ORDER BY id", mapper)
        else jdbc.query("SELECT $columnas FROM articulo WHERE actualizado_en > ? ORDER BY actualizado_en", mapper, desde)

    fun porCodigo(codigo: String): ArticuloDto? =
        jdbc.query("SELECT $columnas FROM articulo WHERE codigo = ?", mapper, codigo).firstOrNull()
}

@RestController
class ArticuloController(private val articulos: ArticuloRepository) {

    @GetMapping("/articulos")
    fun catalogo(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) actualizadoDesde: OffsetDateTime?,
    ): List<ArticuloDto> = articulos.modificadosDesde(actualizadoDesde)

    @GetMapping("/articulos/{codigo}")
    fun detalle(@PathVariable codigo: String): ArticuloDto =
        articulos.porCodigo(codigo) ?: throw ArticuloNoEncontradoException()
}
