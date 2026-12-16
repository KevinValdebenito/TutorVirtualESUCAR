package cl.duoc.tutorvirtual

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistemaFactory
import cl.duoc.tutorvirtual.ui.theme.TutorVirtualESUCARTheme
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas de interfaz (Compose UI Test) que verifican la barra de navegación y las guardas
 * de acceso aplicadas en [TutorVirtualAppPrincipal] para los 4 roles institucionales.
 */
class NavegacionRolesUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun usuarioConRol(rol: RolUsuario) = UsuarioSistemaFactory.crear(
        id = 1L,
        nombre = "Usuario ${rol.nombreVisible}",
        rut = "18.345.678-9",
        grado = rol.nombreVisible,
        email = "${rol.name.lowercase()}@esucar.cl",
        rol = rol,
        asignatura = "Trabajo de Título II",
        temaTesis = "Protocolo preventivo",
        profesorGuia = "Prof. Nelson Melo",
        direccion = "ESUCAR"
    )

    @Test
    fun estudianteVeBarraConGuiaYAvancesYSinUsuarios() {
        composeRule.setContent {
            TutorVirtualESUCARTheme {
                TutorVirtualAppPrincipal(
                    usuario = usuarioConRol(RolUsuario.ESTUDIANTE),
                    onCerrarSesion = {}
                )
            }
        }

        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
        composeRule.onNodeWithText("Guía").assertIsDisplayed()
        composeRule.onNodeWithText("FAQ").assertIsDisplayed()
        composeRule.onNodeWithText("Avances").assertIsDisplayed()
        composeRule.onNodeWithText("Perfil").assertIsDisplayed()
        composeRule.onNodeWithText("Usuarios").assertDoesNotExist()
    }

    @Test
    fun profesorGuiaVeHitosYSinGuiaNiUsuarios() {
        composeRule.setContent {
            TutorVirtualESUCARTheme {
                TutorVirtualAppPrincipal(
                    usuario = usuarioConRol(RolUsuario.PROFESOR_GUIA),
                    onCerrarSesion = {}
                )
            }
        }

        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
        composeRule.onNodeWithText("FAQ").assertIsDisplayed()
        composeRule.onNodeWithText("Hitos").assertIsDisplayed()
        composeRule.onNodeWithText("Perfil").assertIsDisplayed()
        composeRule.onNodeWithText("Guía").assertDoesNotExist()
        composeRule.onNodeWithText("Usuarios").assertDoesNotExist()
    }

    @Test
    fun administradorVePestanaUsuariosYHitosYSinGuia() {
        composeRule.setContent {
            TutorVirtualESUCARTheme {
                TutorVirtualAppPrincipal(
                    usuario = usuarioConRol(RolUsuario.ADMINISTRADOR),
                    onCerrarSesion = {}
                )
            }
        }

        composeRule.onNodeWithText("Inicio").assertIsDisplayed()
        composeRule.onNodeWithText("Hitos").assertIsDisplayed()
        composeRule.onNodeWithText("FAQ").assertIsDisplayed()
        composeRule.onNodeWithText("Usuarios").assertIsDisplayed()
        composeRule.onNodeWithText("Perfil").assertIsDisplayed()
        composeRule.onNodeWithText("Guía").assertDoesNotExist()
    }

    @Test
    fun estudianteBloqueadoSiIntentaAbrirRutaUsuarios() {
        composeRule.setContent {
            TutorVirtualESUCARTheme {
                TutorVirtualAppPrincipal(
                    usuario = usuarioConRol(RolUsuario.ESTUDIANTE),
                    onCerrarSesion = {},
                    rutaInicial = "usuarios"
                )
            }
        }

        composeRule
            .onNodeWithText("Tu rol institucional no tiene acceso a esta sección.")
            .assertIsDisplayed()
    }

    @Test
    fun coordinadorBloqueadoSiIntentaAbrirRutaGuia() {
        composeRule.setContent {
            TutorVirtualESUCARTheme {
                TutorVirtualAppPrincipal(
                    usuario = usuarioConRol(RolUsuario.COORDINADOR),
                    onCerrarSesion = {},
                    rutaInicial = "guia"
                )
            }
        }

        composeRule
            .onNodeWithText("Tu rol institucional no tiene acceso a esta sección.")
            .assertIsDisplayed()
    }
}
