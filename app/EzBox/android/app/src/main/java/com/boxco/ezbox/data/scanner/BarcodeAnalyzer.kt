package com.boxco.ezbox.data.scanner

import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.boxco.ezbox.BuildConfig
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

/** Primer código legible de una lectura de ML Kit. */
fun List<Barcode>.primerLegible(): Barcode? = firstOrNull { !it.rawValue.isNullOrBlank() }

fun List<Barcode>.primerValor(): String? = primerLegible()?.rawValue

private fun nombreFormato(formato: Int) = when (formato) {
    Barcode.FORMAT_EAN_13 -> "EAN_13"
    Barcode.FORMAT_EAN_8 -> "EAN_8"
    Barcode.FORMAT_UPC_A -> "UPC_A"
    Barcode.FORMAT_UPC_E -> "UPC_E"
    Barcode.FORMAT_CODE_128 -> "CODE_128"
    Barcode.FORMAT_CODE_39 -> "CODE_39"
    Barcode.FORMAT_QR_CODE -> "QR_CODE"
    else -> formato.toString()
}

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
    private val apertura = SystemClock.elapsedRealtime()

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null || procesando) {
            imageProxy.close()
            return
        }
        procesando = true
        val imagen = InputImage.fromMediaImage(media, imageProxy.imageInfo.rotationDegrees)
        val inicio = SystemClock.elapsedRealtime()
        scanner.process(imagen)
            .addOnSuccessListener { codigos ->
                val codigo = codigos.primerLegible() ?: return@addOnSuccessListener
                val valor = codigo.rawValue!!
                if (!antirrebote.aceptar(valor)) return@addOnSuccessListener
                if (BuildConfig.DEBUG) {
                    // R1 con cámara real: cada lectura queda en Logcat (adb logcat -s EzBoxMedicion).
                    val ahora = SystemClock.elapsedRealtime()
                    Log.i(
                        "EzBoxMedicion",
                        "R1 camara formato=${nombreFormato(codigo.format)} valor=$valor " +
                            "ms_mlkit=${ahora - inicio} ms_desde_apertura=${ahora - apertura}",
                    )
                }
                onCodigo(valor)
            }
            .addOnFailureListener(onError)
            .addOnCompleteListener {
                procesando = false
                imageProxy.close()
            }
    }

    fun cerrar() = scanner.close()
}
