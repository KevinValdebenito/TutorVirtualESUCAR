package cl.duoc.tutorvirtual.data.repository

import cl.duoc.tutorvirtual.data.local.FaqLocalDataSource
import cl.duoc.tutorvirtual.data.local.PerfilLocalDataSource
import cl.duoc.tutorvirtual.data.local.SesionDataSource
import cl.duoc.tutorvirtual.data.model.PerfilEstudiante
import cl.duoc.tutorvirtual.data.model.PreguntaFrecuente
import cl.duoc.tutorvirtual.data.model.ReferenciaAcademica
import cl.duoc.tutorvirtual.data.model.RespuestaCrossref
import cl.duoc.tutorvirtual.data.model.ResultadosCrossref
import cl.duoc.tutorvirtual.data.remote.AcademicoApiService
import cl.duoc.tutorvirtual.data.remote.ApiService
import cl.duoc.tutorvirtual.data.remote.FaqDto
import cl.duoc.tutorvirtual.data.remote.RetrofitInstance
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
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

class FaqAndPerfilRepositoryTest {

    private lateinit var faqLocal: FaqLocalDataSource
    private lateinit var sesion: SesionDataSource
    private lateinit var api: AcademicoApiService

    private val faqLocalItem = PreguntaFrecuente(1L, "APA 7", "¿Cómo citar?", "Autor (año)")
    private val faqDto = FaqDto(1L, "APA 7", "¿Cómo citar?", "Autor (año)")

    @Before
    fun setUp() {
        faqLocal = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
        api = mockk()
        every { faqLocal.obtenerFaqs(any(), any()) } returns listOf(faqLocalItem)
        every { faqLocal.obtenerCategorias() } returns listOf("Todas", "APA 7")
        every { sesion.obtenerToken() } returns "jwt-valido"
        every { sesion.obtenerHostServidor() } returns "10.0.2.2"
    }

    private fun crearFaqRepo(conSesion: Boolean = true): FaqRepositoryImpl = FaqRepositoryImpl(
        localDataSource = faqLocal,
        sesionDataSource = if (conSesion) sesion else null,
        apiProvider = { _, _ -> api }
    )

    private fun httpError(code: Int, json: String): HttpException =
        HttpException(Response.error<Any>(code, ResponseBody.create(MediaType.parse("application/json"), json)))

    @Test
    fun `FaqRepository sincroniza FAQs y categorias online y cae a SQLite ante errores`() = runTest {
        val repo = crearFaqRepo()
        coEvery { api.listarFaqs(null, null) } returns listOf(faqDto)
        coEvery { api.listarFaqs("APA 7", "citar") } returns listOf(faqDto)
        coEvery { api.listarCategoriasFaq() } returns listOf("APA 7", "Defensa")

        assertEquals(1, repo.obtenerFaqs("Todas", "").size)
        verify { faqLocal.reemplazarFaqs(any()) }

        assertEquals(1, repo.obtenerFaqs("APA 7", "citar").size)
        assertEquals(listOf("Todas", "APA 7", "Defensa"), repo.obtenerCategorias())

        // HttpException y IOException -> fallback local
        coEvery { api.listarFaqs(any(), any()) } throws httpError(500, "{}")
        assertEquals(1, repo.obtenerFaqs().size)
        coEvery { api.listarFaqs(any(), any()) } throws IOException("offline")
        assertEquals(1, repo.obtenerFaqs().size)

        coEvery { api.listarCategoriasFaq() } throws httpError(500, "{}")
        assertEquals(listOf("Todas", "APA 7"), repo.obtenerCategorias())
        coEvery { api.listarCategoriasFaq() } throws IOException("offline")
        assertEquals(listOf("Todas", "APA 7"), repo.obtenerCategorias())

        // Sin sesión
        val sinSesion = crearFaqRepo(false)
        assertEquals(1, sinSesion.obtenerFaqs().size)
        assertEquals(listOf("Todas", "APA 7"), sinSesion.obtenerCategorias())
    }

