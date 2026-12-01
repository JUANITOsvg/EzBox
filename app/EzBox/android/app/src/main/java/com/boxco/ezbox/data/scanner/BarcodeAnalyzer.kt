package com.boxco.ezbox.data.scanner

import android.os.SystemClock
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/** Formatos aceptados por EzBox. Se comparte con los tests de lectura en el dispositivo. */
val OPCIONES_LECTOR: BarcodeScannerOptions = BarcodeScannerOptions.Builder()
    .setBarcodeFormats(
        Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39,
        Barcode.FORMAT_QR_CODE,
    )
    .build()

fun crearLector(): BarcodeScanner = BarcodeScanning.getClient(OPCIONES_LECTOR)

/** Primer valor legible de una lectura de ML Kit. */
fun List<Barcode>.primerValor(): String? = firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) }

/** Deja pasar cada código una sola vez dentro de la ventana, para no registrar dos veces la misma lectura. */
class Antirrebote(
    private val ventanaMs: Long,
    private val reloj: () -> Long = SystemClock::elapsedRealtime,
) {
    private var ultimoCodigo: String? = null
    private var ultimoMomento = 0L

    @Synchronized
    fun aceptar(codigo: String): Boolean {
        val ahora = reloj()
        if (codigo == ultimoCodigo && ahora - ultimoMomento < ventanaMs) return false
        ultimoCodigo = codigo
        ultimoMomento = ahora
        return true
    }
}

/**
 * Analizador de CameraX con ML Kit Barcode Scanning (procesa en el dispositivo, sin conexión).
 *
 * Uso desde la pantalla de escaneo:
 *   imageAnalysis.setAnalyzer(executor, BarcodeAnalyzer(onCodigo = viewModel::onCodigoEscaneado))
 */
class BarcodeAnalyzer(
    private val onCodigo: (String) -> Unit,
    private val onError: (Exception) -> Unit = {},
    antirreboteMs: Long = 1_500,
) : ImageAnalysis.Analyzer {

    private val scanner = crearLector()
    private val antirrebote = Antirrebote(antirreboteMs)

    @Volatile private var procesando = false

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null || procesando) {
            imageProxy.close()
            return
        }
        procesando = true
        val imagen = InputImage.fromMediaImage(media, imageProxy.imageInfo.rotationDegrees)
        scanner.process(imagen)
            .addOnSuccessListener { codigos ->
                codigos.primerValor()?.takeIf(antirrebote::aceptar)?.let(onCodigo)
            }
            .addOnFailureListener(onError)
            .addOnCompleteListener {
                procesando = false
                imageProxy.close()
            }
    }

    fun cerrar() = scanner.close()
}
