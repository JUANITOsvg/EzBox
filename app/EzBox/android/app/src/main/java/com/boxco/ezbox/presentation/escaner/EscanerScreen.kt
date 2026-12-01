package com.boxco.ezbox.presentation.escaner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.boxco.ezbox.data.scanner.BarcodeAnalyzer
import com.boxco.ezbox.presentation.components.BotonPrimario
import com.boxco.ezbox.presentation.components.BotonSecundario
import com.boxco.ezbox.presentation.components.CampoEz
import com.boxco.ezbox.presentation.components.FormaBoton
import com.boxco.ezbox.presentation.navigation.EaseOutFuerte
import com.boxco.ezbox.presentation.theme.EzColor
import java.util.concurrent.Executors

/** Vista "Escáner": lectura con cámara (ML Kit) o ingreso manual del código. */
@Composable
fun EscanerScreen(
    vm: EscanerViewModel,
    onCerrar: () -> Unit,
    onEncontrado: (Long) -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permisoCamara by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permisoCamara = it }
    var manual by rememberSaveable { mutableStateOf(false) }
    // La cámara arranca cuando termina la transición de entrada (la vista pasa a RESUMED):
    // abrirla en medio de la animación traba cuadros.
    val estadoVista by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    var entradaTerminada by remember { mutableStateOf(false) }
    LaunchedEffect(estadoVista) { if (estadoVista.isAtLeast(Lifecycle.State.RESUMED)) entradaTerminada = true }
    var codigoManual by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { if (!permisoCamara) pedirPermiso.launch(Manifest.permission.CAMERA) }
    LaunchedEffect(vm) {
        vm.eventos.collect { evento ->
            when (evento) {
                is EventoEscaner.Encontrado -> onEncontrado(evento.articuloId)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(EzColor.Escaner)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
                Box(
                    Modifier.size(56.dp).background(Color.White.copy(alpha = 0.08f), FormaBoton)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), FormaBoton).clickable(onClick = onCerrar),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Close, contentDescription = "Cerrar", tint = Color.White) }
                Text(
                    vm.modo.titulo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(Modifier.height(36.dp))
            MarcoEscaner(
                activo = permisoCamara && entradaTerminada && ui.noRegistrado == null,
                onCodigo = vm::onCodigo,
                onErrorLectura = vm::onErrorLectura,
                modifier = Modifier.padding(horizontal = 44.dp),
            )
            Spacer(Modifier.height(26.dp))
            Box(
                Modifier.align(Alignment.CenterHorizontally)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .background(Color.Black, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text("CENTRÁ EL CÓDIGO EN EL MARCO", color = Color.White, fontSize = 14.sp)
            }
            if (!permisoCamara) {
                Text(
                    "Sin permiso de cámara. Podés ingresar el código manualmente.",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 32.dp, end = 32.dp),
                )
            }
        }

        // Hoja inferior
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = Color.White,
        ) {
            Column(
                Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    // El contenido cambia (lectura, manual, no registrado): la hoja acompaña el alto.
                    .animateContentSize(tween(240, easing = EaseOutFuerte))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.width(44.dp).height(4.dp).background(EzColor.Borde, RoundedCornerShape(2.dp)))
                Spacer(Modifier.height(20.dp))
                val noRegistrado = ui.noRegistrado
                when {
                    noRegistrado != null -> {
                        Text("Artículo no registrado", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = EzColor.Rojo)
                        Text(
                            "Código $noRegistrado. No se puede registrar el movimiento: el alta de artículos se hace en el servidor.",
                            color = EzColor.TextoSuave, fontSize = 14.sp, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        BotonPrimario("Escanear de nuevo", vm::reintentar)
                    }
                    manual -> {
                        Text("Ingresar código", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("Escribí el código de barras o QR del artículo", color = EzColor.TextoSuave, fontSize = 14.sp)
                        Spacer(Modifier.height(16.dp))
                        CampoEz(
                            codigoManual, { codigoManual = it.trim() }, "Ej. 7798123456783",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        )
                        Spacer(Modifier.height(12.dp))
                        BotonPrimario("Buscar", { vm.onCodigo(codigoManual) }, habilitado = codigoManual.isNotBlank(), cargando = ui.buscando)
                        TextButton(onClick = { manual = false }, modifier = Modifier.fillMaxWidth()) {
                            Text("Volver a escanear", color = EzColor.Texto, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Text("Apuntá al código de barras o QR", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(
                            when {
                                ui.buscando -> "Buscando el artículo…"
                                ui.errorLectura -> "No se pudo leer el código. Probá acercarte o con más luz."
                                else -> "La lectura se realizará automáticamente"
                            },
                            color = if (ui.errorLectura) EzColor.Ambar else EzColor.TextoSuave,
                            fontSize = 14.sp, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(20.dp))
                        BotonSecundario("Ingresar Manualmente", { manual = true })
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

}

@Composable
private fun MarcoEscaner(
    activo: Boolean,
    onCodigo: (String) -> Unit,
    onErrorLectura: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    // Respeta "Quitar animaciones" del sistema: la línea queda fija en el centro.
    val animar = remember {
        android.provider.Settings.Global.getFloat(
            context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
        ) > 0f
    }
    val avance = if (animar) {
        val transicion = rememberInfiniteTransition(label = "linea")
        transicion.animateFloat(
            initialValue = 0.15f, targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
            label = "avance",
        ).value
    } else 0.5f
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(1.3f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E0E12))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)),
    ) {
        if (activo) CamaraConLector(onCodigo, onErrorLectura, Modifier.fillMaxSize())
        Box(
            Modifier
                .offset(y = maxHeight * avance)
                .padding(horizontal = 22.dp)
                .fillMaxWidth()
                .height(2.dp)
                .shadow(8.dp, spotColor = EzColor.LineaEscaner, ambientColor = EzColor.LineaEscaner)
                .background(EzColor.LineaEscaner),
        )
    }
}

/** CameraX + ML Kit. Se libera la cámara al salir de la vista. */
@Composable
private fun CamaraConLector(onCodigo: (String) -> Unit, onErrorLectura: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onCodigoActual by rememberUpdatedState(onCodigo)
    val onErrorActual by rememberUpdatedState(onErrorLectura)
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            // TextureView: respeta la opacidad y el desplazamiento de las transiciones (SurfaceView no).
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    // La imagen aparece con un fundido cuando llega el primer cuadro, en lugar de saltar desde negro.
    var transmitiendo by remember { mutableStateOf(false) }
    val opacidad by animateFloatAsState(if (transmitiendo) 1f else 0f, tween(220, easing = EaseOutFuerte), label = "camara")
    DisposableEffect(previewView, lifecycleOwner) {
        val observador = Observer<PreviewView.StreamState> { transmitiendo = it == PreviewView.StreamState.STREAMING }
        previewView.previewStreamState.observe(lifecycleOwner, observador)
        onDispose { previewView.previewStreamState.removeObserver(observador) }
    }

    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        // Si ML Kit no puede inicializarse, no se abre la cámara: queda el ingreso manual.
        val analizador = runCatching { BarcodeAnalyzer(onCodigo = { onCodigoActual(it) }, onError = { onErrorActual() }) }.getOrNull()
        val futuro = ProcessCameraProvider.getInstance(context)
        var proveedor: ProcessCameraProvider? = null
        var liberado = false
        futuro.addListener({
            // Sin cámara disponible (o falla al abrirla) se sigue con el ingreso manual.
            // Si la vista ya se cerró antes de obtener el proveedor, no se abre la cámara.
            if (analizador != null && !liberado) runCatching {
                val p = futuro.get().also { proveedor = it }
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analisis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(executor, analizador) }
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analisis)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            liberado = true
            proveedor?.unbindAll()
            analizador?.cerrar()
            executor.shutdown()
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier.graphicsLayer { alpha = opacidad })
}
