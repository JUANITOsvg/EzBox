package com.boxco.ezbox

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.boxco.ezbox.data.scanner.crearLector
import com.boxco.ezbox.data.scanner.primerValor
import com.boxco.ezbox.domain.usecase.variantesCodigo
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

/**
 * R1 / P04 en el dispositivo virtual: 20 códigos generados (EAN-13, EAN-8, UPC-A, Code 128,
 * Code 39 y QR) se leen con el mismo lector de ML Kit que usa la cámara, bajo condiciones
 * simuladas (poca luz, sobreexposición, distancia, inclinación, desenfoque, ruido y daño).
 *
 * No reemplaza la prueba con cámara real: valida la decodificación y mide su tiempo.
 *   ./gradlew :app:connectedDebugAndroidTest   (resultados en Logcat, etiqueta EzBoxMedicion)
 */
@RunWith(AndroidJUnit4::class)
class LecturaCodigosTest {

    private val lector: BarcodeScanner = crearLector()

    @After
    fun cerrar() = lector.close()

    private class Codigo(val formato: BarcodeFormat, val valor: String)

    private class Condicion(val nombre: String, val exigida: Boolean, val aplicar: (Bitmap) -> Bitmap)

    private val codigos: List<Codigo> = buildList {
        listOf("779000100001", "779812345678", "509920602087", "509920602729", "019680041120", "779800021020")
            .forEach { add(Codigo(BarcodeFormat.EAN_13, it + digitoVerificador(it))) }
        listOf("7790001", "7798123", "5099206").forEach { add(Codigo(BarcodeFormat.EAN_8, it + digitoVerificador(it))) }
        listOf("03600029145", "04210000526", "07800000002").forEach { add(Codigo(BarcodeFormat.UPC_A, it + digitoVerificador(it))) }
        listOf("EZBOX-SP-ERG1", "LG-K120", "CB-HD20-2M", "LOTE-2026-11-27").forEach { add(Codigo(BarcodeFormat.CODE_128, it)) }
        listOf("EZ-0001", "CAJA 40X30").forEach { add(Codigo(BarcodeFormat.CODE_39, it)) }
        listOf("EZBOX-SP-ERG1", "EZBOX-QR-0002").forEach { add(Codigo(BarcodeFormat.QR_CODE, it)) }
    }

    private val condiciones = listOf(
        Condicion("normal", exigida = true) { it },
        Condicion("poca luz", exigida = true) { brillo(it, escala = 0.35f, desplazamiento = 0f) },
        Condicion("sobreexpuesta", exigida = false) { brillo(it, escala = 0.45f, desplazamiento = 140f) },
        Condicion("lejos", exigida = false) { escalar(it, 0.3f) },
        Condicion("inclinada 15", exigida = true) { rotar(it, 15f) },
        Condicion("girada 90", exigida = false) { rotar(it, 90f) },
        Condicion("desenfocada", exigida = false) { desenfocar(it, factor = 5) },
        Condicion("ruido", exigida = false) { ruido(it, amplitud = 70) },
        Condicion("dañada", exigida = false) { danar(it) },
    )

    @Test
    fun r1LecturaDe20CodigosEnDistintasCondiciones() {
        assertEquals(20, codigos.size)
        val fallasExigidas = mutableListOf<String>()
        for (condicion in condiciones) {
            val tiempos = mutableListOf<Long>()
            val fallidos = mutableListOf<String>()
            for (codigo in codigos) {
                val imagen = condicion.aplicar(enLienzo(generar(codigo)))
                val t0 = System.nanoTime()
                val leido = Tasks.await(lector.process(InputImage.fromBitmap(imagen, 0))).primerValor()
                tiempos += (System.nanoTime() - t0) / 1_000_000
                if (!coincide(codigo, leido)) {
                    fallidos += "${codigo.formato}:${codigo.valor}->" + (leido?.let { "ERRONEO $it" } ?: "sin lectura")
                }
            }
            val ordenados = tiempos.sorted()
            medicion(
                "R1 ${condicion.nombre}: leidos=${codigos.size - fallidos.size}/${codigos.size} " +
                    "ms mediana=${ordenados[ordenados.size / 2]} max=${ordenados.last()} fallidos=$fallidos",
            )
            if (condicion.exigida && fallidos.isNotEmpty()) fallasExigidas += "${condicion.nombre}: $fallidos"
        }
        assertEquals("Condiciones exigidas sin fallas", emptyList<String>(), fallasExigidas)
    }

    /** Mismo criterio que la búsqueda de la app (EAN-13 con 0 adelante = UPC-A). */
    private fun coincide(codigo: Codigo, leido: String?) = leido != null && leido in variantesCodigo(codigo.valor)

