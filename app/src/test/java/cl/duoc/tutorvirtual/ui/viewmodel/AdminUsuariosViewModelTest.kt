package cl.duoc.tutorvirtual.ui.viewmodel

import androidx.lifecycle.ViewModel
import cl.duoc.tutorvirtual.MainDispatcherRule
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistemaFactory
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdminUsuariosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var authRepository: AuthRepository

    private val docente = UsuarioSistemaFactory.crear(
        id = 2L,
        nombre = "Nelson Melo",
        rut = "12.456.789-0",
        grado = "Docente Guía",
        email = "nelson.melo@esucar.cl",
        rol = RolUsuario.PROFESOR_GUIA,
        asignatura = "Metodología",
        temaTesis = "Supervisión",
        profesorGuia = "N/A",
        direccion = "ESUCAR"
    )

    @Before
    fun setUp() {
        authRepository = mockk()
        coEvery { authRepository.listarUsuarios(any()) } returns ResultadoOperacion.Exito(listOf(docente))
    }

    @Test
    fun `cargarUsuarios, crearUsuarioConRol, cambiarRolYEstado y eliminarUsuario cubren exito y errores`() = runTest {
        val vm = AdminUsuariosViewModel(authRepository)
        assertEquals(1, vm.uiState.value.usuarios.size)

        // Error de carga
        coEvery { authRepository.listarUsuarios(RolUsuario.COORDINADOR) } returns ResultadoOperacion.Error("Sin permisos", 403)
        vm.cargarUsuarios(RolUsuario.COORDINADOR)
        assertEquals("Sin permisos", vm.uiState.value.error)

        // Validación al crear
        vm.crearUsuarioConRol("A", "malo", "malo", "123", RolUsuario.PROFESOR_GUIA)
        assertNotNull(vm.uiState.value.error)

        // Crear usuario OK y Error
        coEvery { authRepository.listarUsuarios(any()) } returns ResultadoOperacion.Exito(listOf(docente))
        coEvery { authRepository.crearUsuarioAdmin(any()) } returns ResultadoOperacion.Exito(docente, "Creado")
        vm.crearUsuarioConRol("Nelson Melo", "12.456.789-0", "nelson@esucar.cl", "Clave2026!", RolUsuario.PROFESOR_GUIA)
        assertEquals("Creado", vm.uiState.value.mensaje)

        coEvery { authRepository.crearUsuarioAdmin(any()) } returns ResultadoOperacion.Error("Duplicado", 409)
        vm.crearUsuarioConRol("Nelson Melo", "12.456.789-0", "nelson@esucar.cl", "Clave2026!", RolUsuario.PROFESOR_GUIA)
        assertEquals("Duplicado", vm.uiState.value.error)

        // Cambiar rol y estado
        coEvery { authRepository.actualizarUsuario(2L, any()) } returns ResultadoOperacion.Exito(docente, "Actualizado")
        vm.cambiarRolYEstado(2L, RolUsuario.COORDINADOR, true)
        assertEquals("Actualizado", vm.uiState.value.mensaje)

        coEvery { authRepository.actualizarUsuario(2L, any()) } returns ResultadoOperacion.Error("Error 403", 403)
        vm.cambiarRolYEstado(2L, RolUsuario.COORDINADOR, false)
        assertEquals("Error 403", vm.uiState.value.error)

        // Eliminar usuario
        coEvery { authRepository.eliminarUsuario(2L) } returns ResultadoOperacion.Exito(Unit, "Eliminado")
        vm.eliminarUsuario(2L)
        assertEquals("Eliminado", vm.uiState.value.mensaje)

        coEvery { authRepository.eliminarUsuario(2L) } returns ResultadoOperacion.Error("No permitido", 403)
        vm.eliminarUsuario(2L)
        assertEquals("No permitido", vm.uiState.value.error)
    }

    @Test
    fun `factory crea AdminUsuariosViewModel y rechaza otro tipo`() {
        val factory = AdminUsuariosViewModel.factory(authRepository)
        assertNotNull(factory.create(AdminUsuariosViewModel::class.java))

        class OtroVm : ViewModel()
        assertThrows(IllegalArgumentException::class.java) {
            factory.create(OtroVm::class.java)
        }
    }
}
