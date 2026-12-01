package com.boxco.ezbox.e2e

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.boxco.ezbox.BuildConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assume.assumeTrue
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Acceso directo al servidor real para las pruebas de punta a punta: hace de "otro dispositivo"
 * y verifica el stock del lado del servidor. Solo se usa si se indica -Dezbox.e2e=<URL del servidor>
 * y la app se compiló con -Pezbox.apiUrl=<la misma URL>.
 */
object ServidorReal {
    val url: String = System.getProperty("ezbox.e2e").orEmpty()
    private val http = OkHttpClient()
    private val tipoJson = "application/json".toMediaType()

    /** Puerto del proxy de red controlable (pruebas sin conexión). */
    val puertoProxy: Int? = System.getProperty("ezbox.e2e.proxy")?.toIntOrNull()

    fun requerir(conProxy: Boolean = false) {
        assumeTrue("Prueba de punta a punta: indicar -Dezbox.e2e=<URL del servidor>", url.isNotBlank())
        val esperada = if (conProxy) {
            assumeTrue("Pruebas sin conexión: indicar -Dezbox.e2e.proxy=<puerto>", puertoProxy != null)
            "http://127.0.0.1:$puertoProxy"
        } else url
        assumeTrue("La app debe compilarse con -Pezbox.apiUrl=$esperada/", BuildConfig.API_BASE_URL.trimEnd('/') == esperada.trimEnd('/'))
    }

    fun login(email: String): String = post("auth/login", """{"email":"$email","password":"ezbox123"}""", null)
        .jsonObject.getValue("token").jsonPrimitive.content

    fun articulo(codigo: String, token: String): JsonObject = get("articulos/$codigo", token).jsonObject

    fun stock(codigo: String, token: String): Int = articulo(codigo, token).getValue("stockActual").jsonPrimitive.int

    /** Envía un lote como si fuera otro dispositivo. Devuelve los resultados. */
    fun lote(token: String, dispositivo: String, vararg movimientos: Triple<Long, String, Int>): JsonArray {
        val items = movimientos.joinToString(",") { (articuloId, tipo, cantidad) ->
            """{"id":"${UUID.randomUUID()}","articuloId":$articuloId,"tipo":"$tipo","cantidad":$cantidad,"fechaDispositivo":"${OffsetDateTime.now()}"}"""
        }
        return post("movimientos", """{"dispositivoId":"$dispositivo","movimientos":[$items]}""", token)
            .jsonObject.getValue("resultados").jsonArray
    }

    fun loteCrudo(token: String, cuerpo: String): JsonArray =
        post("movimientos", cuerpo, token).jsonObject.getValue("resultados").jsonArray

    private fun get(ruta: String, token: String?) = ejecutar(Request.Builder().url(url.trimEnd('/') + "/" + ruta), token)
    private fun post(ruta: String, cuerpo: String, token: String?) =
        ejecutar(Request.Builder().url(url.trimEnd('/') + "/" + ruta).post(cuerpo.toRequestBody(tipoJson)), token)

    private fun ejecutar(b: Request.Builder, token: String?) =
        http.newCall(b.apply { token?.let { header("Authorization", "Bearer $it") } }.build()).execute().use { r ->
            check(r.isSuccessful) { "HTTP ${r.code}" }
            Json.parseToJsonElement(r.body!!.string())
        }

    /** Simula la pérdida de red del dispositivo (lo que ve el indicador "Modo Offline"). */
    fun simularSinRed() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val red = cm.activeNetwork ?: ShadowNetwork.newInstance(1)
        shadowOf(cm).networkCallbacks.forEach { it.onLost(red) }
    }

    /** En Robolectric la red no figura como validada: se simula una red Wi-Fi con Internet. */
    fun simularRedValidada() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val red = cm.activeNetwork ?: ShadowNetwork.newInstance(1)
        val caps = ShadowNetworkCapabilities.newInstance()
        shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(cm).setNetworkCapabilities(red, caps)
        shadowOf(cm).networkCallbacks.forEach { it.onCapabilitiesChanged(red, caps) }
    }
}
