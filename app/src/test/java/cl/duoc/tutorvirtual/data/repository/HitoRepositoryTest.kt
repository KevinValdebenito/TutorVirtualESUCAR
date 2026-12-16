package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.HitoLocalDataSource
import cl.duoc.tutorvirtual.data.local.SesionDataSource
import cl.duoc.tutorvirtual.data.model.Avance
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.remote.AcademicoApiService
import cl.duoc.tutorvirtual.data.remote.AvanceDto
import cl.duoc.tutorvirtual.data.remote.HitoDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class HitoRepositoryTest {

    private lateinit var local: HitoLocalDataSource
    private lateinit var sesion: SesionDataSource
    private lateinit var api: AcademicoApiService

    private val hitoLocal = Hito(
        id = 1L,
        titulo = "Entrega 1",
        descripcion = "Anteproyecto",
        fechaLimite = "24/04/2026",
        estado = EstadoHito.POR_INICIAR,
        porcentajeAvance = 0
    )
    private val hitoDto = HitoDto(
        id = 1L,
        titulo = "Entrega 1",
        descripcion = "Anteproyecto",
        fechaLimite = "24/04/2026",
        estado = "EN_DESARROLLO",
        porcentajeAvance = 40
    )
    private val avanceLocal = Avance(
        id = 10L,
        hitoId = 1L,
        titulo = "Avance 1",
        descripcion = "Borrador capítulo 1",
        fecha = "20/04/2026"
    )
    private val avanceDto = AvanceDto(
        id = 10L,
        hitoId = 1L,
        autorUsuarioId = 1L,
        titulo = "Avance 1",
        descripcion = "Borrador capítulo 1",
        fecha = "20/04/2026"
    )

    @Before
    fun setUp() {
        local = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
        api = mockk()
        every { local.obtenerHitos() } returns listOf(hitoLocal)
        every { local.obtenerTodosLosAvances() } returns listOf(avanceLocal)
        every { local.obtenerHitoPorId(1L) } returns hitoLocal
        every { local.obtenerAvancesPorHito(1L) } returns listOf(avanceLocal)
        every { sesion.obtenerToken() } returns "jwt-valido"
        every { sesion.obtenerHostServidor() } returns "10.0.2.2"
    }

    private fun crearRepo(conSesion: Boolean = true): HitoRepositoryImpl = HitoRepositoryImpl(
        localDataSource = local,
        sesionDataSource = if (conSesion) sesion else null,
        apiProvider = { _, _ -> api }
    )

    private fun httpError(code: Int, json: String): HttpException =
        HttpException(Response.error<Any>(code, ResponseBody.create(MediaType.parse("application/json"), json)))

    @Test
    fun `recargarDatos sincroniza online y cae a SQLite en HttpException, IOException o sin token`() = runTest {
        val repo = crearRepo()
        coEvery { api.listarHitos() } returns listOf(hitoDto)
        coEvery { api.listarAvances() } returns listOf(avanceDto)

        val hitos = repo.obtenerHitos()
        assertEquals(1, hitos.size)
        assertEquals(EstadoHito.EN_DESARROLLO, hitos.first().estado)
        assertTrue(repo.estadoSincronizacionFlow.value.contains("8082"))
        verify { local.reemplazarHitosYAvances(any(), any()) }

        // HttpException fallback
        coEvery { api.listarHitos() } throws httpError(401, """{"mensaje":"Token expirado"}""")
        repo.recargarDatos()
        assertEquals("Token expirado", repo.estadoSincronizacionFlow.value)

        // IOException fallback
        coEvery { api.listarHitos() } throws IOException("sin red")
        repo.recargarDatos()
        assertTrue(repo.estadoSincronizacionFlow.value.contains("offline"))

        // Sin sesión -> modo local
        val repoLocal = crearRepo(conSesion = false)
        repoLocal.recargarDatos()
        assertTrue(repoLocal.estadoSincronizacionFlow.value.contains("SQLite"))
        assertEquals(1, repoLocal.obtenerAvancesPorHito(1L).size)
        assertEquals(hitoLocal, repoLocal.obtenerHitoPorId(1L))
    }

    @Test
    fun `crearHito, evaluarOActualizarHito y eliminarHito cubren online, errores HTTP y offline`() = runTest {
        val repo = crearRepo()
        coEvery { api.crearHito(any()) } returns hitoDto
        assertTrue(repo.crearHito("H1", "Desc", "24/04/2026") is ResultadoOperacion.Exito)
        verify { local.insertarHito(any()) }

        coEvery { api.crearHito(any()) } throws httpError(403, """{"detalles":{"rol":"Solo coordinador"}}""")
        assertEquals("Solo coordinador", (repo.crearHito("H1", "Desc", "24/04/2026") as ResultadoOperacion.Error).mensaje)

        coEvery { api.crearHito(any()) } throws IOException("offline")
        assertTrue(repo.crearHito("H1", "Desc", "24/04/2026") is ResultadoOperacion.Error)

        // Sin sesión
        assertTrue(crearRepo(false).crearHito("H1", "Desc", "24/04/2026") is ResultadoOperacion.Error)
        assertTrue(crearRepo(false).eliminarHito(1L) is ResultadoOperacion.Error)

        // Evaluar/actualizar online
        coEvery { api.actualizarHito(1L, any()) } returns hitoDto.copy(estado = "APROBADO", porcentajeAvance = 100)
        assertTrue(repo.actualizarEstadoHito(1L, EstadoHito.APROBADO, 100))
        assertTrue(repo.actualizarFechaLimite(1L, "29/05/2026"))

        // Hito inexistente
        every { local.obtenerHitoPorId(99L) } returns null
        assertFalse(repo.actualizarFechaLimite(99L, "29/05/2026"))

        // Evaluar con HTTP 403
        coEvery { api.actualizarHito(1L, any()) } throws httpError(403, """{"mensaje":"No autorizado"}""")
        assertFalse(repo.actualizarEstadoHito(1L, EstadoHito.APROBADO, 100))

        // Evaluar con IOException -> fallback local SQLite
        coEvery { api.actualizarHito(1L, any()) } throws IOException("offline")
        val offlineRes = repo.evaluarOActualizarHito(1L, EstadoHito.ENVIADO, 80, "Revisado")
        assertTrue(offlineRes is ResultadoOperacion.Exito)
        verify { local.actualizarHitoCompleto(any()) }

        // Eliminar hito
        coEvery { api.eliminarHito(1L) } returns Response.success(Unit)
        assertTrue(repo.eliminarHito(1L) is ResultadoOperacion.Exito)

        coEvery { api.eliminarHito(1L) } returns Response.error(403, ResponseBody.create(MediaType.parse("application/json"), "{}"))
        assertEquals(403, (repo.eliminarHito(1L) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.eliminarHito(1L) } throws httpError(403, "")
        assertEquals(403, (repo.eliminarHito(1L) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.eliminarHito(1L) } throws IOException("offline")
        assertTrue(repo.eliminarHito(1L) is ResultadoOperacion.Error)
    }

    @Test
    fun `registrarAvance y eliminarAvance cubren sincronizacion remota, 403 y fallback SQLite`() = runTest {
        val repo = crearRepo()
        coEvery { api.crearAvance(any()) } returns avanceDto
        coEvery { api.listarHitos() } returns listOf(hitoDto)
        coEvery { api.listarAvances() } returns listOf(avanceDto)
        assertEquals(10L, repo.registrarAvance(avanceLocal))

        // HTTP 403
        coEvery { api.crearAvance(any()) } throws httpError(403, """{"mensaje":"Solo estudiante"}""")
        assertEquals(-1L, repo.registrarAvance(avanceLocal))

        // Offline fallback SQLite éxito y error
        coEvery { api.crearAvance(any()) } throws IOException("offline")
        every { local.agregarAvance(any()) } returns 55L
        assertEquals(55L, repo.registrarAvance(avanceLocal))

        every { local.agregarAvance(any()) } returns -1L
        assertEquals(-1L, repo.registrarAvance(avanceLocal))

        // Eliminar avance
        coEvery { api.eliminarAvance(10L) } returns Response.success(Unit)
        assertTrue(repo.eliminarAvance(10L))

        coEvery { api.eliminarAvance(10L) } returns Response.error(403, ResponseBody.create(MediaType.parse("application/json"), "{}"))
        assertFalse(repo.eliminarAvance(10L))

        coEvery { api.eliminarAvance(10L) } throws httpError(403, """{"mensaje":"Ajeno"}""")
        assertFalse(repo.eliminarAvance(10L))

        coEvery { api.eliminarAvance(10L) } throws IOException("offline")
        every { local.eliminarAvance(10L) } returns true
        assertTrue(repo.eliminarAvance(10L))

        every { local.eliminarAvance(10L) } returns false
        assertFalse(repo.eliminarAvance(10L))
    }
}
