package com.boxco.ezbox.e2e

import android.Manifest
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.boxco.ezbox.MainActivity
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * Recorre las vistas del operario contra el servidor real y guarda capturas en build/capturas
 * (se copian a docs/capturas). Opcional: requiere -Dezbox.e2e=<URL del servidor>.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class CapturasTest {

    @get:Rule(order = 0) val permiso: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun preparar() {
        ServidorReal.requerir()
        rule.activityRule.scenario.onActivity {
            ServidorReal.simularRedValidada()
            // "Quitar animaciones": la línea del escáner queda fija y la UI puede quedar en reposo.
            Settings.Global.putFloat(it.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        }
    }

    private fun foto(nombre: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/capturas/$nombre.png")
    }

    /** Robolectric congela el reloj del hilo principal: se avanza mientras se espera el texto. */
    private fun esperar(texto: String) {
        repeat(200) {
            if (rule.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()) return
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150))
            Thread.sleep(40)
        }
        foto("fallo"); error("No apareció: $texto")
    }

    private fun esperarError() {
        repeat(200) {
            val nodos = rule.onAllNodes(androidx.compose.ui.test.hasText("Stock insuficiente", substring = true)).fetchSemanticsNodes()
            if (nodos.isNotEmpty()) return
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(150))
            Thread.sleep(40)
        }
        foto("fallo"); error("No apareció el bloqueo por stock insuficiente")
    }

    private fun escribir(indice: Int, texto: String) = rule.onAllNodes(hasSetTextAction())[indice].performTextInput(texto)

    private fun ingresarCodigo(codigo: String) {
        esperar("Ingresar Manualmente")
        rule.onNodeWithText("Ingresar Manualmente").performClick()
        esperar("Ingresar código")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(codigo)
        rule.onNodeWithText("Buscar").performClick()
    }

    private fun atras() = rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun recorrido_de_las_vistas_del_operario() {
        esperar("Iniciar sesión"); foto("01_acceso")
        escribir(0, "juan.perez@ezbox.com")
        escribir(1, "ezbox123")
        rule.onNodeWithText("Ingresar como operario").performClick()
        esperar("Ingreso de Stock"); foto("02_inicio")

        // Flujo principal: elegir ingreso → escanear → cantidad → confirmar.
        rule.onNodeWithText("Ingreso de Stock").performClick()
        esperar("Ingresar Manualmente"); foto("03_escaner")
        ingresarCodigo("7790001000016")
        esperar("Confirmar ingreso"); foto("04_cantidad")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("2")
        foto("04b_cantidad_indicada")
        rule.onNodeWithText("Confirmar ingreso").performClick()
        esperar("Consultar Stock"); foto("05_inicio_tras_registro")

        // Validación: egreso mayor al stock (P03).
        rule.onNodeWithText("Egreso de Stock").performClick()
        ingresarCodigo("0196800411205")
        esperar("Confirmar egreso")
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("999")
        rule.onNodeWithText("Confirmar egreso").performClick()
        esperar("Confirmar egreso"); Thread.sleep(300); esperarError(); foto("06_egreso_bloqueado")
        rule.onNodeWithText("Cancelar").performClick()

        // Código fuera del catálogo (P04).
        esperar("Consultar Stock")
        rule.onNodeWithText("Ingreso de Stock").performClick()
        ingresarCodigo("0000000000000")
        esperar("Artículo no registrado"); foto("07_articulo_no_registrado")
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        rule.onNodeWithText("Historial").performClick()
        esperar("Movimientos"); esperar("Caja de cartón 40x30x30"); foto("08_movimientos")
        rule.onAllNodesWithText("Caja de cartón 40x30x30").onFirst().performClick()
        esperar("Detalle del movimiento"); foto("09_detalle")
        atras()

        rule.onNodeWithText("Inventario").performClick()
        esperar("Notebook Lenovo V15"); foto("10_inventario")
        rule.onNodeWithText("Notebook Lenovo V15").performClick()
        esperar("Información del producto"); foto("11_informacion_producto")
        atras()

        rule.onNodeWithText("Inicio").performClick()
        esperar("Consultar Stock")
        rule.onNodeWithText("Consultar Stock").performClick()
        ingresarCodigo("7798123456789")
        esperar("Conteo rápido"); foto("12_conteo_rapido")
    }
}
