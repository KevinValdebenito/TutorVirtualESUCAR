package cl.duoc.tutorvirtual.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.remote.RegisterRequestDto
import cl.duoc.tutorvirtual.data.remote.UpdateUsuarioRequestDto
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import cl.duoc.tutorvirtual.domain.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsuariosUiState(
    val usuarios: List<UsuarioSistema> = emptyList(),
    val filtroRol: RolUsuario? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
)

class AdminUsuariosViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsuariosUiState())
    val uiState: StateFlow<AdminUsuariosUiState> = _uiState.asStateFlow()

    init {
        cargarUsuarios()
    }

    fun cargarUsuarios(rol: RolUsuario? = _uiState.value.filtroRol) {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, filtroRol = rol, error = null) }
            when (val res = authRepository.listarUsuarios(rol)) {
                is ResultadoOperacion.Exito -> {
                    _uiState.update { it.copy(cargando = false, usuarios = res.datos) }
                }
                is ResultadoOperacion.Error -> {
                    _uiState.update { it.copy(cargando = false, error = res.mensaje) }
                }
            }
        }
    }

    fun crearUsuarioConRol(
        nombre: String,
        rut: String,
        email: String,
        password: String,
        rol: RolUsuario
    ) {
        val err = AuthValidator.validarNombre(nombre)
            ?: AuthValidator.validarRut(rut)
            ?: AuthValidator.validarEmail(email)
            ?: AuthValidator.validarPassword(password)
        if (err != null) {
            _uiState.update { it.copy(error = err, mensaje = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null, mensaje = null) }
            val dto = RegisterRequestDto(
                nombre = nombre.trim(),
                rut = rut.trim(),
                grado = rol.nombreVisible,
                email = email.trim().lowercase(),
                password = password,
                rol = rol.name,
                asignatura = "Trabajo de Título II"
            )
            when (val res = authRepository.crearUsuarioAdmin(dto)) {
                is ResultadoOperacion.Exito -> {
                    _uiState.update { it.copy(cargando = false, mensaje = res.mensaje) }
                    cargarUsuarios()
                }
                is ResultadoOperacion.Error -> {
                    _uiState.update { it.copy(cargando = false, error = res.mensaje) }
                }
            }
        }
    }

    fun cambiarRolYEstado(id: Long, nuevoRol: RolUsuario, activo: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null, mensaje = null) }
            when (val res = authRepository.actualizarUsuario(
                id,
                UpdateUsuarioRequestDto(rol = nuevoRol.name, activo = activo)
            )) {
                is ResultadoOperacion.Exito -> {
                    _uiState.update { it.copy(mensaje = res.mensaje) }
                    cargarUsuarios()
                }
                is ResultadoOperacion.Error -> {
                    _uiState.update { it.copy(error = res.mensaje) }
                }
            }
        }
    }

    fun eliminarUsuario(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null, mensaje = null) }
            when (val res = authRepository.eliminarUsuario(id)) {
                is ResultadoOperacion.Exito -> {
                    _uiState.update { it.copy(mensaje = res.mensaje) }
                    cargarUsuarios()
                }
                is ResultadoOperacion.Error -> {
                    _uiState.update { it.copy(error = res.mensaje) }
                }
            }
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AdminUsuariosViewModel::class.java)) {
                        return AdminUsuariosViewModel(authRepository) as T
                    }
                    throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
                }
            }
    }
}
