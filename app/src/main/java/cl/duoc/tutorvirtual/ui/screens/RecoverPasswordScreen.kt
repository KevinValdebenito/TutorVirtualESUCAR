package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.viewmodel.AuthViewModel

@Composable
fun RecoverPasswordScreen(
    authViewModel: AuthViewModel,
    onVolverLogin: () -> Unit
) {
    val estado by authViewModel.recoverState.collectAsState()

    ContenidoAdaptable {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    authViewModel.limpiarEstadoRecuperacion()
                    onVolverLogin()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver a inicio de sesión"
                    )
                }
                Text(
                    text = "Recuperar contraseña",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            AnimatedContent(
                targetState = Triple(estado.paso, estado.completado, estado.codigoGeneradoDemo),
                label = "FlujoRecuperacion"
            ) { (paso, completado, codigoDemo) ->
                when {
                    completado -> {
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
                                    text = estado.mensajeExito ?: "Contraseña actualizada correctamente.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Button(
                                    onClick = {
                                        authViewModel.limpiarEstadoRecuperacion()
                                        onVolverLogin()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Volver a iniciar sesión")
                                }
                            }
                        }
                    }

                    paso == 1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Paso 1 de 2: Valida tu identidad institucional ingresando correo y RUT.",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            OutlinedTextField(
                                value = estado.email,
                                onValueChange = authViewModel::onRecoverEmailChange,
                                label = { Text("Correo institucional") },
                                placeholder = { Text("rodrigo.morales@esucar.cl") },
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
                                value = estado.rut,
                                onValueChange = authViewModel::onRecoverRutChange,
                                label = { Text("RUT registrado") },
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

                            Button(
                                onClick = authViewModel::solicitarCodigoRecuperacion,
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
                                    Text("Validando datos…")
                                } else {
                                    Text("Generar código de verificación")
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Paso 2 de 2: Ingresa el código de verificación y tu nueva contraseña.",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            if (!codigoDemo.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Código de verificación temporal:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = codigoDemo,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (!estado.avisoModoEvaluacion.isNullOrBlank()) {
                                            Text(
                                                text = estado.avisoModoEvaluacion.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            } else if (!estado.mensajeExito.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = estado.mensajeExito.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = estado.codigoIngresado,
                                onValueChange = authViewModel::onRecoverCodigoChange,
                                label = { Text("Código de 6 dígitos") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                                isError = estado.errorCodigo != null,
                                trailingIcon = {
                                    if (estado.errorCodigo != null) {
                                        Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                                    }
                                },
                                supportingText = {
                                    estado.errorCodigo?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                                }
                            )

                            OutlinedTextField(
                                value = estado.nuevaPassword,
                                onValueChange = authViewModel::onRecoverNuevaPasswordChange,
                                label = { Text("Nueva contraseña") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                isError = estado.errorNuevaPassword != null,
                                trailingIcon = {
                                    if (estado.errorNuevaPassword != null) {
                                        Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                                    }
                                },
                                supportingText = {
                                    estado.errorNuevaPassword?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            )

                            OutlinedTextField(
                                value = estado.confirmarNuevaPassword,
                                onValueChange = authViewModel::onRecoverConfirmarNuevaPasswordChange,
                                label = { Text("Confirmar nueva contraseña") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                isError = estado.errorConfirmarNuevaPassword != null,
                                trailingIcon = {
                                    if (estado.errorConfirmarNuevaPassword != null) {
                                        Icon(Icons.Default.Warning, "Error", tint = MaterialTheme.colorScheme.error)
                                    }
                                },
                                supportingText = {
                                    estado.errorConfirmarNuevaPassword?.let {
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

                            Button(
                                onClick = authViewModel::restablecerPassword,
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
                                    Text("Actualizando contraseña…")
                                } else {
                                    Text("Restablecer contraseña")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