    private fun medicion(texto: String) {
        Log.i("EzBoxMedicion", texto)
        println("MEDICION $texto")
    }

    private fun digitoVerificador(base: String): Int {
        val suma = base.reversed().mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 3 else 1 }.sum()
        return (10 - suma % 10) % 10
    }

    private fun generar(codigo: Codigo): Bitmap {
        val cuadrado = codigo.formato == BarcodeFormat.QR_CODE
        val ancho = if (cuadrado) 360 else 560
        val alto = if (cuadrado) 360 else 220
        val matriz = MultiFormatWriter().encode(
            codigo.valor, codigo.formato, ancho, alto, mapOf(EncodeHintType.MARGIN to 4),
        )
        val pixeles = IntArray(matriz.width * matriz.height) { i ->
            if (matriz.get(i % matriz.width, i / matriz.width)) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixeles, matriz.width, matriz.height, Bitmap.Config.ARGB_8888)
    }

    /** Coloca el código sobre un fondo gris, como en una foto de cámara 4:3. */
    private fun enLienzo(codigo: Bitmap): Bitmap {
        val lienzo = Bitmap.createBitmap(960, 720, Bitmap.Config.ARGB_8888)
        Canvas(lienzo).apply {
            drawColor(Color.rgb(170, 170, 165))
            drawBitmap(codigo, (960f - codigo.width) / 2, (720f - codigo.height) / 2, null)
        }
        return lienzo
    }

    private fun conFiltro(origen: Bitmap, paint: Paint, dibujar: Canvas.() -> Unit = { drawBitmap(origen, 0f, 0f, paint) }): Bitmap {
        val destino = Bitmap.createBitmap(origen.width, origen.height, Bitmap.Config.ARGB_8888)
        Canvas(destino).apply { drawColor(Color.rgb(170, 170, 165)) }.dibujar()
        return destino
    }

    private fun brillo(origen: Bitmap, escala: Float, desplazamiento: Float): Bitmap {
        val matriz = ColorMatrix(
            floatArrayOf(
                escala, 0f, 0f, 0f, desplazamiento,
                0f, escala, 0f, 0f, desplazamiento,
                0f, 0f, escala, 0f, desplazamiento,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        return conFiltro(origen, Paint().apply { colorFilter = ColorMatrixColorFilter(matriz) })
    }

    private fun escalar(origen: Bitmap, factor: Float): Bitmap {
        val chico = Bitmap.createScaledBitmap(origen, (origen.width * factor).toInt(), (origen.height * factor).toInt(), true)
        return conFiltro(origen, Paint()) {
            drawBitmap(chico, (origen.width - chico.width) / 2f, (origen.height - chico.height) / 2f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
    }

    private fun rotar(origen: Bitmap, grados: Float) = conFiltro(origen, Paint(Paint.FILTER_BITMAP_FLAG)) {
        rotate(grados, origen.width / 2f, origen.height / 2f)
        drawBitmap(origen, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun desenfocar(origen: Bitmap, factor: Int): Bitmap {
        val chico = Bitmap.createScaledBitmap(origen, origen.width / factor, origen.height / factor, true)
        return Bitmap.createScaledBitmap(chico, origen.width, origen.height, true)
    }

    private fun ruido(origen: Bitmap, amplitud: Int): Bitmap {
        val aleatorio = Random(42)
        val pixeles = IntArray(origen.width * origen.height)
        origen.getPixels(pixeles, 0, origen.width, 0, 0, origen.width, origen.height)
        for (i in pixeles.indices) {
            val delta = aleatorio.nextInt(-amplitud, amplitud + 1)
            val gris = (Color.red(pixeles[i]) + delta).coerceIn(0, 255)
            pixeles[i] = Color.rgb(gris, gris, gris)
        }
        return Bitmap.createBitmap(pixeles, origen.width, origen.height, Bitmap.Config.ARGB_8888)
    }

    /** Rayón diagonal y una mancha sobre parte del código (etiqueta gastada). */
    private fun danar(origen: Bitmap) = conFiltro(origen, Paint()) {
        drawBitmap(origen, 0f, 0f, null)
        val cx = origen.width / 2f
        val cy = origen.height / 2f
        drawLine(cx - 200f, cy - 90f, cx + 180f, cy + 100f, Paint().apply { color = Color.WHITE; strokeWidth = 7f })
        drawRect(cx + 60f, cy - 40f, cx + 110f, cy + 20f, Paint().apply { color = Color.rgb(230, 230, 225) })
    }
}
