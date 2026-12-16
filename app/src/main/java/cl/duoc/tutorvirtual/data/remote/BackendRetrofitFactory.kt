package cl.duoc.tutorvirtual.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Centraliza la construcción de clientes Retrofit hacia los microservicios propios
 * (`usuarios-service` en 8081 y `academico-service` en 8082), separados de la API externa Crossref.
 */
object BackendRetrofitFactory {

    const val HOST_EMULADOR = "10.0.2.2"
    const val PUERTO_USUARIOS = 8081
    const val PUERTO_ACADEMICO = 8082

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    fun normalizarHost(host: String): String {
        val limpio = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")
        return limpio.ifBlank { HOST_EMULADOR }
    }

    fun crearUsuariosApi(host: String = HOST_EMULADOR): UsuariosApiService {
        val baseUrl = "http://${normalizarHost(host)}:$PUERTO_USUARIOS/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuariosApiService::class.java)
    }
}
