package cl.duoc.tutorvirtual.ui.viewmodel

import android.content.SharedPreferences
import cl.duoc.tutorvirtual.MainDispatcherRule
import cl.duoc.tutorvirtual.TutorApplication
import cl.duoc.tutorvirtual.data.model.Avance
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.PerfilEstudiante
import cl.duoc.tutorvirtual.data.model.PreguntaFrecuente
import cl.duoc.tutorvirtual.data.model.ReferenciaAcademica
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.model.UsuarioSistemaFactory
import cl.duoc.tutorvirtual.data.repository.AuthRepository
import cl.duoc.tutorvirtual.data.repository.FaqRepository
import cl.duoc.tutorvirtual.data.repository.GuiaRepository
import cl.duoc.tutorvirtual.data.repository.HitoRepository
import cl.duoc.tutorvirtual.data.repository.PerfilRepository
import cl.duoc.tutorvirtual.data.repository.ResultadoOperacion
import cl.duoc.tutorvirtual.di.AppContainer
import cl.duoc.tutorvirtual.notificaciones.RecordatoriosHitos
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AcademicoAndPerfilViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: TutorApplication
    private lateinit var container: AppContainer
    private lateinit var hitoRepo: HitoRepository
    private lateinit var faqRepo: FaqRepository
    private lateinit var perfilRepo: PerfilRepository
    private lateinit var authRepo: AuthRepository
    private lateinit var prefs: SharedPreferences
    private lateinit var prefsEditor: SharedPreferences.Editor

    private val hitoDemo = Hito(1L, "Anteproyecto", "Entrega 1", fechaLimite = "24/04/2026")
    private val avanceDemo = Avance(10L, 1L, "Borrador", "Avance inicial", "20/04/2026")
    private val faqDemo = PreguntaFrecuente(1L, "APA 7", "¿Cómo citar?", "Autor (año)")
    private val perfilDemo = PerfilEstudiante("Rodrigo Morales", "18.345.678-9", "Cabo 1°", "rodrigo.morales@esucar.cl", "Tesis II", "Protocolo", "Prof. Melo")
    private val usuarioDemo = UsuarioSistemaFactory.crear(
        1L, "Rodrigo Morales", "18.345.678-9", "Cabo 1°", "rodrigo.morales@esucar.cl",
        RolUsuario.ESTUDIANTE, "Tesis II", "Protocolo", "Prof. Melo", "Macul"
    )

    @Before
    fun setUp() {
        app = mockk(relaxed = true)
        container = mockk(relaxed = true)
        hitoRepo = mockk(relaxed = true)
        faqRepo = mockk(relaxed = true)
        perfilRepo = mockk(relaxed = true)
        authRepo = mockk(relaxed = true)
        prefs = mockk(relaxed = true)
        prefsEditor = mockk(relaxed = true)

        every { app.container } returns container
        every { container.hitoRepository } returns hitoRepo
        every { container.faqRepository } returns faqRepo
        every { container.perfilRepository } returns perfilRepo
        every { container.authRepository } returns authRepo

        every { hitoRepo.hitosFlow } returns MutableStateFlow(listOf(hitoDemo))
        every { hitoRepo.avancesFlow } returns MutableStateFlow(listOf(avanceDemo))
        every { hitoRepo.estadoSincronizacionFlow } returns MutableStateFlow("Sincronizado")
        every { authRepo.usuarioActualFlow } returns MutableStateFlow<UsuarioSistema?>(usuarioDemo)
        every { app.getSharedPreferences("datos_perfil", any()) } returns prefs
        every { prefs.getString("direccion", "") } returns "Macul"
        every { prefs.edit() } returns prefsEditor
        every { prefsEditor.putString(any(), any()) } returns prefsEditor
    }

    @Test
    fun `HitoViewModel gestiona hitos, evaluaciones, fechas y avances con validaciones`() = runTest {
        mockkObject(RecordatoriosHitos)
        try {
            every { RecordatoriosHitos.programar(any(), any()) } returns Unit
            val vm = HitoViewModel(app)
            assertFalse(vm.cargando.value)

            // Crear hito inválido y válido
            vm.crearHito("", "", "fecha-mala")
            assertTrue(vm.mensajeOperacion.value!!.contains("dd/MM/yyyy"))
            vm.limpiarMensaje()
            assertNull(vm.mensajeOperacion.value)

            coEvery { hitoRepo.crearHito(any(), any(), any(), any()) } returns ResultadoOperacion.Exito(hitoDemo, "Hito creado")
            vm.crearHito("Hito 2", "Descripción", "29/05/2026")
            assertEquals("Hito creado", vm.mensajeOperacion.value)

            coEvery { hitoRepo.crearHito(any(), any(), any(), any()) } returns ResultadoOperacion.Error("Sin permiso")
            vm.crearHito("Hito 2", "Descripción", "29/05/2026")
            assertEquals("Sin permiso", vm.mensajeOperacion.value)

            // Evaluar y cambiar estado
            coEvery { hitoRepo.evaluarOActualizarHito(any(), any(), any(), any(), any()) } returns ResultadoOperacion.Exito(hitoDemo, "Evaluado")
            vm.evaluarHito(1L, EstadoHito.APROBADO, 100, "Excelente")
            assertEquals("Evaluado", vm.mensajeOperacion.value)
            vm.cambiarEstado(1L, EstadoHito.EN_DESARROLLO, 50)
            assertEquals("Evaluado", vm.mensajeOperacion.value)

            // Fecha límite inválida y válida
            vm.actualizarFechaLimite(1L, "31/02/2026")
            assertTrue(vm.mensajeOperacion.value!!.contains("inválida"))

            coEvery { hitoRepo.obtenerHitoPorId(1L) } returns hitoDemo
            vm.actualizarFechaLimite(1L, "02/10/2026")
            assertEquals("Evaluado", vm.mensajeOperacion.value)

            coEvery { hitoRepo.evaluarOActualizarHito(any(), any(), any(), any(), any()) } returns ResultadoOperacion.Error("Rechazado")
            vm.evaluarHito(1L, EstadoHito.APROBADO, 100, "Obs")
            assertEquals("Rechazado", vm.mensajeOperacion.value)
            vm.cambiarEstado(1L, EstadoHito.ENVIADO, 80)
            assertEquals("Rechazado", vm.mensajeOperacion.value)
            vm.actualizarFechaLimite(1L, "02/10/2026")
            assertEquals("Rechazado", vm.mensajeOperacion.value)

            // Eliminar hito
            coEvery { hitoRepo.eliminarHito(1L) } returns ResultadoOperacion.Exito(Unit, "Eliminado")
            vm.eliminarHito(1L)
            assertEquals("Eliminado", vm.mensajeOperacion.value)
            coEvery { hitoRepo.eliminarHito(1L) } returns ResultadoOperacion.Error("Error")
            vm.eliminarHito(1L)
            assertEquals("Error", vm.mensajeOperacion.value)

            // Formulario de avances
            vm.alternarFormularioAvance(1L)
            assertTrue(vm.formularioAvance.value.visible)
            vm.registrarAvance()
            assertNotNull(vm.formularioAvance.value.errorTitulo)
            assertNotNull(vm.formularioAvance.value.errorDescripcion)

            vm.onTituloAvanceChange("Entrega parcial")
            vm.onDescripcionAvanceChange("Avance capítulo 2")
            coEvery { hitoRepo.registrarAvanceRemoto(any()) } returns ResultadoOperacion.Error("Error 403")
            vm.registrarAvance()
            assertEquals("Error 403", vm.formularioAvance.value.errorGeneral)

            coEvery { hitoRepo.registrarAvanceRemoto(any()) } returns ResultadoOperacion.Exito(avanceDemo, "Avance OK")
            vm.registrarAvance()
            assertFalse(vm.formularioAvance.value.visible)
            assertEquals("Avance OK", vm.mensajeOperacion.value)

            // Alternar para cerrar
            vm.alternarFormularioAvance(1L)
            vm.alternarFormularioAvance(1L)
            assertFalse(vm.formularioAvance.value.visible)

            // Eliminar avance
            coEvery { hitoRepo.eliminarAvanceRemoto(10L) } returns ResultadoOperacion.Exito(Unit, "Borrado")
            vm.eliminarAvance(10L)
            assertEquals("Borrado", vm.mensajeOperacion.value)
            coEvery { hitoRepo.eliminarAvanceRemoto(10L) } returns ResultadoOperacion.Error("No permitido")
            vm.eliminarAvance(10L)
            assertEquals("No permitido", vm.mensajeOperacion.value)
        } finally {
            unmockkObject(RecordatoriosHitos)
        }
    }

    @Test
    fun `FaqViewModel carga, busca y ejecuta CRUD con validacion`() = runTest {
        coEvery { faqRepo.obtenerCategorias() } returns listOf("Todas", "APA 7")
        coEvery { faqRepo.obtenerFaqs(any(), any()) } returns listOf(faqDemo)

        val vm = FaqViewModel(app)
        assertEquals(2, vm.categorias.value.size)
        assertEquals(1, vm.preguntas.value.size)

        vm.buscar("citar", "APA 7")
        assertEquals(1, vm.preguntas.value.size)

        // Validación campos vacíos
        vm.crearFaq("", "", "")
        assertTrue(vm.mensajeOperacion.value!!.contains("Completa"))
        vm.actualizarFaq(1L, "", "", "")
        assertTrue(vm.mensajeOperacion.value!!.contains("Completa"))

        // CRUD OK y Error
        coEvery { faqRepo.crearFaq(any(), any(), any()) } returns ResultadoOperacion.Exito(faqDemo, "FAQ creada")
        vm.crearFaq("APA 7", "¿P?", "R")
        assertEquals("FAQ creada", vm.mensajeOperacion.value)
        coEvery { faqRepo.crearFaq(any(), any(), any()) } returns ResultadoOperacion.Error("Denegado")
        vm.crearFaq("APA 7", "¿P?", "R")
        assertEquals("Denegado", vm.mensajeOperacion.value)

        coEvery { faqRepo.actualizarFaq(1L, any(), any(), any()) } returns ResultadoOperacion.Exito(faqDemo, "FAQ editada")
        vm.actualizarFaq(1L, "APA 7", "¿P2?", "R2")
        assertEquals("FAQ editada", vm.mensajeOperacion.value)
        coEvery { faqRepo.actualizarFaq(1L, any(), any(), any()) } returns ResultadoOperacion.Error("Error edit")
        vm.actualizarFaq(1L, "APA 7", "¿P2?", "R2")
        assertEquals("Error edit", vm.mensajeOperacion.value)

        coEvery { faqRepo.eliminarFaq(1L) } returns ResultadoOperacion.Exito(Unit, "FAQ borrada")
        vm.eliminarFaq(1L)
        assertEquals("FAQ borrada", vm.mensajeOperacion.value)
        coEvery { faqRepo.eliminarFaq(1L) } returns ResultadoOperacion.Error("Error del")
        vm.eliminarFaq(1L)
        assertEquals("Error del", vm.mensajeOperacion.value)
    }

    @Test
    fun `PerfilViewModel carga perfil, valida campos, sincroniza con backend y maneja errores`() = runTest {
        coEvery { perfilRepo.obtenerPerfil() } returns perfilDemo
        coEvery { perfilRepo.guardarPerfil(any()) } returns true

        val vm = PerfilViewModel(app)
        assertEquals("Rodrigo Morales", vm.estado.value.nombre)

        // Validación fallida
        vm.onNombreChange("A")
        vm.onCorreoChange("invalido")
        vm.onDireccionChange("")
        vm.onClaveChange("123")
        assertFalse(vm.validarFormulario())

        // Formulario válido con error HTTP remoto -> detiene guardado
        vm.onNombreChange("Rodrigo Editado")
        vm.onCorreoChange("rodrigo.morales@esucar.cl")
        vm.onDireccionChange("Macul 123")
        vm.onClaveChange("Nueva2026!")
        coEvery { authRepo.actualizarUsuario(1L, any()) } returns ResultadoOperacion.Error("Error 400", 400)
        vm.guardar()
        assertEquals("Error 400", vm.estado.value.errorMensaje)
        assertFalse(vm.estado.value.guardadoExitoso)

        // Error de red con clave ingresada -> no permite guardar silenciosamente
        coEvery { authRepo.actualizarUsuario(1L, any()) } returns ResultadoOperacion.Error("Sin red", null)
        vm.guardar()
        assertEquals("Sin red", vm.estado.value.errorMensaje)

        // Guardado exitoso completo
        coEvery { authRepo.actualizarUsuario(1L, any()) } returns ResultadoOperacion.Exito(usuarioDemo, "OK")
        vm.guardar()
        assertTrue(vm.estado.value.guardadoExitoso)
        assertEquals("", vm.estado.value.clave)

        vm.volverEditar()
        assertFalse(vm.estado.value.guardadoExitoso)

        // Error local al guardar
        coEvery { perfilRepo.guardarPerfil(any()) } returns false
        vm.guardar()
        assertEquals("No se pudo guardar el perfil", vm.estado.value.errorMensaje)
    }

    @Test
    fun `GuiaViewModel maneja referencias encontradas, lista vacia y excepciones`() = runTest {
        mockkObject(GuiaRepository)
        try {
            val ref = ReferenciaAcademica("10.1/test", listOf("Investigación Policial"))
            coEvery { GuiaRepository.obtenerReferencias() } returns listOf(ref)
            val vmOk = GuiaViewModel()
            assertEquals(1, vmOk.referencias.value.size)
            assertEquals("", vmOk.mensaje.value)

            coEvery { GuiaRepository.obtenerReferencias() } returns emptyList()
            val vmVacio = GuiaViewModel()
            assertEquals("No hay referencias disponibles.", vmVacio.mensaje.value)

            coEvery { GuiaRepository.obtenerReferencias() } throws RuntimeException("Sin internet")
            val vmError = GuiaViewModel()
            assertEquals("Las referencias en línea no están disponibles.", vmError.mensaje.value)
        } finally {
            unmockkObject(GuiaRepository)
        }
    }
}
