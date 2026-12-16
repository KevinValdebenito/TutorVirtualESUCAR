package cl.duoc.tutorvirtual.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuarioSistemaTest {

    @Test
    fun `RolUsuario resuelve por codigo y nombre visible y rechaza roles desconocidos`() {
        assertEquals(RolUsuario.ESTUDIANTE, RolUsuario.fromString("ESTUDIANTE"))
        assertEquals(RolUsuario.PROFESOR_GUIA, RolUsuario.fromString("profesor_guia"))
        assertEquals(RolUsuario.COORDINADOR, RolUsuario.fromString("Coordinador Académico"))
        assertEquals(RolUsuario.ADMINISTRADOR, RolUsuario.fromString("Administrador"))
        assertNull(RolUsuario.fromStringOrNull(""))
        assertNull(RolUsuario.fromStringOrNull("SUPER_ADMIN_FALSO"))

        assertThrows(IllegalArgumentException::class.java) {
            RolUsuario.fromString("ROL_DESCONOCIDO")
        }
        assertThrows(IllegalArgumentException::class.java) {
            RolUsuario.fromString(null)
        }
    }

    @Test
    fun `polimorfismo de EstudianteUsuario entrega permisos y rutas esperadas`() {
        val u = UsuarioSistemaFactory.crear(
            id = 1L,
            nombre = "Rodrigo Morales",
            rut = "18.345.678-9",
            grado = "Cabo 1°",
            email = "rodrigo.morales@esucar.cl",
            rol = RolUsuario.ESTUDIANTE,
            asignatura = "Trabajo de Título II",
            temaTesis = "Protocolo preventivo",
            profesorGuia = "Prof. Nelson Melo",
            direccion = "Macul"
        )

        assertTrue(u is EstudianteUsuario)
        assertEquals(RolUsuario.ESTUDIANTE, u.rol)
        assertTrue(u.puedeRegistrarAvances())
        assertFalse(u.puedeEvaluarHitos())
        assertFalse(u.puedeAdministrarHitos())
        assertFalse(u.puedeGestionarFaqs())
        assertFalse(u.puedeGestionarUsuarios())
        assertTrue(u.obtenerPermisos().contains("REGISTRAR_AVANCES"))
        assertTrue(u.obtenerMensajeBienvenida().contains("Rodrigo Morales"))
        assertTrue(u.obtenerAccionesPrincipales().isNotEmpty())
        assertEquals(listOf("inicio", "guia", "faq", "avances", "perfil"), u.obtenerRutasPermitidas())
        assertEquals("Rodrigo Morales · Estudiante (Cabo 1°)", u.resumenInstitucional())

        val perfil = u.aPerfilEstudiante()
        assertEquals("rodrigo.morales@esucar.cl", perfil.email)
        assertEquals("18.345.678-9", perfil.rut)
    }

    @Test
    fun `polimorfismo de ProfesorGuiaUsuario habilita evaluacion y FAQs sin gestion de usuarios`() {
        val u = UsuarioSistemaFactory.crear(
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

        assertTrue(u is ProfesorGuiaUsuario)
        assertFalse(u.puedeRegistrarAvances())
        assertTrue(u.puedeEvaluarHitos())
        assertFalse(u.puedeAdministrarHitos())
        assertTrue(u.puedeGestionarFaqs())
        assertFalse(u.puedeGestionarUsuarios())
        assertTrue(u.obtenerPermisos().contains("EVALUAR_HITOS"))
        assertTrue(u.obtenerMensajeBienvenida().contains("evaluación docente"))
        assertTrue(u.obtenerAccionesPrincipales().size == 3)
        assertEquals(listOf("inicio", "faq", "avances", "perfil"), u.obtenerRutasPermitidas())
    }

    @Test
    fun `polimorfismo de CoordinadorUsuario administra y evalua hitos y FAQs`() {
        val u = UsuarioSistemaFactory.crear(
            id = 3L,
            nombre = "Claudia Fuentes",
            rut = "14.222.333-4",
            grado = "Suboficial Mayor",
            email = "claudia.fuentes@esucar.cl",
            rol = RolUsuario.COORDINADOR,
            asignatura = "Coordinación",
            temaTesis = "Calendario 2026",
            profesorGuia = "N/A",
            direccion = "ESUCAR"
        )

        assertTrue(u is CoordinadorUsuario)
        assertFalse(u.puedeRegistrarAvances())
        assertTrue(u.puedeEvaluarHitos())
        assertTrue(u.puedeAdministrarHitos())
        assertTrue(u.puedeGestionarFaqs())
        assertFalse(u.puedeGestionarUsuarios())
        assertTrue(u.obtenerPermisos().contains("ADMINISTRAR_HITOS"))
        assertTrue(u.obtenerMensajeBienvenida().contains("Coordinación"))
        assertTrue(u.obtenerAccionesPrincipales().size == 3)
        assertEquals(listOf("inicio", "faq", "avances", "perfil"), u.obtenerRutasPermitidas())
    }

    @Test
    fun `polimorfismo de AdministradorUsuario otorga todos los privilegios y ruta usuarios`() {
        val u = UsuarioSistemaFactory.crear(
            id = 4L,
            nombre = "Admin ESUCAR",
            rut = "11.111.111-1",
            grado = "Administrador TI",
            email = "admin@esucar.cl",
            rol = RolUsuario.ADMINISTRADOR,
            asignatura = "Plataforma",
            temaTesis = "Administración",
            profesorGuia = "N/A",
            direccion = "ESUCAR"
        )

        assertTrue(u is AdministradorUsuario)
        assertTrue(u.puedeRegistrarAvances())
        assertTrue(u.puedeEvaluarHitos())
        assertTrue(u.puedeAdministrarHitos())
        assertTrue(u.puedeGestionarFaqs())
        assertTrue(u.puedeGestionarUsuarios())
        assertTrue(u.obtenerPermisos().contains("GESTIONAR_USUARIOS"))
        assertTrue(u.obtenerMensajeBienvenida().contains("Administración"))
        assertTrue(u.obtenerAccionesPrincipales().size == 3)
        assertEquals(listOf("inicio", "avances", "faq", "usuarios", "perfil"), u.obtenerRutasPermitidas())
    }

    @Test
    fun `EstadoHito resuelve por nombre, etiqueta o valor por defecto y modelos de dominio conservan datos`() {
        assertEquals(EstadoHito.APROBADO, EstadoHito.fromString("APROBADO"))
        assertEquals(EstadoHito.EN_DESARROLLO, EstadoHito.fromString("En desarrollo"))
        assertEquals(EstadoHito.ENVIADO, EstadoHito.fromString("enviado"))
        assertEquals(EstadoHito.POR_INICIAR, EstadoHito.fromString("desconocido"))

        val hito = Hito(id = 1, titulo = "Hito 1", descripcion = "Desc", fechaLimite = "24/04/2026")
        val avance = Avance(id = 2, hitoId = 1, titulo = "Avance 1", descripcion = "Detalle", fecha = "20/04/2026")
        val faq = PreguntaFrecuente(id = 3, categoria = "APA 7", pregunta = "¿Cómo citar?", respuesta = "Autor y año")
        val etapa = EtapaMetodologica(1, "Etapa", "Resumen", listOf("Paso 1"))
        val uiState = PerfilUiState(nombre = "Rodrigo", errores = PerfilErrores(nombre = "err"))
        val ref = RespuestaCrossref(ResultadosCrossref(listOf(ReferenciaAcademica("10.1/a", listOf("Título")))))

        assertEquals(0, hito.porcentajeAvance)
        assertEquals(1, avance.horasDedicadas)
        assertEquals("APA 7", faq.categoria)
        assertEquals(1, etapa.orientaciones.size)
        assertEquals("err", uiState.errores.nombre)
        assertEquals("10.1/a", ref.message.items.first().DOI)
    }
}
