package cl.duoc.tutorvirtual.data.remote

import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.RolUsuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackendRetrofitAndDtoTest {

    @Test
    fun `normalizarHost limpia esquema, puerto y barras y usa emulador si queda vacio`() {
        assertEquals("192.168.1.50", BackendRetrofitFactory.normalizarHost("http://192.168.1.50:8081/api"))
        assertEquals("mi-servidor.local", BackendRetrofitFactory.normalizarHost("  https://mi-servidor.local/  "))
        assertEquals(BackendRetrofitFactory.HOST_EMULADOR, BackendRetrofitFactory.normalizarHost("   "))
        assertEquals(BackendRetrofitFactory.HOST_EMULADOR, BackendRetrofitFactory.normalizarHost("http://"))
    }

    @Test
    fun `factory crea clientes Retrofit para usuarios y academico sin errores`() {
        val usuariosApi = BackendRetrofitFactory.crearUsuariosApi("10.0.2.2") { "token-demo" }
        val academicoApi = BackendRetrofitFactory.crearAcademicoApi("127.0.0.1") { null }
        assertNotNull(usuariosApi)
        assertNotNull(academicoApi)
    }

    @Test
    fun `DTOs de usuarios y academico convierten correctamente a modelos de dominio`() {
        val usuarioDto = UsuarioDto(
            id = 7L,
            nombre = "Claudia Fuentes",
            rut = "14.222.333-4",
            grado = "Suboficial Mayor",
            email = "claudia@esucar.cl",
            rol = "COORDINADOR",
            asignatura = "Coordinación",
            temaTesis = "Calendario",
            profesorGuia = "N/A",
            direccion = "Macul",
            activo = true,
            permisos = listOf("ADMINISTRAR_HITOS")
        )
        val usuario = usuarioDto.aDominio()
        assertEquals(RolUsuario.COORDINADOR, usuario.rol)
        assertEquals("Claudia Fuentes", usuario.nombre)

        assertThrows(IllegalArgumentException::class.java) {
            usuarioDto.copy(rol = "ROL_INEXISTENTE").aDominio()
        }

        val hito = HitoDto(
            id = 10L,
            titulo = "Anteproyecto",
            descripcion = "Entrega 1",
            fechaLimite = "24/04/2026",
            estado = "EN_DESARROLLO",
            porcentajeAvance = 40,
            comentariosDocente = "Buen avance"
        ).aDominio()
        assertEquals(EstadoHito.EN_DESARROLLO, hito.estado)
        assertEquals(40, hito.porcentajeAvance)

        val avance = AvanceDto(
            id = 5L,
            hitoId = 10L,
            autorUsuarioId = 1L,
            titulo = "Borrador",
            descripcion = "Cap 1",
            fecha = "20/04/2026",
            horasDedicadas = 3,
            rutaAdjunto = "/tmp/doc.pdf",
            autorEmail = "rodrigo@esucar.cl"
        ).aDominio()
        assertEquals(10L, avance.hitoId)
        assertEquals(3, avance.horasDedicadas)

        val faq = FaqDto(id = 2L, categoria = "Formato", pregunta = "¿Margen?", respuesta = "2.54 cm").aDominio()
        assertEquals("Formato", faq.categoria)

        // Verifica DTOs auxiliares
        val authResp = AuthResponseDto(mensaje = "OK", token = "jwt", usuario = usuarioDto, permisos = listOf("VER_HITOS"))
        val recResp = RecoverResponseDto(mensaje = "Neutro", codigoTemporal = "123456", expiraEn = "2026-12-16", avisoModoEvaluacion = "Demo")
        val resetResp = ResetPasswordResponseDto(mensaje = "Actualizada", usuario = usuarioDto)
        val rolInfo = RolInfoDto("ESTUDIANTE", "Estudiante", "Desc", listOf("VER_GUIA"))
        val errDto = ApiErrorDto(400, "Bad Request", "Error", mapOf("email" to "Correo inválido"))

        assertEquals("jwt", authResp.token)
        assertEquals("123456", recResp.codigoTemporal)
        assertEquals("Actualizada", resetResp.mensaje)
        assertEquals("ESTUDIANTE", rolInfo.codigo)
        assertEquals("Correo inválido", errDto.detalles["email"])
    }
}
