package cl.duoc.tutorvirtual.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Centraliza la construcción de clientes Retrofit hacia los microservicios propios
 * (`usuarios-service` en 8081 y `academico-service` en 8082), inyectando el JWT Bearer
 * automáticamente cuando el usuario ha iniciado sesión.
 */
object BackendRetrofitFactory {

    const val HOST_EMULADOR = "10.0.2.2"
    const val PUERTO_USUARIOS = 8081
    const val PUERTO_ACADEMICO = 8082

    fun normalizarHost(host: String): String {
        val limpio = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")
        return limpio.ifBlank { HOST_EMULADOR }
    }

    private fun crearHttpClient(tokenProvider: () -> String?): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val token = tokenProvider()
                val reqBuilder = chain.request().newBuilder()
                if (!token.isNullOrBlank()) {
                    reqBuilder.addHeader("Authorization", "Bearer $token")
                }
                chain.proceed(reqBuilder.build())
            }
            .build()
    }

    fun crearUsuariosApi(
        host: String = HOST_EMULADOR,
        tokenProvider: () -> String? = { null }
    ): UsuariosApiService {
        val baseUrl = "http://${normalizarHost(host)}:$PUERTO_USUARIOS/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(crearHttpClient(tokenProvider))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuariosApiService::class.java)
    }

    fun crearAcademicoApi(
        host: String = HOST_EMULADOR,
        tokenProvider: () -> String? = { null }
    ): AcademicoApiService {
        val baseUrl = "http://${normalizarHost(host)}:$PUERTO_ACADEMICO/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(crearHttpClient(tokenProvider))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AcademicoApiService::class.java)
    }
}
