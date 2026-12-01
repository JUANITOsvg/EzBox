package com.boxco.ezbox.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.boxco.ezbox.domain.model.Sesion
import com.boxco.ezbox.domain.repository.DispositivoProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Instant
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ezbox_prefs")

/**
 * Sesión del operario (token), id del dispositivo y metadatos de sincronización.
 * Son pocos pares clave-valor: no requieren una base relacional.
 */
class PreferenciasStore(context: Context) : DispositivoProvider {

    private val store = context.applicationContext.dataStore

    private object K {
        val TOKEN = stringPreferencesKey("token")
        val USUARIO_ID = longPreferencesKey("usuario_id")
        val USUARIO_NOMBRE = stringPreferencesKey("usuario_nombre")
        val EXPIRA_EN = longPreferencesKey("expira_en")
        val REAUTENTICAR = booleanPreferencesKey("reautenticar")
        val SESION_LISTA = booleanPreferencesKey("sesion_lista")
        val DISPOSITIVO_ID = stringPreferencesKey("dispositivo_id")
        val ULTIMA_SYNC = longPreferencesKey("ultima_sync")
        val CURSOR_ARTICULOS = longPreferencesKey("cursor_articulos")
        val CURSOR_MOVIMIENTOS = longPreferencesKey("cursor_movimientos")
    }

    private val datos: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val sesion: Flow<Sesion?> = datos.map { it.aSesion() }

    /** Sesión solo cuando terminó la configuración inicial (catálogo descargado). La usa la UI. */
    val sesionLista: Flow<Sesion?> = datos.map { p -> p.aSesion()?.takeIf { p[K.SESION_LISTA] == true } }
    val requiereReautenticacion: Flow<Boolean> = datos.map { it[K.REAUTENTICAR] ?: false }
    val ultimaSincronizacion: Flow<Instant?> = datos.map { p -> p[K.ULTIMA_SYNC]?.let(Instant::ofEpochMilli) }

    suspend fun sesionActual(): Sesion? = sesion.first()

    suspend fun guardarSesion(s: Sesion) {
        store.edit {
            it[K.TOKEN] = s.token
            it[K.USUARIO_ID] = s.usuarioId
            it[K.USUARIO_NOMBRE] = s.nombre
            it[K.EXPIRA_EN] = s.expiraEn.toEpochMilli()
            it[K.REAUTENTICAR] = false
            it[K.SESION_LISTA] = false
        }
    }

    suspend fun marcarSesionLista() {
        store.edit { it[K.SESION_LISTA] = true }
    }

    /** Cierra la sesión. Los movimientos pendientes NO se borran: se envían al reingresar. */
    suspend fun limpiarSesion() {
        store.edit {
            it.remove(K.TOKEN)
            it.remove(K.USUARIO_ID)
            it.remove(K.USUARIO_NOMBRE)
            it.remove(K.EXPIRA_EN)
            it.remove(K.REAUTENTICAR)
            it.remove(K.SESION_LISTA)
        }
    }

    /** Borra todas las preferencias (sesión, dispositivo y cursores). Lo usan las pruebas. */
    suspend fun reiniciar() {
        store.edit { it.clear() }
    }

    suspend fun marcarReautenticacion(valor: Boolean) {
        store.edit { it[K.REAUTENTICAR] = valor }
    }

    override suspend fun dispositivoId(): String {
        var id: String? = null
        store.edit { p ->
            id = p[K.DISPOSITIVO_ID] ?: UUID.randomUUID().toString().also { p[K.DISPOSITIVO_ID] = it }
        }
        return checkNotNull(id)
    }

    suspend fun cursores(): Pair<Long?, Long?> {
        val p = datos.first()
        return p[K.CURSOR_ARTICULOS] to p[K.CURSOR_MOVIMIENTOS]
    }

    suspend fun guardarSincronizacion(momento: Instant, cursorArticulos: Long?, cursorMovimientos: Long?) {
        store.edit { p ->
            p[K.ULTIMA_SYNC] = momento.toEpochMilli()
            cursorArticulos?.let { p[K.CURSOR_ARTICULOS] = it }
            cursorMovimientos?.let { p[K.CURSOR_MOVIMIENTOS] = it }
        }
    }

    private fun Preferences.aSesion(): Sesion? {
        val token = this[K.TOKEN] ?: return null
        val id = this[K.USUARIO_ID] ?: return null
        return Sesion(
            usuarioId = id,
            nombre = this[K.USUARIO_NOMBRE].orEmpty(),
            token = token,
            expiraEn = Instant.ofEpochMilli(this[K.EXPIRA_EN] ?: 0L),
        )
    }
}
