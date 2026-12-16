package cl.duoc.tutorvirtual.ui.navigation

import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.data.model.UsuarioSistemaFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavegacionRolesTest {

    private fun crearUsuario(rol: RolUsuario): UsuarioSistema = UsuarioSistemaFactory.crear(
        id = 1L,
        nombre = "Usuario ${rol.name}",
        rut = "18.345.678-9",
        grado = rol.nombreVisible,
        email = "${rol.name.lowercase()}@esucar.cl",
        rol = rol,
        asignatura = "Trabajo de Título II",
        temaTesis = "Protocolo",
        profesorGuia = "Prof. Melo",
        direccion = "ESUCAR"
    )

    @Test
    fun `Estudiante ve pestana Guia y Avances pero no tiene acceso a Usuarios`() {
        val estudiante = crearUsuario(RolUsuario.ESTUDIANTE)
        val destinos = NavegacionRoles.construirDestinosPara(estudiante)

        assertEquals(listOf("inicio", "guia", "faq", "avances", "perfil"), destinos.map { it.ruta })
        assertEquals("Avances", NavegacionRoles.etiquetaParaRuta(estudiante, "avances"))
        assertTrue(NavegacionRoles.puedeAccederARuta(estudiante, "guia"))
        assertFalse(NavegacionRoles.puedeAccederARuta(estudiante, "usuarios"))
        assertEquals("Inicio", NavegacionRoles.etiquetaParaRuta(estudiante, "ruta-desconocida"))
    }

    @Test
    fun `Profesor Guia y Coordinador ven Hitos y no ven Guia ni Usuarios`() {
        listOf(RolUsuario.PROFESOR_GUIA, RolUsuario.COORDINADOR).forEach { rol ->
            val usuario = crearUsuario(rol)
            val destinos = NavegacionRoles.construirDestinosPara(usuario)

            assertEquals(listOf("inicio", "faq", "avances", "perfil"), destinos.map { it.ruta })
            assertEquals("Hitos", NavegacionRoles.etiquetaParaRuta(usuario, "avances"))
            assertFalse(NavegacionRoles.puedeAccederARuta(usuario, "guia"))
            assertFalse(NavegacionRoles.puedeAccederARuta(usuario, "usuarios"))
            assertTrue(NavegacionRoles.puedeAccederARuta(usuario, "faq"))
        }
    }

    @Test
    fun `Administrador accede a Usuarios y Hitos pero no a Guia estudiantil`() {
        val admin = crearUsuario(RolUsuario.ADMINISTRADOR)
        val destinos = NavegacionRoles.construirDestinosPara(admin)

        assertEquals(listOf("inicio", "avances", "faq", "usuarios", "perfil"), destinos.map { it.ruta })
        assertEquals("Hitos", NavegacionRoles.etiquetaParaRuta(admin, "avances"))
        assertEquals("Usuarios", NavegacionRoles.etiquetaParaRuta(admin, "usuarios"))
        assertTrue(NavegacionRoles.puedeAccederARuta(admin, "usuarios"))
        assertFalse(NavegacionRoles.puedeAccederARuta(admin, "guia"))
    }
}
