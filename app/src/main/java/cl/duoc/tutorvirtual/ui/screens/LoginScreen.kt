package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.viewmodel.AuthViewModel

private data class CuentaDemo(
    val rol: String,
    val email: String,
    val password: String
)

private val cuentasDemoEsucar = listOf(
    CuentaDemo("Estudiante", "rodrigo.morales@esucar.cl", "Esucar2026!"),
    CuentaDemo("Profesor Guía", "nelson.melo@esucar.cl", "Guia2026!"),
    CuentaDemo("Coordinador", "claudia.fuentes@esucar.cl", "Coord2026!"),
    CuentaDemo("Administrador", "admin@esucar.cl", "Admin2026!")
)

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onIrRegistro: () -> Unit,
    onIrRecuperar: () -> Unit
) {
    val estado by authViewModel.loginState.collectAsState()
    val hostActual by authViewModel.hostServidor.collectAsState()

    var mostrarPassword by remember { mutableStateOf(false) }
    var mostrarCuentasDemo by remember { mutableStateOf(false) }
    var mostrarDialogoServidor by remember { mutableStateOf(false) }
    var hostEditable by remember(hostActual) { mutableStateOf(hostActual) }

    ContenidoAdaptable {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = {
                            hostEditable = hostActual
                            mostrarDialogoServidor = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configurar servidor backend",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Image(
                        painter = painterResource(R.drawable.logo_carabineros_chile),
                        contentDescription = "Carabineros de Chile",
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .aspectRatio(1024f / 369f),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Tutor Virtual ESUCAR",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "Inicia sesión con tu cuenta institucional",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Inicio de sesión",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    AnimatedVisibility(
                        visible = estado.mensajeInfo != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = estado.mensajeInfo.orEmpty(),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = estado.email,
                        onValueChange = authViewModel::onLoginEmailChange,
                        label = { Text("Correo institucional") },
                        placeholder = { Text("usuario@esucar.cl") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        isError = estado.errorEmail != null,
                        trailingIcon = {
                            if (estado.errorEmail != null) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Error en correo",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        supportingText = {
                            estado.errorEmail?.let {
                                Text(it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    OutlinedTextField(
                        value = estado.password,
                        onValueChange = authViewModel::onLoginPasswordChange,
                        label = { Text("Contraseña") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (mostrarPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        isError = estado.errorPassword != null,
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (estado.errorPassword != null) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Error en contraseña",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                                IconButton(onClick = { mostrarPassword = !mostrarPassword }) {
                                    Icon(
                                        imageVector = if (mostrarPassword) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = "Mostrar u ocultar contraseña"
                                    )
                                }
                            }
                        },
                        supportingText = {
                            estado.errorPassword?.let {
                                Text(it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    AnimatedVisibility(
                        visible = estado.errorGeneral != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = estado.errorGeneral.orEmpty(),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Button(
                        onClick = authViewModel::iniciarSesion,
                        enabled = !estado.cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (estado.cargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Verificando credenciales…")
                        } else {
                            Text("Iniciar sesión")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onIrRecuperar) {
                            Text("¿Olvidaste tu clave?")
                        }
                        TextButton(onClick = onIrRegistro) {
                            Text("Crear cuenta")
                        }
                    }
                }
            }

            // Tarjeta desplegable de cuentas demo (4 roles) para demostración rápida en defensa
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cuentas de prueba (4 roles ESUCAR)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Servidor activo: $hostActual:8081",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { mostrarCuentasDemo = !mostrarCuentasDemo }) {
                            Icon(
                                imageVector = if (mostrarCuentasDemo) {
                                    Icons.Default.ExpandLess
                                } else {
                                    Icons.Default.ExpandMore
                                },
                                contentDescription = "Ver cuentas de prueba"
                            )
                        }
                    }

                    AnimatedVisibility(visible = mostrarCuentasDemo) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            cuentasDemoEsucar.forEach { cuenta ->
                                OutlinedButton(
                                    onClick = {
                                        authViewModel.precargarCredencialesDemo(
                                            cuenta.email,
                                            cuenta.password
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${cuenta.rol} · ${cuenta.email}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogoServidor) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoServidor = false },
            title = { Text("Servidor de microservicios") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Usa 10.0.2.2 en emulador Android o la IP local de tu PC si pruebas desde un celular físico.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = hostEditable,
                        onValueChange = { hostEditable = it },
                        label = { Text("Host o IP (sin puerto)") },
                        placeholder = { Text("10.0.2.2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    authViewModel.actualizarHostServidor(hostEditable)
                    mostrarDialogoServidor = false
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoServidor = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
