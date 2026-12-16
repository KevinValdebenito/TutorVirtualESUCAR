package cl.duoc.tutorvirtual

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.navigation.NavegacionRoles
import cl.duoc.tutorvirtual.ui.screens.AdminUsuariosScreen
import cl.duoc.tutorvirtual.ui.screens.AvancesScreen
import cl.duoc.tutorvirtual.ui.screens.FaqScreen
import cl.duoc.tutorvirtual.ui.screens.GuiaMetodologicaScreen
import cl.duoc.tutorvirtual.ui.screens.LoginScreen
import cl.duoc.tutorvirtual.ui.screens.PantallaInicio
import cl.duoc.tutorvirtual.ui.screens.PerfilScreen
import cl.duoc.tutorvirtual.ui.screens.RecoverPasswordScreen
import cl.duoc.tutorvirtual.ui.screens.RegisterScreen
import cl.duoc.tutorvirtual.ui.theme.TutorVirtualESUCARTheme
import cl.duoc.tutorvirtual.ui.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            TutorVirtualESUCARTheme {
                TutorVirtualApp()
            }
        }
    }
}

@Composable
fun TutorVirtualApp() {
    val app = LocalContext.current.applicationContext as TutorApplication
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.factory(app.container.authRepository)
    )
    val usuarioActual by authViewModel.usuarioActual.collectAsState()

    val claveSesion = usuarioActual?.let { "${it.id}:${it.rol.name}" }

    AnimatedContent(
        targetState = claveSesion,
        label = "TransicionSesion"
    ) { sesion ->
        val usuario = usuarioActual
        if (sesion == null || usuario == null) {
            FlujoAutenticacion(authViewModel = authViewModel)
        } else {
            TutorVirtualAppPrincipal(
                usuario = usuario,
                onCerrarSesion = authViewModel::cerrarSesion
            )
        }
    }
}

@Composable
private fun FlujoAutenticacion(authViewModel: AuthViewModel) {
    val authNavController = rememberNavController()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        NavHost(
            navController = authNavController,
            startDestination = "login",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable("login") {
                LoginScreen(
                    authViewModel = authViewModel,
                    onIrRegistro = { authNavController.navigate("register") },
                    onIrRecuperar = { authNavController.navigate("recover") }
                )
            }
            composable("register") {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onVolverLogin = { authNavController.popBackStack() }
                )
            }
            composable("recover") {
                RecoverPasswordScreen(
                    authViewModel = authViewModel,
                    onVolverLogin = { authNavController.popBackStack() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TutorVirtualAppPrincipal(
    usuario: UsuarioSistema,
    onCerrarSesion: () -> Unit,
    rutaInicial: String = "inicio"
) {
    val navController = rememberNavController()
    val destinosPermitidos = remember(usuario.rol) { NavegacionRoles.construirDestinosPara(usuario) }

    val pantallaActual by navController.currentBackStackEntryAsState()
    val ruta = pantallaActual?.destination?.route ?: rutaInicial
    val tituloPantalla = NavegacionRoles.etiquetaParaRuta(usuario, ruta)

    fun navegarA(destino: String) {
        if (!NavegacionRoles.puedeAccederARuta(usuario, destino)) return
        navController.navigate(destino) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tutor Virtual ESUCAR",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$tituloPantalla · ${usuario.rol.nombreVisible}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onCerrarSesion) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar sesión",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                destinosPermitidos.forEach { destino ->
                    NavigationBarItem(
                        selected = ruta == destino.ruta,
                        onClick = { navegarA(destino.ruta) },
                        icon = {
                            Icon(
                                imageVector = destino.icono,
                                contentDescription = destino.etiqueta
                            )
                        },
                        label = { Text(destino.etiqueta) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = rutaInicial,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable("inicio") {
                PantallaInicio(
                    usuario = usuario,
                    onNavigate = ::navegarA
                )
            }

            composable("guia") {
                if (NavegacionRoles.puedeAccederARuta(usuario, "guia")) {
                    ContenidoAdaptable {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                        ) {
                            GuiaMetodologicaScreen()
                        }
                    }
                } else {
                    PantallaAccesoRestringido()
                }
            }

            composable("faq") { FaqScreen(usuario = usuario) }
            composable("avances") { AvancesScreen(usuario = usuario) }

            composable("usuarios") {
                if (NavegacionRoles.puedeAccederARuta(usuario, "usuarios")) {
                    AdminUsuariosScreen(usuarioActual = usuario)
                } else {
                    PantallaAccesoRestringido()
                }
            }

            composable("perfil") { PerfilScreen() }
        }
    }
}

@Composable
private fun PantallaAccesoRestringido() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Tu rol institucional no tiene acceso a esta sección.",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}
