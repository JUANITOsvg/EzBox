package com.boxco.ezbox.e2e

import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/**
 * Proxy TCP entre la app y el servidor real, para simular la red del depósito:
 * - [conectar]: deja pasar todo.
 * - [sinRed]: rechaza las conexiones (equivale al modo avión o al servidor apagado).
 * - [cortarRespuestas]: el pedido llega al servidor pero la conexión se corta antes de la respuesta
 *   (corte durante el envío: el servidor registró el lote y la app no se enteró).
 */
class ProxyRed(private val puerto: Int, private val puertoDestino: Int = 8080) : AutoCloseable {

    private enum class Modo { CONECTADO, SIN_RED, CORTA_RESPUESTA }

    @Volatile private var modo = Modo.CONECTADO
    @Volatile private var escucha: ServerSocket? = null
    private val conexiones = CopyOnWriteArrayList<Socket>()

    fun conectar() { cerrarConexiones(); modo = Modo.CONECTADO; abrir() }

    fun sinRed() {
        modo = Modo.SIN_RED
        escucha?.close()
        cerrarConexiones()
    }

    fun cortarRespuestas() { cerrarConexiones(); modo = Modo.CORTA_RESPUESTA; abrir() }

    override fun close() = sinRed()

    private fun abrir() {
        if (escucha?.isClosed == false) return
        val ss = ServerSocket().apply { reuseAddress = true; bind(InetSocketAddress("127.0.0.1", puerto)) }
        escucha = ss
        thread(isDaemon = true, name = "proxy-$puerto") {
            while (!ss.isClosed) {
                val cliente = runCatching { ss.accept() }.getOrNull() ?: break
                runCatching { atender(cliente) }.onFailure { runCatching { cliente.close() } }
            }
        }
    }

    private fun atender(cliente: Socket) {
        val destino = Socket("127.0.0.1", puertoDestino)
        conexiones += cliente
        conexiones += destino
        thread(isDaemon = true) { copiar(cliente.getInputStream(), destino.getOutputStream(), cortar = false, cliente, destino) }
        thread(isDaemon = true) { copiar(destino.getInputStream(), cliente.getOutputStream(), cortar = true, cliente, destino) }
    }

    private fun copiar(entrada: InputStream, salida: OutputStream, cortar: Boolean, vararg sockets: Socket) {
        val buffer = ByteArray(8192)
        try {
            while (true) {
                val n = entrada.read(buffer)
                if (n < 0) break
                // La respuesta del servidor ya existe: se descarta y se corta la conexión.
                if (cortar && modo == Modo.CORTA_RESPUESTA) break
                salida.write(buffer, 0, n)
                salida.flush()
            }
        } catch (_: Exception) {
        } finally {
            sockets.forEach { runCatching { it.close() } }
        }
    }

    private fun cerrarConexiones() {
        conexiones.forEach { runCatching { it.close() } }
        conexiones.clear()
    }
}
