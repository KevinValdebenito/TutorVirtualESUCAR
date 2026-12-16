package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    authViewModel: AuthViewModel,
    onVolverLogin: () -> Unit
) {
    val estado by authViewModel.registerState.collectAsState()

    ContenidoAdaptable {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    authViewModel.limpiarEstadoRegistro()
                    onVolverLogin()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver a inicio de sesión"
                    )
                }
                Text(
                    text = "Registro de usuario",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            AnimatedVisibility(
                visible = estado.registroExitoso,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = estado.mensajeExito ?: "Cuenta creada correctamente.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(
                            onClick = {
                                authViewModel.limpiarEstadoRegistro()
                                onVolverLogin()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ir a iniciar sesión")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !estado.registroExitoso) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Rol asignado: ${RolUsuario.ESTUDIANTE.nombreVisible}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Por seguridad institucional (mínimo privilegio), el autoregistro crea cuentas de Estudiante. Los roles de Profesor Guía, Coordinador y Administrador son gestionados por un Administrador.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    OutlinedTextField(
                        value = estado.nombre,
                        onValueChange = authViewModel::onRegisterNombreChange,
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        isError = estado.errorNombre != null,
                        trailingIcon = {
                            if (estado.errorNombre != null) {
                                Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        supportingText = {
                            estado.errorNombre?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    )

                    OutlinedTextField(
                        value = estado.rut,
                        onValueChange = authViewModel::onRegisterRutChange,
                        label = { Text("RUT") },
                        placeholder = { Text("18.345.678-9") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                        isError = estado.errorRut != null,
                        trailingIcon = {
                            if (estado.errorRut != null) {
                                Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        supportingText = {
                            estado.errorRut?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    )

                    OutlinedTextField(
                        value = estado.grado,
                        onValueChange = authViewModel::onRegisterGradoChange,
                        label = { Text("Grado / Cargo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = estado.asignatura,
                        onValueChange = authViewModel::onRegisterAsignaturaChange,
                        label = { Text("Asignatura / Unidad") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.School, contentDescription = null) }
                    )

                    OutlinedTextField(
                        value = estado.email,
                        onValueChange = authViewModel::onRegisterEmailChange,
                        label = { Text("Correo institucional") },
                        placeholder = { Text("nombre.apellido@esucar.cl") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        isError = estado.errorEmail != null,
                        trailingIcon = {
                            if (estado.errorEmail != null) {
                                Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        supportingText = {
                            estado.errorEmail?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    )

                    OutlinedTextField(
                        value = estado.password,
                        onValueChange = authViewModel::onRegisterPasswordChange,
                        label = { Text("Contraseña (mínimo 6 caracteres)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        isError = estado.errorPassword != null,
                        trailingIcon = {
                            if (estado.errorPassword != null) {
                                Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        supportingText = {
                            estado.errorPassword?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    )

                    OutlinedTextField(
                        value = estado.confirmarPassword,
                        onValueChange = authViewModel::onRegisterConfirmarPasswordChange,
                        label = { Text("Confirmar contraseña") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        isError = estado.errorConfirmarPassword != null,
                        trailingIcon = {
                            if (estado.errorConfirmarPassword != null) {
                                Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        supportingText = {
                            estado.errorConfirmarPassword?.let {
                                Text(it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    AnimatedVisibility(visible = estado.errorGeneral != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = estado.errorGeneral.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = authViewModel::registrarUsuario,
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
                            Text("Registrando…")
                        } else {
                            Text("Registrar cuenta")
                        }
                    }
                }
            }
        }
    }
}
