package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.data.model.PreguntaFrecuente
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.viewmodel.FaqViewModel

@Composable
fun FaqScreen(usuario: UsuarioSistema) {

    val modelo: FaqViewModel = viewModel()

    val preguntas by modelo.preguntas.collectAsState()
    val categorias by modelo.categorias.collectAsState()
    val cargando by modelo.cargando.collectAsState()
    val mensajeOperacion by modelo.mensajeOperacion.collectAsState()

    var busqueda by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Todas") }
    var mostrarMenu by remember { mutableStateOf(false) }

    var faqEditando by remember { mutableStateOf<PreguntaFrecuente?>(null) }
    var mostrarDialogoFaq by remember { mutableStateOf(false) }
    var formCategoria by remember { mutableStateOf("Norma APA") }
    var formPregunta by remember { mutableStateOf("") }
    var formRespuesta by remember { mutableStateOf("") }
    var faqEliminar by remember { mutableStateOf<PreguntaFrecuente?>(null) }

    if (mostrarDialogoFaq) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoFaq = false },
            title = { Text(if (faqEditando == null) "Nueva pregunta frecuente" else "Editar pregunta frecuente") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = formCategoria,
                        onValueChange = { formCategoria = it },
                        label = { Text("Categoría") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = formPregunta,
                        onValueChange = { formPregunta = it },
                        label = { Text("Pregunta") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = formRespuesta,
                        onValueChange = { formRespuesta = it },
                        label = { Text("Respuesta") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val edit = faqEditando
                    if (edit == null) {
                        modelo.crearFaq(formCategoria, formPregunta, formRespuesta)
                    } else {
                        modelo.actualizarFaq(edit.id, formCategoria, formPregunta, formRespuesta)
                    }
                    mostrarDialogoFaq = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoFaq = false }) { Text("Cancelar") }
            }
        )
    }

    if (faqEliminar != null) {
        AlertDialog(
            onDismissRequest = { faqEliminar = null },
            title = { Text("Eliminar FAQ") },
            text = { Text("¿Eliminar esta pregunta frecuente de academico-service?") },
            confirmButton = {
                TextButton(onClick = {
                    faqEliminar?.let { modelo.eliminarFaq(it.id) }
                    faqEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { faqEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    ContenidoAdaptable {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Preguntas frecuentes",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (usuario.puedeGestionarFaqs()) {
                    FilledTonalIconButton(onClick = {
                        faqEditando = null
                        formCategoria = "Metodología"
                        formPregunta = ""
                        formRespuesta = ""
                        mostrarDialogoFaq = true
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar FAQ")
                    }
                }
            }

            if (mensajeOperacion != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = mensajeOperacion.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                label = { Text("Buscar pregunta") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box {
                OutlinedButton(onClick = { mostrarMenu = true }) {
                    Text("Categoría: $categoria")
                }

                DropdownMenu(
                    expanded = mostrarMenu,
                    onDismissRequest = { mostrarMenu = false }
                ) {
                    categorias.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item) },
                            onClick = {
                                categoria = item
                                mostrarMenu = false
                                modelo.buscar(busqueda, item)
                            }
                        )
                    }
                }
            }

            Button(
                onClick = { modelo.buscar(busqueda, categoria) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buscar")
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (cargando) {
                CircularProgressIndicator()
            } else if (preguntas.isEmpty()) {
                Text("No se encontraron preguntas.")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(preguntas, key = { it.id }) { pregunta ->
                        var expandido by remember { mutableStateOf(false) }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandido = !expandido }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pregunta.categoria,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge
                                    )

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (usuario.puedeGestionarFaqs()) {
                                            IconButton(onClick = {
                                                faqEditando = pregunta
                                                formCategoria = pregunta.categoria
                                                formPregunta = pregunta.pregunta
                                                formRespuesta = pregunta.respuesta
                                                mostrarDialogoFaq = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Editar FAQ")
                                            }
                                            IconButton(onClick = { faqEliminar = pregunta }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Eliminar FAQ",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (expandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = if (expandido) "Colapsar" else "Expandir",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = pregunta.pregunta,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                AnimatedVisibility(
                                    visible = expandido,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Column {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        HorizontalDivider()
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = pregunta.respuesta,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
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
