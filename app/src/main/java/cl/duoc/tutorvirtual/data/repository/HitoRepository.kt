package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.HitoLocalDataSource
import cl.duoc.tutorvirtual.data.local.SesionDataSource
import cl.duoc.tutorvirtual.data.model.Avance
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.remote.AcademicoApiService
import cl.duoc.tutorvirtual.data.remote.ApiErrorDto
import cl.duoc.tutorvirtual.data.remote.AvanceRequestDto
import cl.duoc.tutorvirtual.data.remote.BackendRetrofitFactory
import cl.duoc.tutorvirtual.data.remote.HitoRequestDto
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

interface HitoRepository {
    val hitosFlow: StateFlow<List<Hito>>
    val avancesFlow: StateFlow<List<Avance>>
    val estadoSincronizacionFlow: StateFlow<String>

    suspend fun recargarDatos()
    suspend fun obtenerHitos(): List<Hito>
    suspend fun obtenerHitoPorId(id: Long): Hito?
    suspend fun crearHito(
        titulo: String,
        descripcion: String,
        fechaLimite: String,
        formatoRequerido: String = "Documento Word / PDF según norma institucional ESUCAR y APA 7"
    ): ResultadoOperacion<Hito>
    suspend fun evaluarOActualizarHito(
        id: Long,
        nuevoEstado: EstadoHito,
        nuevoPorcentaje: Int,
        comentariosDocente: String? = null,
        nuevaFechaLimite: String? = null
    ): ResultadoOperacion<Hito>
    suspend fun eliminarHito(id: Long): ResultadoOperacion<Unit>
    suspend fun actualizarEstadoHito(id: Long, nuevoEstado: EstadoHito, nuevoPorcentaje: Int): Boolean
    suspend fun actualizarFechaLimite(id: Long, fecha: String): Boolean
    suspend fun registrarAvance(avance: Avance): Long
    suspend fun registrarAvanceRemoto(avance: Avance): ResultadoOperacion<Avance>
    suspend fun obtenerAvancesPorHito(hitoId: Long): List<Avance>
    suspend fun eliminarAvance(id: Long): Boolean
    suspend fun eliminarAvanceRemoto(id: Long): ResultadoOperacion<Unit>
}

