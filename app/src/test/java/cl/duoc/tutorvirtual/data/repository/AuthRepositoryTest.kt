package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.SesionDataSource
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.remote.AuthResponseDto
import cl.duoc.tutorvirtual.data.remote.RecoverResponseDto
import cl.duoc.tutorvirtual.data.remote.RegisterRequestDto
import cl.duoc.tutorvirtual.data.remote.ResetPasswordResponseDto
import cl.duoc.tutorvirtual.data.remote.UpdateUsuarioRequestDto
import cl.duoc.tutorvirtual.data.remote.UsuarioDto
import cl.duoc.tutorvirtual.data.remote.UsuariosApiService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class AuthRepositoryTest {

    private lateinit var sesionDataSource: SesionDataSource
    private lateinit var perfilRepository: PerfilRepository
    private lateinit var api: UsuariosApiService

    private val usuarioDtoDemo = UsuarioDto(
        id = 1L,
        nombre = "Rodrigo Morales",
        rut = "18.345.678-9",
        grado = "Cabo 1°",
        email = "rodrigo.morales@esucar.cl",
        rol = "ESTUDIANTE",
        asignatura = "Trabajo de Título II",
        temaTesis = "Protocolo",
        profesorGuia = "Prof. Nelson Melo",
        direccion = "Macul"
    )

    @Before
    fun setUp() {
        sesionDataSource = mockk(relaxed = true)
        perfilRepository = mockk(relaxed = true)
        api = mockk()
        every { sesionDataSource.obtenerSesion() } returns null
        every { sesionDataSource.obtenerToken() } returns "jwt-valido"
        every { sesionDataSource.obtenerHostServidor() } returns "10.0.2.2"
    }

    private fun crearRepo(): AuthRepositoryImpl = AuthRepositoryImpl(
        sesionDataSource = sesionDataSource,
        perfilRepository = perfilRepository,
        apiProvider = { _, _ -> api }
    )

    private fun httpError(code: Int, jsonBody: String): HttpException {
        val body = ResponseBody.create(MediaType.parse("application/json"), jsonBody)
        return HttpException(Response.error<Any>(code, body))
    }

    @Test
    fun `cargarSesionSegura restaura usuario valido y limpia sesion sin token o rol invalido`() {
        every { sesionDataSource.obtenerSesion() } returns usuarioDtoDemo
        every { sesionDataSource.obtenerToken() } returns "jwt-ok"
        assertEquals(1L, crearRepo().usuarioActualFlow.value?.id)

        // Sin token (ej. tras restaurar backup sin Keystore)
        every { sesionDataSource.obtenerToken() } returns null
        val repoSinToken = crearRepo()
        assertNull(repoSinToken.usuarioActualFlow.value)
        verify { sesionDataSource.limpiarSesion() }

        // Rol desconocido
        every { sesionDataSource.obtenerToken() } returns "jwt-ok"
        every { sesionDataSource.obtenerSesion() } returns usuarioDtoDemo.copy(rol = "INEXISTENTE")
        val repoRolMalo = crearRepo()
        assertNull(repoRolMalo.usuarioActualFlow.value)
    }

    @Test
    fun `iniciarSesion guarda sesion, actualiza perfil y maneja errores de validacion, HTTP e IO`() = runTest {
        val repo = crearRepo()
        coEvery { api.login(any()) } returns AuthResponseDto("Bienvenido", "jwt-123", usuarioDtoDemo)
        coEvery { perfilRepository.guardarPerfil(any()) } returns true

        val ok = repo.iniciarSesion("rodrigo.morales@esucar.cl", "Esucar2026!")
        assertTrue(ok is ResultadoOperacion.Exito)
        assertEquals(1L, repo.usuarioActualFlow.value?.id)
        verify { sesionDataSource.guardarSesion(usuarioDtoDemo, "jwt-123") }
        coVerify { perfilRepository.guardarPerfil(any()) }

        // Validación campos vacíos
        val vacio = repo.iniciarSesion("", "")
        assertTrue(vacio is ResultadoOperacion.Error)

        // HTTP 401 con detalles JSON
        coEvery { api.login(any()) } throws httpError(401, """{"mensaje":"Credenciales malas","detalles":{"password":"Clave incorrecta"}}""")
        val httpErr = repo.iniciarSesion("rodrigo.morales@esucar.cl", "Mala123") as ResultadoOperacion.Error
        assertEquals(401, httpErr.codigoHttp)
        assertEquals("Clave incorrecta", httpErr.mensaje)

        // HTTP 500 con cuerpo no JSON
        coEvery { api.login(any()) } throws httpError(500, "error plano")
        val httpPlano = repo.iniciarSesion("rodrigo.morales@esucar.cl", "Mala123") as ResultadoOperacion.Error
        assertEquals(500, httpPlano.codigoHttp)

        // IOException sin red
        coEvery { api.login(any()) } throws IOException("timeout")
        val ioErr = repo.iniciarSesion("rodrigo.morales@esucar.cl", "Esucar2026!") as ResultadoOperacion.Error
        assertNull(ioErr.codigoHttp)
        assertTrue(ioErr.mensaje.contains("8081"))
    }

    @Test
    fun `registrarUsuario y crearUsuarioAdmin cubren exito, validacion, HTTP e IO`() = runTest {
        val repo = crearRepo()
        val reqValido = RegisterRequestDto("Ana", "19.111.222-3", "Cabo", "ana@esucar.cl", "Clave2026!", "ESTUDIANTE", "Tesis I")
        val reqInvalido = reqValido.copy(password = "123")

        coEvery { api.register(reqValido) } returns usuarioDtoDemo.copy(nombre = "Ana")
        assertTrue(repo.registrarUsuario(reqValido) is ResultadoOperacion.Exito)
        assertTrue(repo.registrarUsuario(reqInvalido) is ResultadoOperacion.Error)

        coEvery { api.register(reqValido) } throws httpError(409, """{"mensaje":"Correo duplicado"}""")
        assertEquals("Correo duplicado", (repo.registrarUsuario(reqValido) as ResultadoOperacion.Error).mensaje)

        coEvery { api.register(reqValido) } throws IOException("offline")
        assertTrue(repo.registrarUsuario(reqValido) is ResultadoOperacion.Error)

        // Admin create
        coEvery { api.crearUsuario(reqValido) } returns usuarioDtoDemo.copy(rol = "COORDINADOR")
        val creadoAdmin = repo.crearUsuarioAdmin(reqValido) as ResultadoOperacion.Exito
        assertEquals(RolUsuario.COORDINADOR, creadoAdmin.datos.rol)
        assertTrue(repo.crearUsuarioAdmin(reqInvalido) is ResultadoOperacion.Error)

        coEvery { api.crearUsuario(reqValido) } throws httpError(403, """{"mensaje":"Solo admin"}""")
        assertEquals(403, (repo.crearUsuarioAdmin(reqValido) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.crearUsuario(reqValido) } throws IOException("sin red")
        assertTrue(repo.crearUsuarioAdmin(reqValido) is ResultadoOperacion.Error)
    }

    @Test
    fun `solicitarRecuperacion y restablecerPassword cubren todos los casos`() = runTest {
        val repo = crearRepo()
        coEvery { api.recoverPassword(any()) } returns RecoverResponseDto("Si existe...", "654321", "15m", "Solo demo")
        val recOk = repo.solicitarRecuperacion("rodrigo@esucar.cl", "18.345.678-9") as ResultadoOperacion.Exito
        assertEquals("654321", recOk.datos.codigoTemporal)
        assertTrue(repo.solicitarRecuperacion("", "") is ResultadoOperacion.Error)

        coEvery { api.recoverPassword(any()) } throws httpError(429, """{"mensaje":"Espera 60s"}""")
        assertEquals(429, (repo.solicitarRecuperacion("rodrigo@esucar.cl", "18.345.678-9") as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.recoverPassword(any()) } throws IOException("offline")
        assertTrue(repo.solicitarRecuperacion("rodrigo@esucar.cl", "18.345.678-9") is ResultadoOperacion.Error)

        // Reset password
        coEvery { api.resetPassword(any()) } returns ResetPasswordResponseDto("OK", usuarioDtoDemo)
        assertTrue(repo.restablecerPassword("rodrigo@esucar.cl", "654321", "Nueva2026!") is ResultadoOperacion.Exito)
        assertTrue(repo.restablecerPassword("rodrigo@esucar.cl", "654321", "123") is ResultadoOperacion.Error)

        coEvery { api.resetPassword(any()) } throws httpError(400, """{"mensaje":"Código vencido"}""")
        assertEquals("Código vencido", (repo.restablecerPassword("rodrigo@esucar.cl", "654321", "Nueva2026!") as ResultadoOperacion.Error).mensaje)

        coEvery { api.resetPassword(any()) } throws IOException("offline")
        assertTrue(repo.restablecerPassword("rodrigo@esucar.cl", "654321", "Nueva2026!") is ResultadoOperacion.Error)
    }

    @Test
    fun `listarUsuarios, actualizarUsuario, eliminarUsuario, host y cerrarSesion funcionan correctamente`() = runTest {
        every { sesionDataSource.obtenerSesion() } returns usuarioDtoDemo
        val repo = crearRepo()

        assertEquals("10.0.2.2", repo.obtenerHostServidor())
        repo.actualizarHostServidor("192.168.0.10")
        verify { sesionDataSource.guardarHostServidor("192.168.0.10") }

        // Listar usuarios
        coEvery { api.listarUsuarios("ESTUDIANTE") } returns listOf(usuarioDtoDemo)
        val listaOk = repo.listarUsuarios(RolUsuario.ESTUDIANTE) as ResultadoOperacion.Exito
        assertEquals(1, listaOk.datos.size)

        // Rol desconocido en lista no revienta con excepción no controlada
        coEvery { api.listarUsuarios(null) } returns listOf(usuarioDtoDemo.copy(rol = "RARO"))
        val listaInvalida = repo.listarUsuarios(null) as ResultadoOperacion.Error
        assertTrue(listaInvalida.mensaje.contains("RARO"))

        coEvery { api.listarUsuarios(null) } throws httpError(403, """{"mensaje":"Acceso denegado"}""")
        assertEquals(403, (repo.listarUsuarios(null) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.listarUsuarios(null) } throws IOException("offline")
        assertTrue(repo.listarUsuarios(null) is ResultadoOperacion.Error)

        // Actualizar usuario propio actualiza sesión activa y perfil
        val actualizadoDto = usuarioDtoDemo.copy(nombre = "Rodrigo Editado")
        coEvery { api.actualizarUsuario(1L, any()) } returns actualizadoDto
        val actOk = repo.actualizarUsuario(1L, UpdateUsuarioRequestDto(nombre = "Rodrigo Editado"))
        assertTrue(actOk is ResultadoOperacion.Exito)
        assertEquals("Rodrigo Editado", repo.usuarioActualFlow.value?.nombre)

        coEvery { api.actualizarUsuario(1L, any()) } returns usuarioDtoDemo.copy(rol = "MALO")
        assertTrue(repo.actualizarUsuario(1L, UpdateUsuarioRequestDto()) is ResultadoOperacion.Error)

        coEvery { api.actualizarUsuario(1L, any()) } throws httpError(403, "")
        assertEquals(403, (repo.actualizarUsuario(1L, UpdateUsuarioRequestDto()) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.actualizarUsuario(1L, any()) } throws IOException("offline")
        assertTrue(repo.actualizarUsuario(1L, UpdateUsuarioRequestDto()) is ResultadoOperacion.Error)

        // Eliminar usuario
        coEvery { api.eliminarUsuario(2L) } returns Response.success(Unit)
        assertTrue(repo.eliminarUsuario(2L) is ResultadoOperacion.Exito)

        coEvery { api.eliminarUsuario(2L) } returns Response.error(403, ResponseBody.create(MediaType.parse("application/json"), "{}"))
        assertEquals(403, (repo.eliminarUsuario(2L) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.eliminarUsuario(2L) } throws httpError(404, """{"mensaje":"No existe"}""")
        assertEquals(404, (repo.eliminarUsuario(2L) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.eliminarUsuario(2L) } throws IOException("offline")
        assertTrue(repo.eliminarUsuario(2L) is ResultadoOperacion.Error)

        // Cerrar sesión
        repo.cerrarSesion()
        assertNull(repo.usuarioActualFlow.value)
        verify { sesionDataSource.limpiarSesion() }
    }
}