    @Test
    fun `FaqRepository CRUD remoto cubre exito, 403, IOException y sin sesion`() = runTest {
        val repo = crearFaqRepo()
        coEvery { api.crearFaq(any()) } returns faqDto
        assertTrue(repo.crearFaq("APA 7", "¿P?", "R") is ResultadoOperacion.Exito)

        coEvery { api.crearFaq(any()) } throws httpError(403, """{"mensaje":"Solo docente"}""")
        assertEquals("Solo docente", (repo.crearFaq("APA 7", "¿P?", "R") as ResultadoOperacion.Error).mensaje)

        coEvery { api.crearFaq(any()) } throws IOException("offline")
        assertTrue(repo.crearFaq("APA 7", "¿P?", "R") is ResultadoOperacion.Error)

        // Actualizar
        coEvery { api.actualizarFaq(1L, any()) } returns faqDto
        assertTrue(repo.actualizarFaq(1L, "APA 7", "¿P2?", "R2") is ResultadoOperacion.Exito)

        coEvery { api.actualizarFaq(1L, any()) } throws httpError(403, "")
        assertEquals(403, (repo.actualizarFaq(1L, "APA 7", "¿P2?", "R2") as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.actualizarFaq(1L, any()) } throws IOException("offline")
        assertTrue(repo.actualizarFaq(1L, "APA 7", "¿P2?", "R2") is ResultadoOperacion.Error)

        // Eliminar
        coEvery { api.eliminarFaq(1L) } returns Response.success(Unit)
        assertTrue(repo.eliminarFaq(1L) is ResultadoOperacion.Exito)

        coEvery { api.eliminarFaq(1L) } returns Response.error(403, ResponseBody.create(MediaType.parse("application/json"), "{}"))
        assertEquals(403, (repo.eliminarFaq(1L) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.eliminarFaq(1L) } throws httpError(403, "{}")
        assertEquals(403, (repo.eliminarFaq(1L) as ResultadoOperacion.Error).codigoHttp)

        coEvery { api.eliminarFaq(1L) } throws IOException("offline")
        assertTrue(repo.eliminarFaq(1L) is ResultadoOperacion.Error)

        // Sin sesión
        val sinSesion = crearFaqRepo(false)
        assertTrue(sinSesion.crearFaq("A", "B", "C") is ResultadoOperacion.Error)
        assertTrue(sinSesion.actualizarFaq(1L, "A", "B", "C") is ResultadoOperacion.Error)
        assertTrue(sinSesion.eliminarFaq(1L) is ResultadoOperacion.Error)
    }

    @Test
    fun `PerfilRepositoryImpl obtiene y guarda perfil actualizando el flujo`() = runTest {
        val localPerfil = mockk<PerfilLocalDataSource>()
        val inicial = PerfilEstudiante("Rodrigo", "18.345.678-9", "Cabo 1°", "rodrigo@esucar.cl", "Tesis", "Tema", "Prof")
        val editado = inicial.copy(nombre = "Rodrigo Actualizado")

        every { localPerfil.obtenerPerfil() } returns inicial
        every { localPerfil.guardarPerfil(editado) } returns true
        every { localPerfil.guardarPerfil(inicial) } returns false

        val repo = PerfilRepositoryImpl(localPerfil)
        assertEquals(inicial, repo.obtenerPerfil())
        assertTrue(repo.guardarPerfil(editado))
        assertEquals("Rodrigo Actualizado", repo.perfilFlow.value.nombre)
        assertFalse(repo.guardarPerfil(inicial))
    }

    @Test
    fun `GuiaRepository mantiene las 5 etapas y consulta referencias Crossref`() = runTest {
        assertEquals(5, GuiaRepository.etapas.size)

        val apiCrossref = mockk<ApiService>()
        val ref = ReferenciaAcademica("10.1000/test", listOf("Metodología de la Investigación"))
        coEvery { apiCrossref.obtenerReferencias() } returns RespuestaCrossref(ResultadosCrossref(listOf(ref)))

        mockkObject(RetrofitInstance)
        try {
            every { RetrofitInstance.api } returns apiCrossref
            val resultados = GuiaRepository.obtenerReferencias()
            assertEquals(1, resultados.size)
            assertEquals("10.1000/test", resultados.first().DOI)
        } finally {
            unmockkObject(RetrofitInstance)
        }
    }
}
