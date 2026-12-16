package cl.duoc.tutorvirtual.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector
import cl.duoc.tutorvirtual.data.model.UsuarioSistema

data class DestinoPrincipal(
    val ruta: String,
    val etiqueta: String,
    val icono: ImageVector
)

/**
 * Política de navegación por rol utilizada por la barra inferior y las guardas de ruta de [MainActivity].
 */
object NavegacionRoles {

    fun construirDestinosPara(usuario: UsuarioSistema): List<DestinoPrincipal> {
        val etiquetaHitos = if (usuario.puedeEvaluarHitos() || usuario.puedeAdministrarHitos()) {
            "Hitos"
        } else {
            "Avances"
        }
        val catalogo = mapOf(
            "inicio" to DestinoPrincipal("inicio", "Inicio", Icons.Default.Home),
            "guia" to DestinoPrincipal("guia", "Guía", Icons.AutoMirrored.Filled.List),
            "faq" to DestinoPrincipal("faq", "FAQ", Icons.Default.Info),
            "avances" to DestinoPrincipal("avances", etiquetaHitos, Icons.Default.CheckCircle),
            "usuarios" to DestinoPrincipal("usuarios", "Usuarios", Icons.Default.AdminPanelSettings),
            "perfil" to DestinoPrincipal("perfil", "Perfil", Icons.Default.Person)
        )
        return usuario.obtenerRutasPermitidas().mapNotNull { catalogo[it] }
    }

    fun puedeAccederARuta(usuario: UsuarioSistema, ruta: String): Boolean {
        if (ruta == "usuarios" && !usuario.puedeGestionarUsuarios()) return false
        return ruta in usuario.obtenerRutasPermitidas()
    }

    fun etiquetaParaRuta(usuario: UsuarioSistema, ruta: String): String {
        return construirDestinosPara(usuario).firstOrNull { it.ruta == ruta }?.etiqueta ?: "Inicio"
    }
}