class HitoRepositoryImpl(
    private val localDataSource: HitoLocalDataSource,
    private val sesionDataSource: SesionDataSource? = null,
    private val apiProvider: (String, () -> String?) -> AcademicoApiService = { host, tokenProvider ->
        BackendRetrofitFactory.crearAcademicoApi(host, tokenProvider)
    }
) : HitoRepository {

    private val gson = Gson()
    private val _hitosFlow = MutableStateFlow<List<Hito>>(emptyList())
    override val hitosFlow: StateFlow<List<Hito>> = _hitosFlow.asStateFlow()

    private val _avancesFlow = MutableStateFlow<List<Avance>>(emptyList())
    override val avancesFlow: StateFlow<List<Avance>> = _avancesFlow.asStateFlow()

    private val _estadoSincronizacionFlow = MutableStateFlow("Cargando datos locales…")
    override val estadoSincronizacionFlow: StateFlow<String> = _estadoSincronizacionFlow.asStateFlow()

    init {
        _hitosFlow.value = localDataSource.obtenerHitos()
        _avancesFlow.value = localDataSource.obtenerTodosLosAvances()
    }

    private fun api(): AcademicoApiService? {
        val ds = sesionDataSource ?: return null
        if (ds.obtenerToken().isNullOrBlank()) return null
        return apiProvider(ds.obtenerHostServidor(), ds::obtenerToken)
    }

    override suspend fun recargarDatos() = withContext(Dispatchers.IO) {
        val remote = api()
        if (remote != null) {
            try {
                val hitosRemotos = remote.listarHitos().map { it.aDominio() }
                val avancesRemotos = remote.listarAvances().map { it.aDominio() }
                localDataSource.reemplazarHitosYAvances(hitosRemotos, avancesRemotos)
                _hitosFlow.value = hitosRemotos
                _avancesFlow.value = avancesRemotos
                _estadoSincronizacionFlow.value = "Sincronizado con academico-service (8082)"
                return@withContext
            } catch (e: HttpException) {
                _estadoSincronizacionFlow.value = extraerMensajeHttp(e, "Error del servidor (${e.code()}). Mostrando caché local.")
            } catch (_: IOException) {
                _estadoSincronizacionFlow.value = "Modo offline · datos desde SQLite local"
            }
        } else {
            _estadoSincronizacionFlow.value = "Modo local (SQLite)"
        }
        _hitosFlow.value = localDataSource.obtenerHitos()
        _avancesFlow.value = localDataSource.obtenerTodosLosAvances()
    }

    override suspend fun obtenerHitos(): List<Hito> = withContext(Dispatchers.IO) {
        recargarDatos()
        _hitosFlow.value
    }

    override suspend fun obtenerHitoPorId(id: Long): Hito? = withContext(Dispatchers.IO) {
        localDataSource.obtenerHitoPorId(id)
    }

    override suspend fun crearHito(
        titulo: String,
        descripcion: String,
        fechaLimite: String,
        formatoRequerido: String
    ): ResultadoOperacion<Hito> = withContext(Dispatchers.IO) {
        val remote = api()
        if (remote == null) {
            return@withContext ResultadoOperacion.Error("Inicia sesión con el backend activo para crear hitos.")
        }
        try {
            val creado = remote.crearHito(
                HitoRequestDto(
                    titulo = titulo.trim(),
                    descripcion = descripcion.trim(),
                    formatoRequerido = formatoRequerido.trim(),
                    fechaLimite = fechaLimite.trim(),
                    estado = EstadoHito.POR_INICIAR.name,
                    porcentajeAvance = 0
                )
            ).aDominio()
            localDataSource.insertarHito(creado)
            _hitosFlow.value = localDataSource.obtenerHitos()
            _estadoSincronizacionFlow.value = "Hito creado en academico-service"
            ResultadoOperacion.Exito(creado, "Hito creado correctamente.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No autorizado o datos inválidos (${e.code()})."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con academico-service (puerto 8082).")
        }
    }

    override suspend fun evaluarOActualizarHito(
        id: Long,
        nuevoEstado: EstadoHito,
        nuevoPorcentaje: Int,
        comentariosDocente: String?,
        nuevaFechaLimite: String?
    ): ResultadoOperacion<Hito> = withContext(Dispatchers.IO) {
        val actual = localDataSource.obtenerHitoPorId(id)
            ?: return@withContext ResultadoOperacion.Error("Hito no encontrado.")
        val fechaFinal = nuevaFechaLimite?.trim()?.ifBlank { actual.fechaLimite } ?: actual.fechaLimite
        val comentariosFinales = comentariosDocente ?: actual.comentariosDocente

        val remote = api()
        if (remote != null) {
            try {
                val actualizado = remote.actualizarHito(
                    id,
                    HitoRequestDto(
                        titulo = actual.titulo,
                        descripcion = actual.descripcion,
                        formatoRequerido = actual.formatoRequerido,
                        fechaLimite = fechaFinal,
                        estado = nuevoEstado.name,
                        porcentajeAvance = nuevoPorcentaje.coerceIn(0, 100),
                        comentariosDocente = comentariosFinales,
                        criteriosEvaluacion = actual.criteriosEvaluacion
                    )
                ).aDominio()
                localDataSource.actualizarHitoCompleto(actualizado)
                _hitosFlow.value = localDataSource.obtenerHitos()
                _estadoSincronizacionFlow.value = "Hito actualizado en academico-service"
                return@withContext ResultadoOperacion.Exito(actualizado, "Hito actualizado correctamente.")
            } catch (e: HttpException) {
                return@withContext ResultadoOperacion.Error(
                    extraerMensajeHttp(e, "No tienes permisos para modificar este hito (${e.code()})."),
                    e.code()
                )
            } catch (_: IOException) {
                // Fallback a SQLite local para no bloquear modo offline
            }
        }

        val copiaLocal = actual.copy(
            fechaLimite = fechaFinal,
            estado = nuevoEstado,
            porcentajeAvance = nuevoPorcentaje.coerceIn(0, 100),
            comentariosDocente = comentariosFinales
        )
        localDataSource.actualizarHitoCompleto(copiaLocal)
        _hitosFlow.value = localDataSource.obtenerHitos()
        _estadoSincronizacionFlow.value = "Guardado localmente (modo offline)"
        ResultadoOperacion.Exito(copiaLocal, "Actualizado localmente (sin conexión al servidor).")
    }

    override suspend fun eliminarHito(id: Long): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        val remote = api()
        if (remote == null) {
            return@withContext ResultadoOperacion.Error("Inicia sesión con el backend activo para eliminar hitos.")
        }
        try {
            val res = remote.eliminarHito(id)
            if (res.isSuccessful) {
                localDataSource.eliminarHito(id)
                _hitosFlow.value = localDataSource.obtenerHitos()
                _avancesFlow.value = localDataSource.obtenerTodosLosAvances()
                _estadoSincronizacionFlow.value = "Hito eliminado en academico-service"
                ResultadoOperacion.Exito(Unit, "Hito eliminado correctamente.")
            } else {
                ResultadoOperacion.Error("No se pudo eliminar el hito (HTTP ${res.code()}).", res.code())
            }
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No tienes permisos para eliminar hitos."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con academico-service (puerto 8082).")
        }
    }

    override suspend fun actualizarEstadoHito(
        id: Long,
        nuevoEstado: EstadoHito,
        nuevoPorcentaje: Int
    ): Boolean {
        return evaluarOActualizarHito(id, nuevoEstado, nuevoPorcentaje) is ResultadoOperacion.Exito
    }

    override suspend fun actualizarFechaLimite(id: Long, fecha: String): Boolean {
        val actual = obtenerHitoPorId(id) ?: return false
        return evaluarOActualizarHito(
            id = id,
            nuevoEstado = actual.estado,
            nuevoPorcentaje = actual.porcentajeAvance,
            nuevaFechaLimite = fecha
        ) is ResultadoOperacion.Exito
    }

    override suspend fun registrarAvance(avance: Avance): Long {
        return when (val res = registrarAvanceRemoto(avance)) {
            is ResultadoOperacion.Exito -> res.datos.id
            is ResultadoOperacion.Error -> -1L
        }
    }

    override suspend fun registrarAvanceRemoto(avance: Avance): ResultadoOperacion<Avance> = withContext(Dispatchers.IO) {
        val remote = api()
        if (remote != null) {
            try {
                val creado = remote.crearAvance(
                    AvanceRequestDto(
                        hitoId = avance.hitoId,
                        titulo = avance.titulo,
                        descripcion = avance.descripcion,
                        fecha = avance.fecha,
                        horasDedicadas = avance.horasDedicadas,
                        rutaAdjunto = avance.rutaAdjunto
                    )
                ).aDominio()
                recargarDatos()
                return@withContext ResultadoOperacion.Exito(creado, "Avance sincronizado con academico-service.")
            } catch (e: HttpException) {
                return@withContext ResultadoOperacion.Error(
                    extraerMensajeHttp(e, "No autorizado para registrar avances (${e.code()})."),
                    e.code()
                )
            } catch (_: IOException) {
                // Fallback offline en SQLite local
            }
        }

        val idLocal = localDataSource.agregarAvance(avance)
        if (idLocal > 0) {
            _avancesFlow.value = localDataSource.obtenerTodosLosAvances()
            _estadoSincronizacionFlow.value = "Avance guardado en SQLite local (offline)"
            ResultadoOperacion.Exito(avance.copy(id = idLocal), "Avance guardado localmente.")
        } else {
            ResultadoOperacion.Error("No se pudo guardar el avance.")
        }
    }

    override suspend fun obtenerAvancesPorHito(hitoId: Long): List<Avance> = withContext(Dispatchers.IO) {
        localDataSource.obtenerAvancesPorHito(hitoId)
    }

    override suspend fun eliminarAvance(id: Long): Boolean {
        return eliminarAvanceRemoto(id) is ResultadoOperacion.Exito
    }

    override suspend fun eliminarAvanceRemoto(id: Long): ResultadoOperacion<Unit> = withContext(Dispatchers.IO) {
        val remote = api()
        if (remote != null) {
            try {
                val res = remote.eliminarAvance(id)
                if (res.isSuccessful) {
                    localDataSource.eliminarAvance(id)
                    _avancesFlow.value = localDataSource.obtenerTodosLosAvances()
                    return@withContext ResultadoOperacion.Exito(Unit, "Avance eliminado en academico-service.")
                }
                return@withContext ResultadoOperacion.Error(
                    "No se pudo eliminar el avance (HTTP ${res.code()}).",
                    res.code()
                )
            } catch (e: HttpException) {
                return@withContext ResultadoOperacion.Error(
                    extraerMensajeHttp(e, "No tienes permisos para eliminar este avance."),
                    e.code()
                )
            } catch (_: IOException) {
                // Fallback offline
            }
        }

        val eliminado = localDataSource.eliminarAvance(id)
        if (eliminado) {
            _avancesFlow.value = localDataSource.obtenerTodosLosAvances()
            ResultadoOperacion.Exito(Unit, "Avance eliminado localmente.")
        } else {
            ResultadoOperacion.Error("No se pudo eliminar el avance.")
        }
    }

    private fun extraerMensajeHttp(e: HttpException, defecto: String): String {
        return try {
            val errorJson = e.response()?.errorBody()?.string()
            if (!errorJson.isNullOrBlank()) {
                val parsed = gson.fromJson(errorJson, ApiErrorDto::class.java)
                val detalle = parsed.detalles.values.firstOrNull()
                when {
                    !detalle.isNullOrBlank() -> detalle
                    parsed.mensaje.isNotBlank() -> parsed.mensaje
                    else -> defecto
                }
            } else {
                defecto
            }
        } catch (_: Exception) {
            defecto
        }
    }
}
