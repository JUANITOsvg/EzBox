package com.boxco.ezbox.data.remote

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.net.URI
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Endpoints de la sección "API REST" del documento. */
interface EzBoxApi {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @GET("articulos")
    suspend fun articulos(@Query("actualizadoDesde") actualizadoDesde: String?): List<ArticuloDto>

    @GET("articulos/{codigo}")
    suspend fun articulo(@Path("codigo") codigo: String): ArticuloDto

    @POST("movimientos")
    suspend fun enviarMovimientos(@Body lote: LoteMovimientosRequest): LoteMovimientosResponse

    @GET("movimientos")
    suspend fun movimientos(
        @Query("desde") desde: String?,
        @Query("requiereRevision") requiereRevision: Boolean? = null,
    ): List<MovimientoServidorDto>
}

/** Adjunta el token JWT de la sesión a cada solicitud, salvo al inicio de sesión. */
class AutenticacionInterceptor(private val tokenActual: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath.endsWith("/auth/login")) return chain.proceed(request)
        val token = tokenActual() ?: return chain.proceed(request)
        return chain.proceed(request.newBuilder().header("Authorization", "Bearer $token").build())
    }
}

object RetrofitFactory {
    internal val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    /**
     * HTTPS en un despliegue real. HTTP solo hacia los hosts del entorno local de demostración
     * (10.0.2.2 del emulador y la IP de la red local), los mismos que habilita
     * network_security_config.xml.
     */
    fun crear(baseUrl: String, hostsHttpPermitidos: Set<String>, tokenActual: () -> String?): EzBoxApi {
        val host = URI(baseUrl).host
        require(baseUrl.startsWith("https://") || (baseUrl.startsWith("http://") && host in hostsHttpPermitidos)) {
            "HTTP solo está permitido hacia el entorno local ($hostsHttpPermitidos); en un despliegue real usar HTTPS"
        }
        val cliente = OkHttpClient.Builder()
            .addInterceptor(AutenticacionInterceptor(tokenActual))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(EzBoxApi::class.java)
    }
}

class RetrofitRemoteDataSource(private val api: EzBoxApi) : RemoteDataSource {

    override suspend fun login(email: String, password: String): LoginResponse =
        llamar(esLogin = true) { api.login(LoginRequest(email, password)) }

    override suspend fun articulos(actualizadoDesde: Instant?): List<ArticuloDto> =
        llamar { api.articulos(actualizadoDesde?.toString()) }

    override suspend fun articulo(codigo: String): ArticuloDto? =
        try {
            llamar { api.articulo(codigo) }
        } catch (e: ServidorException) {
            if (e.codigo == 404) null else throw e
        }

    override suspend fun enviarMovimientos(lote: LoteMovimientosRequest): List<ResultadoMovimientoDto> =
        llamar { api.enviarMovimientos(lote).resultados }

    override suspend fun movimientos(desde: Instant?): List<MovimientoServidorDto> =
        llamar { api.movimientos(desde?.toString()) }

    private suspend fun <T> llamar(esLogin: Boolean = false, bloque: suspend () -> T): T =
        try {
            bloque()
        } catch (e: HttpException) {
            when {
                esLogin && e.code() == 401 -> throw CredencialesInvalidasException()
                e.code() == 401 -> throw NoAutorizadoException()
                else -> throw ServidorException(e.code(), e.message())
            }
        } catch (e: SerializationException) {
            throw ServidorException(-1, "Respuesta inválida del servidor")
        }
}
