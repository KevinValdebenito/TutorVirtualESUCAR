package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.SesionDataSource
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.remote.ApiErrorDto
import cl.duoc.tutorvirtual.data.remote.BackendRetrofitFactory
import cl.duoc.tutorvirtual.data.remote.LoginRequestDto
import cl.duoc.tutorvirtual.data.remote.RecoverPasswordRequestDto
import cl.duoc.tutorvirtual.data.remote.RecoverResponseDto
import cl.duoc.tutorvirtual.data.remote.RegisterRequestDto
import cl.duoc.tutorvirtual.data.remote.ResetPasswordRequestDto
import cl.duoc.tutorvirtual.data.remote.UpdateUsuarioRequestDto
import cl.duoc.tutorvirtual.data.remote.UsuariosApiService
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import java.io.IOException

sealed class ResultadoOperacion<out T> {
    data class Exito<T>(val datos: T, val mensaje: String = "") : ResultadoOperacion<T>()
    data class Error(val mensaje: String, val codigoHttp: Int? = null) : ResultadoOperacion<Nothing>()
}

interface AuthRepository {
    val usuarioActualFlow: StateFlow<UsuarioSistema?>
    fun obtenerHostServidor(): String
    fun actualizarHostServidor(host: String)
    suspend fun iniciarSesion(email: String, password: String): ResultadoOperacion<UsuarioSistema>
    suspend fun registrarUsuario(request: RegisterRequestDto): ResultadoOperacion<UsuarioSistema>
    suspend fun crearUsuarioAdmin(request: RegisterRequestDto): ResultadoOperacion<UsuarioSistema>
    suspend fun solicitarRecuperacion(email: String, rut: String): ResultadoOperacion<RecoverResponseDto>
    suspend fun restablecerPassword(
        email: String,
        codigo: String,
        nuevaPassword: String
    ): ResultadoOperacion<UsuarioSistema>
    suspend fun listarUsuarios(rol: RolUsuario? = null): ResultadoOperacion<List<UsuarioSistema>>
    suspend fun actualizarUsuario(
        id: Long,
        request: UpdateUsuarioRequestDto
    ): ResultadoOperacion<UsuarioSistema>
    suspend fun eliminarUsuario(id: Long): ResultadoOperacion<Unit>
    fun cerrarSesion()
}

