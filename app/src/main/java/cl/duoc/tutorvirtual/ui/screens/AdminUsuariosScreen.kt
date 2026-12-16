package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.TutorApplication
import cl.duoc.tutorvirtual.data.model.RolUsuario
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.viewmodel.AdminUsuariosViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUsuariosScreen(usuarioActual: UsuarioSistema) {
    val app = LocalContext.current.applicationContext as TutorApplication
    val viewModel: AdminUsuariosViewModel = viewModel(
        factory = AdminUsuariosViewModel.factory(app.container.authRepository)
    )
    val estado by viewModel.uiState.collectAsState()

    var mostrarCrear by remember { mutableStateOf(false) }
    var nuevoNombre by remember { mutableStateOf("") }
    var nuevoRut by remember { mutableStateOf("") }
    var nuevoEmail by remember { mutableStateOf("") }
    var nuevaClave by remember { mutableStateOf("") }
    var nuevoRol by remember { mutableStateOf(RolUsuario.PROFESOR_GUIA) }
    var usuarioEliminar by remember { mutableStateOf<UsuarioSistema?>(null) }

    ContenidoAdaptable {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gestión de usuarios",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "CRUD conectado a usuarios-service (8081)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.cargarUsuarios() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Recargar usuarios")
                    }
                }
            }

            item {
                Button(
                    onClick = { mostrarCrear = !mostrarCrear },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(if (mostrarCrear) " Ocultar formulario" else " Crear usuario con rol")
                }
            }

            item {
                AnimatedVisibility(visible = mostrarCrear) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Nuevo usuario institucional", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = nuevoNombre,
                                onValueChange = { nuevoNombre = it },
                                label = { Text("Nombre completo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = nuevoRut,
                                onValueChange = { nuevoRut = it },
                                label = { Text("RUT (ej. 19.111.222-3)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = nuevoEmail,
                                onValueChange = { nuevoEmail = it },
                                label = { Text("Correo institucional") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = nuevaClave,
                                onValueChange = { nuevaClave = it },
                                label = { Text("Contraseña (mín. 6 caracteres)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Rol asignado:", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                RolUsuario.entries.forEach { rol ->
                                    FilterChip(
                                        selected = nuevoRol == rol,
                                        onClick = { nuevoRol = rol },
                                        label = { Text(rol.nombreVisible) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    viewModel.crearUsuarioConRol(
                                        nuevoNombre, nuevoRut, nuevoEmail, nuevaClave, nuevoRol
                                    )
                                    nuevoNombre = ""
                                    nuevoRut = ""
                                    nuevoEmail = ""
                                    nuevaClave = ""
                                    mostrarCrear = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Guardar usuario")
                            }
                        }
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = estado.filtroRol == null,
                        onClick = { viewModel.cargarUsuarios(null) },
                        label = { Text("Todos") }
                    )
                    RolUsuario.entries.forEach { rol ->
                        FilterChip(
                            selected = estado.filtroRol == rol,
                            onClick = { viewModel.cargarUsuarios(rol) },
                            label = { Text(rol.nombreVisible) }
                        )
                    }
                }
            }

            if (estado.mensaje != null || estado.error != null) {
                item {
                    val esError = estado.error != null
                    Surface(
                        color = if (esError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = estado.error ?: estado.mensaje.orEmpty(),
                            color = if (esError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (estado.cargando) {
                item { CircularProgressIndicator() }
            } else {
                items(estado.usuarios, key = { it.id }) { u ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${u.email} · RUT ${u.rut}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "Rol: ${u.rol.nombreVisible}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (u.id != usuarioActual.id) {
                                    IconButton(onClick = { usuarioEliminar = u }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar usuario",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (u.id != usuarioActual.id) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (u.activo) "Cuenta activa" else "Cuenta desactivada", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = u.activo,
                                        onCheckedChange = { nuevoActivo ->
                                            viewModel.cambiarRolYEstado(u.id, u.rol, nuevoActivo)
                                        }
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RolUsuario.entries.forEach { rol ->
                                        OutlinedButton(
                                            onClick = { viewModel.cambiarRolYEstado(u.id, rol, u.activo) },
                                            enabled = u.rol != rol
                                        ) {
                                            Text(rol.nombreVisible, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (usuarioEliminar != null) {
        val target = usuarioEliminar!!
        AlertDialog(
            onDismissRequest = { usuarioEliminar = null },
            title = { Text("Eliminar usuario") },
            text = { Text("¿Seguro que deseas eliminar a ${target.nombre} (${target.email})?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminarUsuario(target.id)
                    usuarioEliminar = null
                }) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { usuarioEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
