package cl.duoc.tutorvirtual.ui.viewmodel

import androidx.lifecycle.ViewModel
import cl.duoc.tutorvirtual.MainDispatcherRule
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.model.UsuarioSistemaFactory
import cl.duoc.tutorvirtual.data.remote.RecoverResponseDto
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: AuthViewModel
    private val usuarioFlow = MutableStateFlow<UsuarioSistema?>(null)

    private val estudiante = UsuarioSistemaFactory.crear(
        id = 1L,
        nombre = "Rodrigo Morales",
        rut = "18.345.678-9",
        grado = "Cabo 1°",
        email = "rodrigo.morales@esucar.cl",
        rol = RolUsuario.ESTUDIANTE,
        asignatura = "Trabajo de Título II",
        temaTesis = "Protocolo",
        profesorGuia = "Prof. Nelson Melo",
        direccion = "Macul"
    )

    @Before
    fun setUp() {
        authRepository = mockk(relaxed = true)
        every { authRepository.usuarioActualFlow } returns usuarioFlow
        every { authRepository.obtenerHostServidor() } returns "10.0.2.2"
        viewModel = AuthViewModel(authRepository)
    }

    @Test
    fun `actualizarHostServidor y precargarCredencialesDemo actualizan estado de login`() {
        every { authRepository.obtenerHostServidor() } returns "192.168.1.40"
        viewModel.actualizarHostServidor("192.168.1.40")
        assertEquals("192.168.1.40", viewModel.hostServidor.value)
        assertTrue(viewModel.loginState.value.mensajeInfo!!.contains("192.168.1.40"))

        viewModel.precargarCredencialesDemo("admin@esucar.cl", "Admin2026!")
        assertEquals("admin@esucar.cl", viewModel.loginState.value.email)
        assertEquals("Admin2026!", viewModel.loginState.value.password)
    }

    @Test
    fun `iniciarSesion valida campos y maneja exito, error y cerrarSesion`() = runTest {
        // Campos inválidos
        viewModel.onLoginEmailChange("invalido")
        viewModel.onLoginPasswordChange("123")
        viewModel.iniciarSesion()
        assertNotNull(viewModel.loginState.value.errorEmail)
        assertNotNull(viewModel.loginState.value.errorPassword)

        // Error desde repositorio
        coEvery { authRepository.iniciarSesion(any(), any()) } returns ResultadoOperacion.Error("Clave incorrecta", 401)
        viewModel.onLoginEmailChange("rodrigo.morales@esucar.cl")
        viewModel.onLoginPasswordChange("Mala2026!")
        viewModel.iniciarSesion()
        assertEquals("Clave incorrecta", viewModel.loginState.value.errorGeneral)
        assertFalse(viewModel.loginState.value.cargando)

        // Éxito
        coEvery { authRepository.iniciarSesion(any(), any()) } returns ResultadoOperacion.Exito(estudiante, "OK")
        viewModel.iniciarSesion()
        assertNull(viewModel.loginState.value.errorGeneral)
        assertEquals("", viewModel.loginState.value.email)

        // Cerrar sesión
        viewModel.cerrarSesion()
        verify { authRepository.cerrarSesion() }
        assertTrue(viewModel.loginState.value.mensajeInfo!!.contains("cerrada"))
    }

    @Test
    fun `registrarUsuario valida formulario, sugiere grados por rol y procesa exito y error`() = runTest {
        viewModel.onRegisterRolChange(RolUsuario.PROFESOR_GUIA)
        assertEquals("Docente Guía", viewModel.registerState.value.grado)
        viewModel.onRegisterRolChange(RolUsuario.COORDINADOR)
        assertEquals("Suboficial Mayor", viewModel.registerState.value.grado)
        viewModel.onRegisterRolChange(RolUsuario.ADMINISTRADOR)
        assertEquals("Administrador TI", viewModel.registerState.value.grado)
        viewModel.onRegisterRolChange(RolUsuario.ESTUDIANTE)
        assertEquals("Cabo 1°", viewModel.registerState.value.grado)

        // Validación fallida
        viewModel.registrarUsuario()
        assertNotNull(viewModel.registerState.value.errorNombre)
        assertNotNull(viewModel.registerState.value.errorRut)
        assertNotNull(viewModel.registerState.value.errorEmail)

        // Completar formulario
        viewModel.onRegisterNombreChange("Camila Rojas")
        viewModel.onRegisterRutChange("19.222.333-4")
        viewModel.onRegisterGradoChange("Cabo 2°")
        viewModel.onRegisterEmailChange("CAMILA@esucar.cl")
        viewModel.onRegisterPasswordChange("Esucar2026!")
        viewModel.onRegisterConfirmarPasswordChange("Esucar2026!")
        viewModel.onRegisterAsignaturaChange("Trabajo de Título I")

        coEvery { authRepository.registrarUsuario(any()) } returns ResultadoOperacion.Error("Correo en uso", 409)
        viewModel.registrarUsuario()
        assertEquals("Correo en uso", viewModel.registerState.value.errorGeneral)

        coEvery { authRepository.registrarUsuario(any()) } returns ResultadoOperacion.Exito(estudiante, "Registrado")
        viewModel.registrarUsuario()
        assertTrue(viewModel.registerState.value.registroExitoso)
        assertEquals("camila@esucar.cl", viewModel.loginState.value.email)

        viewModel.limpiarEstadoRegistro()
        assertFalse(viewModel.registerState.value.registroExitoso)
    }

    @Test
    fun `flujo completo de recuperacion y restablecimiento de contrasena`() = runTest {
        // Paso 1 inválido
        viewModel.solicitarCodigoRecuperacion()
        assertNotNull(viewModel.recoverState.value.errorEmail)
        assertNotNull(viewModel.recoverState.value.errorRut)

        // Paso 1 error y éxito
        viewModel.onRecoverEmailChange("rodrigo.morales@esucar.cl")
        viewModel.onRecoverRutChange("18.345.678-9")
        coEvery { authRepository.solicitarRecuperacion(any(), any()) } returns ResultadoOperacion.Error("Límite excedido", 429)
        viewModel.solicitarCodigoRecuperacion()
        assertEquals("Límite excedido", viewModel.recoverState.value.errorGeneral)

        coEvery { authRepository.solicitarRecuperacion(any(), any()) } returns ResultadoOperacion.Exito(
            RecoverResponseDto("Mensaje neutro", "654321", "15 min", "Solo evaluación")
        )
        viewModel.solicitarCodigoRecuperacion()
        assertEquals(2, viewModel.recoverState.value.paso)
        assertEquals("654321", viewModel.recoverState.value.codigoGeneradoDemo)
        assertEquals("Solo evaluación", viewModel.recoverState.value.avisoModoEvaluacion)

        // Paso 2 inválido
        viewModel.restablecerPassword()
        assertNotNull(viewModel.recoverState.value.errorCodigo)
        assertNotNull(viewModel.recoverState.value.errorNuevaPassword)

        // Paso 2 error y éxito
        viewModel.onRecoverCodigoChange("654321")
        viewModel.onRecoverNuevaPasswordChange("NuevaClave2026!")
        viewModel.onRecoverConfirmarNuevaPasswordChange("NuevaClave2026!")

        coEvery { authRepository.restablecerPassword(any(), any(), any()) } returns ResultadoOperacion.Error("Código expirado", 400)
        viewModel.restablecerPassword()
        assertEquals("Código expirado", viewModel.recoverState.value.errorGeneral)

        coEvery { authRepository.restablecerPassword(any(), any(), any()) } returns ResultadoOperacion.Exito(estudiante, "OK")
        viewModel.restablecerPassword()
        assertTrue(viewModel.recoverState.value.completado)

        viewModel.limpiarEstadoRecuperacion()
        assertEquals(1, viewModel.recoverState.value.paso)
    }

    @Test
    fun `factory crea AuthViewModel y rechaza clases desconocidas`() {
        val factory = AuthViewModel.factory(authRepository)
        val creado = factory.create(AuthViewModel::class.java)
        assertNotNull(creado)

        class OtroViewModel : ViewModel()
        assertThrows(IllegalArgumentException::class.java) {
            factory.create(OtroViewModel::class.java)
        }
    }
}
