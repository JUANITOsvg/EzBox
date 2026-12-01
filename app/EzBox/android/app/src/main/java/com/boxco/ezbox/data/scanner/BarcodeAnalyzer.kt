package com.boxco.ezbox.data.scanner

import android.os.SystemClock
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * Analizador de CameraX con ML Kit Barcode Scanning (procesa en el dispositivo, sin conexión).
 * Entrega cada código una sola vez (antirrebote) para no registrar dos veces la misma lectura.
 *
 * Uso desde la pantalla de escaneo:
 *   imageAnalysis.setAnalyzer(executor, BarcodeAnalyzer(onCodigo = viewModel::onCodigoEscaneado))
 */
class BarcodeAnalyzer(
    private val onCodigo: (String) -> Unit,
    private val onError: (Exception) -> Unit = {},
    private val antirreboteMs: Long = 1_500,
) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_QR_CODE,
            )
            .build()
    )

    @Volatile private var procesando = false
    private var ultimoCodigo: String? = null
    private var ultimoMomento = 0L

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
                codigos.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) }?.let(::emitir)
            }
            .addOnFailureListener(onError)
            .addOnCompleteListener {
                procesando = false
                imageProxy.close()
            }
    }

    private fun emitir(codigo: String) {
        val ahora = SystemClock.elapsedRealtime()
        if (codigo == ultimoCodigo && ahora - ultimoMomento < antirreboteMs) return
        ultimoCodigo = codigo
        ultimoMomento = ahora
        onCodigo(codigo)
    }

    fun cerrar() = scanner.close()
}
