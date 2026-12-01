package com.boxco.ezbox.data.scanner

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AntirreboteTest {

    private var ahora = 0L
    private val antirrebote = Antirrebote(ventanaMs = 1_500, reloj = { ahora })

    @Test
    fun `el mismo codigo dentro de la ventana se descarta`() {
        assertTrue(antirrebote.aceptar("7790001000016"))
        ahora = 1_499
        assertFalse(antirrebote.aceptar("7790001000016"))
    }

    @Test
    fun `el mismo codigo pasada la ventana se acepta`() {
        assertTrue(antirrebote.aceptar("7790001000016"))
        ahora = 1_500
        assertTrue(antirrebote.aceptar("7790001000016"))
    }

    @Test
    fun `un codigo distinto se acepta enseguida`() {
        assertTrue(antirrebote.aceptar("7790001000016"))
        ahora = 10
        assertTrue(antirrebote.aceptar("7790001000023"))
        ahora = 20
        assertTrue(antirrebote.aceptar("7790001000016"))
    }
}
