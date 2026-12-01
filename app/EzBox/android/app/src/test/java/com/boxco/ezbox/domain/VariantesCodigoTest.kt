package com.boxco.ezbox.domain

import com.boxco.ezbox.domain.usecase.variantesCodigo
import org.junit.Assert.assertEquals
import org.junit.Test

class VariantesCodigoTest {

    @Test
    fun `UPC-A de 12 digitos tambien se busca como EAN-13`() =
        assertEquals(listOf("196800411204", "0196800411204"), variantesCodigo("196800411204"))

    @Test
    fun `EAN-13 con 0 adelante tambien se busca como UPC-A`() =
        assertEquals(listOf("0196800411204", "196800411204"), variantesCodigo(" 0196800411204 "))

    @Test
    fun `EAN-13 comun y codigos alfanumericos quedan igual`() {
        assertEquals(listOf("7790001000019"), variantesCodigo("7790001000019"))
        assertEquals(listOf("EZBOX-SP-ERG1"), variantesCodigo("EZBOX-SP-ERG1"))
        assertEquals(listOf("123456789012X"), variantesCodigo("123456789012X"))
    }
}
