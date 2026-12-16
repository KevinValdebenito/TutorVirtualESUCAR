package cl.duoc.tutorvirtual.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.remote.RegisterRequestDto
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import cl.duoc.tutorvirtual.domain.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val mensajeInfo: String? = null
)

data class RegisterUiState(
    val nombre: String = "",
    val rut: String = "",
    val grado: String = "Cabo 1°",
    val email: String = "",
    val password: String = "",
    val confirmarPassword: String = "",
    val rol: RolUsuario = RolUsuario.ESTUDIANTE,
    val asignatura: String = "Trabajo de Título I",
    val errorNombre: String? = null,
    val errorRut: String? = null,
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val errorConfirmarPassword: String? = null,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val registroExitoso: Boolean = false,
    val mensajeExito: String? = null
)

data class RecoverUiState(
    val paso: Int = 1,
    val email: String = "",
    val rut: String = "",
    val codigoGeneradoDemo: String? = null,
    val avisoModoEvaluacion: String? = null,
    val codigoIngresado: String = "",
    val nuevaPassword: String = "",
    val confirmarNuevaPassword: String = "",
    val errorEmail: String? = null,
    val errorRut: String? = null,
    val errorCodigo: String? = null,
    val errorNuevaPassword: String? = null,
    val errorConfirmarNuevaPassword: String? = null,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val completado: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val usuarioActual: StateFlow<UsuarioSistema?> = authRepository.usuarioActualFlow

    private val _hostServidor = MutableStateFlow(authRepository.obtenerHostServidor())
    val hostServidor: StateFlow<String> = _hostServidor.asStateFlow()

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    private val _recoverState = MutableStateFlow(RecoverUiState())
    val recoverState: StateFlow<RecoverUiState> = _recoverState.asStateFlow()

    // ==================== CONFIGURACIÓN SERVIDOR ====================

    fun actualizarHostServidor(nuevoHost: String) {
        authRepository.actualizarHostServidor(nuevoHost)
        _hostServidor.value = authRepository.obtenerHostServidor()
        _loginState.update {
            it.copy(
                errorGeneral = null,
                mensajeInfo = "Servidor configurado en ${_hostServidor.value}:8081"
            )
        }
    }

    // ==================== LOGIN ====================

    fun onLoginEmailChange(valor: String) {
        _loginState.update {
            it.copy(email = valor, errorEmail = null, errorGeneral = null, mensajeInfo = null)
        }
    }

    fun onLoginPasswordChange(valor: String) {
        _loginState.update {
            it.copy(password = valor, errorPassword = null, errorGeneral = null, mensajeInfo = null)
        }
    }

    fun precargarCredencialesDemo(email: String, password: String) {
        _loginState.update {
            it.copy(
                email = email,
                password = password,
                errorEmail = null,
                errorPassword = null,
                errorGeneral = null,
                mensajeInfo = "Credenciales de prueba cargadas. Pulsa «Iniciar sesión»."
            )
        }
    }

    fun iniciarSesion() {
        val actual = _loginState.value
        val errEmail = AuthValidator.validarEmail(actual.email)
        val errPass = AuthValidator.validarPassword(actual.password)

        if (errEmail != null || errPass != null) {
            _loginState.update {
                it.copy(errorEmail = errEmail, errorPassword = errPass, errorGeneral = null)
            }
            return
        }

        viewModelScope.launch {
            _loginState.update { it.copy(cargando = true, errorGeneral = null, mensajeInfo = null) }
            when (val res = authRepository.iniciarSesion(actual.email, actual.password)) {
                is ResultadoOperacion.Exito -> {
                    _loginState.value = LoginUiState()
                }
                is ResultadoOperacion.Error -> {
                    _loginState.update {
                        it.copy(cargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }

    fun cerrarSesion() {
        authRepository.cerrarSesion()
        _loginState.value = LoginUiState(mensajeInfo = "Sesión cerrada correctamente.")
    }

    // ==================== REGISTRO ====================

    fun onRegisterNombreChange(valor: String) {
        _registerState.update { it.copy(nombre = valor, errorNombre = null, errorGeneral = null) }
    }

    fun onRegisterRutChange(valor: String) {
        _registerState.update { it.copy(rut = valor, errorRut = null, errorGeneral = null) }
    }

    fun onRegisterGradoChange(valor: String) {
        _registerState.update { it.copy(grado = valor, errorGeneral = null) }
    }

    fun onRegisterEmailChange(valor: String) {
        _registerState.update { it.copy(email = valor, errorEmail = null, errorGeneral = null) }
    }

    fun onRegisterPasswordChange(valor: String) {
        _registerState.update { it.copy(password = valor, errorPassword = null, errorGeneral = null) }
    }

    fun onRegisterConfirmarPasswordChange(valor: String) {
        _registerState.update {
            it.copy(confirmarPassword = valor, errorConfirmarPassword = null, errorGeneral = null)
        }
    }

    fun onRegisterRolChange(rol: RolUsuario) {
        val gradoSugerido = when (rol) {
            RolUsuario.ESTUDIANTE -> "Cabo 1°"
            RolUsuario.PROFESOR_GUIA -> "Docente Guía"
            RolUsuario.COORDINADOR -> "Suboficial Mayor"
            RolUsuario.ADMINISTRADOR -> "Administrador TI"
        }
        _registerState.update { it.copy(rol = rol, grado = gradoSugerido, errorGeneral = null) }
    }

    fun onRegisterAsignaturaChange(valor: String) {
        _registerState.update { it.copy(asignatura = valor, errorGeneral = null) }
    }

    fun limpiarEstadoRegistro() {
        _registerState.value = RegisterUiState()
    }

    fun registrarUsuario() {
        val s = _registerState.value
        val errNombre = AuthValidator.validarNombre(s.nombre)
        val errRut = AuthValidator.validarRut(s.rut)
        val errEmail = AuthValidator.validarEmail(s.email)
        val errPass = AuthValidator.validarPassword(s.password)
        val errConfirm = AuthValidator.validarConfirmacionPassword(s.password, s.confirmarPassword)

        if (listOfNotNull(errNombre, errRut, errEmail, errPass, errConfirm).isNotEmpty()) {
            _registerState.update {
                it.copy(
                    errorNombre = errNombre,
                    errorRut = errRut,
                    errorEmail = errEmail,
                    errorPassword = errPass,
                    errorConfirmarPassword = errConfirm,
                    errorGeneral = null
                )
            }
            return
        }

        viewModelScope.launch {
            _registerState.update { it.copy(cargando = true, errorGeneral = null) }
            val dto = RegisterRequestDto(
                nombre = s.nombre.trim(),
                rut = s.rut.trim(),
                grado = s.grado.trim().ifBlank { s.rol.nombreVisible },
                email = s.email.trim().lowercase(),
                password = s.password,
                rol = s.rol.name,
                asignatura = s.asignatura.trim().ifBlank { "Trabajo de Título I" }
            )
            when (val res = authRepository.registrarUsuario(dto)) {
                is ResultadoOperacion.Exito -> {
                    _registerState.update {
                        it.copy(
                            cargando = false,
                            registroExitoso = true,
                            mensajeExito = res.mensaje.ifBlank { "Usuario registrado exitosamente." }
                        )
                    }
                    _loginState.update {
                        it.copy(
                            email = dto.email,
                            password = "",
                            mensajeInfo = "Cuenta creada. Inicia sesión con tu correo y contraseña."
                        )
                    }
                }
                is ResultadoOperacion.Error -> {
                    _registerState.update {
                        it.copy(cargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }

    // ==================== RECUPERACIÓN DE CONTRASEÑA ====================

    fun onRecoverEmailChange(valor: String) {
        _recoverState.update { it.copy(email = valor, errorEmail = null, errorGeneral = null) }
    }

    fun onRecoverRutChange(valor: String) {
        _recoverState.update { it.copy(rut = valor, errorRut = null, errorGeneral = null) }
    }

    fun onRecoverCodigoChange(valor: String) {
        _recoverState.update { it.copy(codigoIngresado = valor, errorCodigo = null, errorGeneral = null) }
    }

    fun onRecoverNuevaPasswordChange(valor: String) {
        _recoverState.update {
            it.copy(nuevaPassword = valor, errorNuevaPassword = null, errorGeneral = null)
        }
    }

    fun onRecoverConfirmarNuevaPasswordChange(valor: String) {
        _recoverState.update {
            it.copy(
                confirmarNuevaPassword = valor,
                errorConfirmarNuevaPassword = null,
                errorGeneral = null
            )
        }
    }

    fun limpiarEstadoRecuperacion() {
        _recoverState.value = RecoverUiState()
    }

    fun solicitarCodigoRecuperacion() {
        val s = _recoverState.value
        val errEmail = AuthValidator.validarEmail(s.email)
        val errRut = AuthValidator.validarRut(s.rut)

        if (errEmail != null || errRut != null) {
            _recoverState.update {
                it.copy(errorEmail = errEmail, errorRut = errRut, errorGeneral = null)
            }
            return
        }

        viewModelScope.launch {
            _recoverState.update { it.copy(cargando = true, errorGeneral = null) }
            when (val res = authRepository.solicitarRecuperacion(s.email, s.rut)) {
                is ResultadoOperacion.Exito -> {
                    _recoverState.update {
                        it.copy(
                            cargando = false,
                            paso = 2,
                            codigoGeneradoDemo = res.datos.codigoTemporal,
                            avisoModoEvaluacion = res.datos.avisoModoEvaluacion,
                            mensajeExito = res.datos.mensaje
                        )
                    }
                }
                is ResultadoOperacion.Error -> {
                    _recoverState.update {
                        it.copy(cargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }

    fun restablecerPassword() {
        val s = _recoverState.value
        val errCodigo = AuthValidator.validarCodigoRecuperacion(s.codigoIngresado)
        val errPass = AuthValidator.validarPassword(s.nuevaPassword)
        val errConfirm = AuthValidator.validarConfirmacionPassword(
            s.nuevaPassword,
            s.confirmarNuevaPassword
        )

        if (listOfNotNull(errCodigo, errPass, errConfirm).isNotEmpty()) {
            _recoverState.update {
                it.copy(
                    errorCodigo = errCodigo,
                    errorNuevaPassword = errPass,
                    errorConfirmarNuevaPassword = errConfirm,
                    errorGeneral = null
                )
            }
            return
        }

        viewModelScope.launch {
            _recoverState.update { it.copy(cargando = true, errorGeneral = null) }
            when (val res = authRepository.restablecerPassword(
                email = s.email,
                codigo = s.codigoIngresado,
                nuevaPassword = s.nuevaPassword
            )) {
                is ResultadoOperacion.Exito -> {
                    _recoverState.update {
                        it.copy(
                            cargando = false,
                            completado = true,
                            mensajeExito = "Contraseña restablecida correctamente."
                        )
                    }
                    _loginState.update {
                        it.copy(
                            email = s.email.trim().lowercase(),
                            password = "",
                            mensajeInfo = "Contraseña actualizada. Ya puedes iniciar sesión."
                        )
                    }
                }
                is ResultadoOperacion.Error -> {
                    _recoverState.update {
                        it.copy(cargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                        return AuthViewModel(authRepository) as T
                    }
                    throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
                }
            }
    }
}
