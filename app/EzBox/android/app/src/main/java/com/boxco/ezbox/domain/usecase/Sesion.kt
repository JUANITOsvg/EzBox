package com.boxco.ezbox.domain.usecase

import com.boxco.ezbox.domain.model.ResultadoLogin
import com.boxco.ezbox.domain.model.ResultadoSync
import com.boxco.ezbox.domain.repository.ArticuloRepository
import com.boxco.ezbox.domain.repository.AuthRepository
import com.boxco.ezbox.domain.repository.ConnectivityObserver
import com.boxco.ezbox.domain.repository.SyncRepository

/**
 * RF01. El inicio de sesión se valida en el servidor (requiere conexión). En el primer uso
 * (catálogo vacío) descarga el catálogo ANTES de habilitar la UI: así un escaneo inmediato
 * no encuentra el catálogo vacío.
 */
class IniciarSesion(
    private val auth: AuthRepository,
    private val articulos: ArticuloRepository,
    private val sync: SyncRepository,
    private val connectivity: ConnectivityObserver,
) {
    suspend operator fun invoke(email: String, password: String): ResultadoLogin {
        if (email.isBlank() || password.isBlank()) return ResultadoLogin.CredencialesInvalidas

        val resultado = auth.iniciarSesion(email.trim(), password)
        if (resultado !is ResultadoLogin.Exito) return resultado

        if (articulos.catalogoVacio()) {
            if (!connectivity.isOnline.value || sync.sincronizar() !is ResultadoSync.Exito) {
                auth.cerrarSesion()
                return ResultadoLogin.RequiereConexion
            }
        }
        // Recién ahora la UI pasa a Inicio: el catálogo ya está disponible para escanear.
        auth.marcarSesionLista()
        // Envía los pendientes que este usuario hubiera dejado con la sesión vencida.
        sync.programarSincronizacion()
        return resultado
    }
}

class CerrarSesion(private val auth: AuthRepository) {
    suspend operator fun invoke() = auth.cerrarSesion()
}

class SincronizarMovimientos(private val sync: SyncRepository) {
    suspend operator fun invoke(): ResultadoSync = sync.sincronizar()
    fun enSegundoPlano() = sync.programarSincronizacion()
}