class AuthRepositoryImpl(
    private val sesionDataSource: SesionDataSource,
    private val perfilRepository: PerfilRepository,
    private val apiProvider: (String, () -> String?) -> UsuariosApiService = { host, tokenProvider ->
        BackendRetrofitFactory.crearUsuariosApi(host, tokenProvider)
    }
) : AuthRepository {

    private val gson = Gson()
    private val _usuarioActualFlow = MutableStateFlow(cargarSesionSegura())
    override val usuarioActualFlow: StateFlow<UsuarioSistema?> = _usuarioActualFlow.asStateFlow()

    private fun cargarSesionSegura(): UsuarioSistema? {
        val dto = sesionDataSource.obtenerSesion() ?: return null
        val token = sesionDataSource.obtenerToken()
        if (token.isNullOrBlank()) {
            sesionDataSource.limpiarSesion()
            return null
        }
        return try {
            dto.aDominio()
        } catch (_: IllegalArgumentException) {
            sesionDataSource.limpiarSesion()
            null
        }
    }

    private fun api(): UsuariosApiService =
        apiProvider(sesionDataSource.obtenerHostServidor(), sesionDataSource::obtenerToken)

    override fun obtenerHostServidor(): String = sesionDataSource.obtenerHostServidor()

    override fun actualizarHostServidor(host: String) {
        sesionDataSource.guardarHostServidor(host)
    }

    override suspend fun iniciarSesion(
        email: String,
        password: String
    ): ResultadoOperacion<UsuarioSistema> {
        return try {
            require(email.isNotBlank() && password.isNotBlank()) {
                "Debe ingresar correo institucional y contraseña."
            }
            val respuesta = api().login(LoginRequestDto(email.trim(), password))
            val usuarioDominio = respuesta.usuario.aDominio()
            sesionDataSource.guardarSesion(respuesta.usuario, respuesta.token)
            perfilRepository.guardarPerfil(usuarioDominio.aPerfilEstudiante())
            _usuarioActualFlow.value = usuarioDominio
            ResultadoOperacion.Exito(usuarioDominio, respuesta.mensaje)
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Datos de acceso inválidos.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "Correo o contraseña incorrectos."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error(
                "No se pudo conectar con usuarios-service (${obtenerHostServidor()}:8081). " +
                    "Verifica que el backend esté en ejecución."
            )
        }
    }

    override suspend fun registrarUsuario(
        request: RegisterRequestDto
    ): ResultadoOperacion<UsuarioSistema> {
        return try {
            require(request.email.isNotBlank() && request.password.length >= 6) {
                "El correo es obligatorio y la contraseña requiere al menos 6 caracteres."
            }
            val creado = api().register(request)
            val usuarioDominio = creado.aDominio()
            ResultadoOperacion.Exito(
                usuarioDominio,
                "Cuenta creada correctamente como ${usuarioDominio.rol.nombreVisible}."
            )
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Datos de registro inválidos.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No se pudo registrar el usuario."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error(
                "Sin conexión con usuarios-service (${obtenerHostServidor()}:8081). " +
                    "Inicia el backend para completar el registro."
            )
        }
    }

    override suspend fun crearUsuarioAdmin(
        request: RegisterRequestDto
    ): ResultadoOperacion<UsuarioSistema> {
        return try {
            require(request.email.isNotBlank() && request.password.length >= 6) {
                "El correo es obligatorio y la contraseña requiere al menos 6 caracteres."
            }
            val creado = api().crearUsuario(request)
            val usuarioDominio = creado.aDominio()
            ResultadoOperacion.Exito(
                usuarioDominio,
                "Usuario creado con rol ${usuarioDominio.rol.nombreVisible}."
            )
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Datos inválidos al crear usuario.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No autorizado o datos duplicados."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con usuarios-service (${obtenerHostServidor()}:8081).")
        }
    }

    override suspend fun solicitarRecuperacion(
        email: String,
        rut: String
    ): ResultadoOperacion<RecoverResponseDto> {
        return try {
            require(email.isNotBlank() && rut.isNotBlank()) {
                "Debe indicar correo institucional y RUT."
            }
            val respuesta = api().recoverPassword(RecoverPasswordRequestDto(email.trim(), rut.trim()))
            ResultadoOperacion.Exito(respuesta, respuesta.mensaje)
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Datos incompletos para recuperación.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(
                extraerMensajeHttp(e, "No se pudo validar correo y RUT."),
                e.code()
            )
        } catch (_: IOException) {
            ResultadoOperacion.Error(
                "Sin conexión con usuarios-service (${obtenerHostServidor()}:8081)."
            )
        }
    }

    override suspend fun restablecerPassword(
        email: String,
        codigo: String,
        nuevaPassword: String
    ): ResultadoOperacion<UsuarioSistema> {
        return try {
            require(nuevaPassword.length >= 6) {
                "La nueva contraseña debe tener al menos 6 caracteres."
            }
            val respuesta = api().resetPassword(
                ResetPasswordRequestDto(
                    email = email.trim(),
                    codigoRecuperacion = codigo.trim(),
                    nuevaPassword = nuevaPassword
                )
            )
            ResultadoOperacion.Exito(respuesta.usuario.aDominio(), respuesta.mensaje)
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Datos inválidos para restablecer contraseña.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(
                extraerMensajeHttp(e, "Código inválido o expirado."),
                e.code()
            )
        } catch (_: IOException) {
            ResultadoOperacion.Error(
                "Sin conexión con usuarios-service (${obtenerHostServidor()}:8081)."
            )
        }
    }

    override suspend fun listarUsuarios(
        rol: RolUsuario?
    ): ResultadoOperacion<List<UsuarioSistema>> {
        return try {
            val lista = api().listarUsuarios(rol?.name).map { it.aDominio() }
            ResultadoOperacion.Exito(lista)
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Se recibió un rol de usuario inválido desde el servidor.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "Error al consultar usuarios."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con usuarios-service (${obtenerHostServidor()}:8081).")
        }
    }

    override suspend fun actualizarUsuario(
        id: Long,
        request: UpdateUsuarioRequestDto
    ): ResultadoOperacion<UsuarioSistema> {
        return try {
            val actualizado = api().actualizarUsuario(id, request)
            val dominio = actualizado.aDominio()
            if (_usuarioActualFlow.value?.id == id) {
                sesionDataSource.guardarSesion(actualizado, sesionDataSource.obtenerToken().orEmpty())
                perfilRepository.guardarPerfil(dominio.aPerfilEstudiante())
                _usuarioActualFlow.value = dominio
            }
            ResultadoOperacion.Exito(dominio, "Usuario actualizado correctamente.")
        } catch (e: IllegalArgumentException) {
            ResultadoOperacion.Error(e.message ?: "Respuesta con rol inválido desde el servidor.")
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No se pudo actualizar el usuario."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con usuarios-service (${obtenerHostServidor()}:8081).")
        }
    }

    override suspend fun eliminarUsuario(id: Long): ResultadoOperacion<Unit> {
        return try {
            val respuesta = api().eliminarUsuario(id)
            if (respuesta.isSuccessful) {
                ResultadoOperacion.Exito(Unit, "Usuario eliminado correctamente.")
            } else {
                ResultadoOperacion.Error("No se pudo eliminar el usuario (HTTP ${respuesta.code()}).", respuesta.code())
            }
        } catch (e: HttpException) {
            ResultadoOperacion.Error(extraerMensajeHttp(e, "No se pudo eliminar el usuario."), e.code())
        } catch (_: IOException) {
            ResultadoOperacion.Error("Sin conexión con usuarios-service (${obtenerHostServidor()}:8081).")
        }
    }

    override fun cerrarSesion() {
        sesionDataSource.limpiarSesion()
        _usuarioActualFlow.value = null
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
