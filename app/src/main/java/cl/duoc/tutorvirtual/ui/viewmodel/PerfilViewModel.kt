package cl.duoc.tutorvirtual.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.TutorApplication
import cl.duoc.tutorvirtual.data.model.PerfilErrores
import cl.duoc.tutorvirtual.data.model.PerfilUiState
import cl.duoc.tutorvirtual.data.remote.UpdateUsuarioRequestDto
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import cl.duoc.tutorvirtual.domain.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PerfilViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as TutorApplication).container
    private val repositorio = container.perfilRepository
    private val authRepository = container.authRepository

    private val preferencias = application.getSharedPreferences(
        "datos_perfil",
        Context.MODE_PRIVATE
    )

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val usuarioActivo = authRepository.usuarioActualFlow.value
                val perfil = usuarioActivo?.aPerfilEstudiante() ?: repositorio.obtenerPerfil()
                val dir = usuarioActivo?.direccion?.takeIf { it.isNotBlank() }
                    ?: (preferencias.getString("direccion", "") ?: "")
                _estado.update {
                    it.copy(
                        nombre = perfil.nombre,
                        correo = perfil.email,
                        direccion = dir,
                        rut = perfil.rut,
                        grado = perfil.grado,
                        asignatura = perfil.asignatura,
                        profesorGuia = perfil.profesorGuia
                    )
                }
            } catch (_: Exception) {
                _estado.update { it.copy(errorMensaje = "No se pudo cargar el perfil") }
            }
        }
    }

    fun onNombreChange(valor: String) {
        _estado.update {
            it.copy(
                nombre = valor,
                errores = it.errores.copy(nombre = null),
                guardadoExitoso = false
            )
        }
    }

    fun onCorreoChange(valor: String) {
        _estado.update {
            it.copy(
                correo = valor,
                errores = it.errores.copy(correo = null),
                guardadoExitoso = false
            )
        }
    }

    fun onDireccionChange(valor: String) {
        _estado.update {
            it.copy(
                direccion = valor,
                errores = it.errores.copy(direccion = null),
                guardadoExitoso = false
            )
        }
    }

    fun onClaveChange(valor: String) {
        _estado.update {
            it.copy(
                clave = valor,
                errores = it.errores.copy(clave = null),
                guardadoExitoso = false
            )
        }
    }

    fun validarFormulario(): Boolean {
        val actual = _estado.value
        val errNombre = AuthValidator.validarNombre(actual.nombre)
        val errCorreo = AuthValidator.validarEmail(actual.correo)
        val errDireccion = if (actual.direccion.isBlank()) "La dirección es obligatoria" else null
        val errClave = if (actual.clave.isNotBlank()) AuthValidator.validarPassword(actual.clave) else null

        val nuevosErrores = PerfilErrores(
            nombre = errNombre,
            correo = errCorreo,
            direccion = errDireccion,
            clave = errClave
        )

        _estado.update { it.copy(errores = nuevosErrores) }

        return listOfNotNull(errNombre, errCorreo, errDireccion, errClave).isEmpty()
    }

    fun guardar() {
        if (!validarFormulario()) return

        viewModelScope.launch {
            try {
                val actual = _estado.value
                val usuarioActivo = authRepository.usuarioActualFlow.value

                if (usuarioActivo != null) {
                    val resRemoto = authRepository.actualizarUsuario(
                        id = usuarioActivo.id,
                        request = UpdateUsuarioRequestDto(
                            nombre = actual.nombre.trim(),
                            email = actual.correo.trim(),
                            direccion = actual.direccion.trim(),
                            nuevaPassword = actual.clave.takeIf { it.isNotBlank() }
                        )
                    )
                    if (resRemoto is ResultadoOperacion.Error) {
                        if (resRemoto.codigoHttp != null || actual.clave.isNotBlank()) {
                            _estado.update { it.copy(errorMensaje = resRemoto.mensaje) }
                            return@launch
                        }
                    }
                }

                val perfilActual = repositorio.obtenerPerfil()
                val nuevoPerfil = perfilActual.copy(
                    nombre = actual.nombre.trim(),
                    email = actual.correo.trim()
                )
                val resultado = repositorio.guardarPerfil(nuevoPerfil)

                if (resultado) {
                    preferencias.edit()
                        .putString("direccion", actual.direccion.trim())
                        .apply()

                    _estado.update {
                        it.copy(
                            clave = "",
                            guardadoExitoso = true,
                            errorMensaje = ""
                        )
                    }
                } else {
                    _estado.update { it.copy(errorMensaje = "No se pudo guardar el perfil") }
                }
            } catch (_: Exception) {
                _estado.update { it.copy(errorMensaje = "Ocurrió un error al guardar") }
            }
        }
    }

    fun volverEditar() {
        _estado.update {
            it.copy(
                guardadoExitoso = false,
                clave = "",
                errores = PerfilErrores()
            )
        }
    }
}
