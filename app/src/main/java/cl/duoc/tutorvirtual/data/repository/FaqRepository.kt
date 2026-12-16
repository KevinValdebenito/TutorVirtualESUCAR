package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.FaqLocalDataSource
import cl.duoc.tutorvirtual.data.local.SesionDataSource
import cl.duoc.tutorvirtual.data.model.PreguntaFrecuente
import cl.duoc.tutorvirtual.data.remote.AcademicoApiService
import cl.duoc.tutorvirtual.data.remote.ApiErrorDto
import cl.duoc.tutorvirtual.data.remote.BackendRetrofitFactory
import cl.duoc.tutorvirtual.data.remote.FaqRequestDto
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

interface FaqRepository {
    suspend fun obtenerFaqs(categoria: String? = null, query: String? = null): List<PreguntaFrecuente>
    suspend fun obtenerCategorias(): List<String>
    suspend fun crearFaq(categoria: String, pregunta: String, respuesta: String): ResultadoOperacion<PreguntaFrecuente>
    suspend fun actualizarFaq(id: Long, categoria: String, pregunta: String, respuesta: String): ResultadoOperacion<PreguntaFrecuente>
    suspend fun eliminarFaq(id: Long): ResultadoOperacion<Unit>
}

class FaqRepositoryImpl(
    private val localDataSource: FaqLocalDataSource,
    private val sesionDataSource: SesionDataSource? = null,
    private val apiProvider: (String, () -> String?) -> AcademicoApiService = { host, tokenProvider ->
        BackendRetrofitFactory.crearAcademicoApi(host, tokenProvider)
    }
) : FaqRepository {

    private val gson = Gson()

    private fun api(): AcademicoApiService? {
        val ds = sesionDataSource ?: return null
        if (ds.obtenerToken().isNullOrBlank()) return null
        return apiProvider(ds.obtenerHostServidor(), ds::obtenerToken)
    }

    override suspend fun obtenerFaqs(categoria: String?, query: String?): List<PreguntaFrecuente> =
        withContext(Dispatchers.IO) {
            val remote = api()
            if (remote != null) {
                try {
                    val catParam = categoria?.takeIf { it.isNotBlank() && !it.equals("Todas", ignoreCase = true) }
                    val qParam = query?.takeIf { it.isNotBlank() }
                    val remotos = remote.listarFaqs(catParam, qParam).map { it.aDominio() }
                    if (catParam == null && qParam == null) {
                        localDataSource.reemplazarFaqs(remotos)
                    }
                    return@withContext remotos
                } catch (_: HttpException) {
                    // Fallback a SQLite local
                } catch (_: IOException) {
                    // Fallback a SQLite local
                }
            }
            localDataSource.obtenerFaqs(categoria, query)
        }

    override suspend fun obtenerCategorias(): List<String> =
        withContext(Dispatchers.IO) {
            val remote = api()
            if (remote != null) {
                try {
                    return@withContext listOf("Todas") + remote.listarCategoriasFaq()
                } catch (_: HttpException) {
                    // Fallback local
                } catch (_: IOException) {
                    // Fallback local
                }
            }
            localDataSource.obtenerCategorias()
        }

    override suspend fun crearFaq(
        categoria: String,
        pregunta: String,
        respuesta: String
    ): ResultadoOperacion<PreguntaFrecuente> = withContext(Dispatchers.IO) {
        val remote = api() ?: return@withContext ResultadoOperacion.Error("Requiere sesión activa con academico-service.")
        try {
            val creada = remote.crearFaq(FaqRequestDto(categoria.trim(), pregunta.trim(), respuesta.trim())).aDominio()
            ResultadoOperacion.Exito(creada, "Pregunta frecuente creada correctamente.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No autorizado para crear FAQs (${e.code()})."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con academico-service (puerto 8082).")
        }
    }

    override suspend fun actualizarFaq(
        id: Long,
        categoria: String,
        pregunta: String,
        respuesta: String
    ): ResultadoOperacion<PreguntaFrecuente> = withContext(Dispatchers.IO) {
        val remote = api() ?: return@withContext ResultadoOperacion.Error("Requiere sesión activa con academico-service.")
        try {
            val actualizada = remote.actualizarFaq(id, FaqRequestDto(categoria.trim(), pregunta.trim(), respuesta.trim())).aDominio()
            ResultadoOperacion.Exito(actualizada, "Pregunta frecuente actualizada.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No autorizado para editar FAQs (${e.code()})."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con academico-service (puerto 8082).")
        }
    }

    override suspend fun eliminarFaq(id: Long): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        val remote = api() ?: return@withContext ResultadoOperacion.Error("Requiere sesión activa con academico-service.")
        try {
            val res = remote.eliminarFaq(id)
            if (res.isSuccessful) {
                ResultadoOperacion.Exito(Unit, "Pregunta frecuente eliminada.")
            } else {
                ResultadoOperacion.Error("No se pudo eliminar la FAQ (HTTP ${res.code()}).", res.code())
            }
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No autorizado para eliminar FAQs."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con academico-service (puerto 8082).")
        }
    }

    private fun extraerMensajeHttp(e: HttpException, defecto: String): String {
        return try {
            val errorJson = e.response()?.errorBody()?.string()
            if (!errorJson.isNullOrBlank()) {
                val parsed = gson.fromJson(errorJson, ApiErrorDto::class.java)
                parsed.mensaje.ifBlank { defecto }
            } else {
                defecto
            }
        } catch (_: Exception) {
            defecto
        }
    }
}
