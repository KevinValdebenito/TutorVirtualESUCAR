package cl.duoc.tutorvirtual.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.data.model.Avance
import cl.duoc.tutorvirtual.data.model.EstadoHito
import cl.duoc.tutorvirtual.data.model.Hito
import cl.duoc.tutorvirtual.data.model.UsuarioSistema
import cl.duoc.tutorvirtual.notificaciones.RecordatoriosHitos
import cl.duoc.tutorvirtual.ui.components.ContenidoAdaptable
import cl.duoc.tutorvirtual.ui.viewmodel.HitoViewModel
import cl.duoc.tutorvirtual.util.FechasHito
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvancesScreen(usuario: UsuarioSistema) {

    val modelo: HitoViewModel = viewModel()

    val hitos by modelo.hitos.collectAsState()
    val avances by modelo.avances.collectAsState()
    val cargando by modelo.cargando.collectAsState()
    val estadoSync by modelo.estadoSincronizacion.collectAsState()
    val mensajeOperacion by modelo.mensajeOperacion.collectAsState()
    val formulario by modelo.formularioAvance.collectAsState()
    val contexto = LocalContext.current
    var mostrarPruebaAlConcederPermiso by remember { mutableStateOf(false) }

    var mostrarCrearHito by remember { mutableStateOf(false) }
    var nuevoHitoTitulo by remember { mutableStateOf("") }
    var nuevoHitoDesc by remember { mutableStateOf("") }
    var nuevoHitoFecha by remember { mutableStateOf("15/11/2026") }

    var hitoParaEvaluar by remember { mutableStateOf<Hito?>(null) }
    var evalEstado by remember { mutableStateOf(EstadoHito.EN_DESARROLLO) }
    var evalPorcentaje by remember { mutableStateOf("50") }
    var evalComentario by remember { mutableStateOf("") }

    var hitoParaEliminar by remember { mutableStateOf<Hito?>(null) }
    var avanceParaEliminar by remember { mutableStateOf<Avance?>(null) }

    val permisoNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido && mostrarPruebaAlConcederPermiso) {
            RecordatoriosHitos.mostrarPrueba(contexto)
        }
        mostrarPruebaAlConcederPermiso = false
    }

    fun probarNotificacion() {
        if (RecordatoriosHitos.tienePermiso(contexto)) {
            RecordatoriosHitos.mostrarPrueba(contexto)
        } else if (Build.VERSION.SDK_INT >= 33) {
            mostrarPruebaAlConcederPermiso = true
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (avanceParaEliminar != null) {
        AlertDialog(
            onDismissRequest = { avanceParaEliminar = null },
            title = { Text("Eliminar avance") },
            text = { Text("¿Seguro que deseas eliminar este avance?") },
            confirmButton = {
                TextButton(onClick = {
                    avanceParaEliminar?.let { modelo.eliminarAvance(it.id) }
                    avanceParaEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { avanceParaEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    if (hitoParaEliminar != null) {
        val h = hitoParaEliminar!!
        AlertDialog(
            onDismissRequest = { hitoParaEliminar = null },
            title = { Text("Eliminar hito") },
            text = { Text("¿Eliminar «${h.titulo}» y sus avances asociados en academico-service?") },
            confirmButton = {
                TextButton(onClick = {
                    modelo.eliminarHito(h.id)
                    hitoParaEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { hitoParaEliminar = null }) { Text("Cancelar") }
            }
        )
    }

    if (hitoParaEvaluar != null) {
        val h = hitoParaEvaluar!!
        AlertDialog(
            onDismissRequest = { hitoParaEvaluar = null },
            title = { Text("Evaluar hito") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(h.titulo, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EstadoHito.entries.forEach { est ->
                            FilterChip(
                                selected = evalEstado == est,
                                onClick = { evalEstado = est },
                                label = { Text(est.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = evalPorcentaje,
                        onValueChange = { evalPorcentaje = it.filter { c -> c.isDigit() } },
                        label = { Text("Progreso (0 a 100%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = evalComentario,
                        onValueChange = { evalComentario = it },
                        label = { Text("Comentario docente") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pct = evalPorcentaje.toIntOrNull()?.coerceIn(0, 100) ?: h.porcentajeAvance
                    modelo.evaluarHito(h.id, evalEstado, pct, evalComentario)
                    hitoParaEvaluar = null
                }) { Text("Guardar evaluación") }
            },
            dismissButton = {
                TextButton(onClick = { hitoParaEvaluar = null }) { Text("Cancelar") }
            }
        )
    }

    ContenidoAdaptable {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(),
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
                            text = if (usuario.puedeAdministrarHitos() || usuario.puedeEvaluarHitos()) {
                                "Hitos y supervisión"
                            } else {
                                "Mis avances"
                            },
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = estadoSync,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { modelo.recargar() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar con academico-service")
                    }
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = { probarNotificacion() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Probar notificación local")
                }
                Text(
                    "Los recordatorios se programan para las 09:00 del día anterior a cada hito pendiente.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (mensajeOperacion != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mensajeOperacion.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (usuario.puedeAdministrarHitos()) {
                item {
                    OutlinedButton(
                        onClick = { mostrarCrearHito = !mostrarCrearHito },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(if (mostrarCrearHito) " Cancelar nuevo hito" else " Crear nuevo hito (Calendario 2026)")
                    }

                    AnimatedVisibility(visible = mostrarCrearHito) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Nuevo hito académico", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = nuevoHitoTitulo,
                                    onValueChange = { nuevoHitoTitulo = it },
                                    label = { Text("Título del hito") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = nuevoHitoDesc,
                                    onValueChange = { nuevoHitoDesc = it },
                                    label = { Text("Descripción") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = nuevoHitoFecha,
                                    onValueChange = { nuevoHitoFecha = it },
                                    label = { Text("Fecha límite (dd/MM/yyyy)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        modelo.crearHito(nuevoHitoTitulo, nuevoHitoDesc, nuevoHitoFecha)
                                        nuevoHitoTitulo = ""
                                        nuevoHitoDesc = ""
                                        mostrarCrearHito = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Guardar hito en backend")
                                }
                            }
                        }
                    }
                }
            }

            if (cargando) {
                item { CircularProgressIndicator() }
            } else if (hitos.isEmpty()) {
                item { Text("No hay hitos registrados.") }
            } else {
                items(hitos, key = { it.id }) { hito ->
                    var mostrarPauta by rememberSaveable(hito.id) { mutableStateOf(false) }
                    val mostrarFormulario = formulario.visible && formulario.hitoId == hito.id
                    val avancesDelHito = avances.filter { it.hitoId == hito.id }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    hito.titulo,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                if (usuario.puedeAdministrarHitos()) {
                                    IconButton(onClick = { hitoParaEliminar = hito }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar hito",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            Text(hito.descripcion)
                            Text("Fecha límite: ${hito.fechaLimite}")

                            OutlinedButton(
                                onClick = { mostrarPauta = !mostrarPauta },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (mostrarPauta) "Ocultar pauta del hito" else "Ver pauta del hito")
                            }

                            AnimatedVisibility(
                                visible = mostrarPauta,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Formato requerido", style = MaterialTheme.typography.titleMedium)
                                        Text(hito.formatoRequerido)

                                        Text("Criterios de evaluación", style = MaterialTheme.typography.titleMedium)
                                        hito.criteriosEvaluacion
                                            .lineSequence()
                                            .filter { it.isNotBlank() }
                                            .forEach { criterio -> Text("• $criterio") }

                                        if (hito.comentariosDocente.isNotBlank()) {
                                            Text("Comentario del profesor guía", style = MaterialTheme.typography.titleMedium)
                                            Text(hito.comentariosDocente)
                                        }
                                    }
                                }
                            }

                            if (usuario.puedeAdministrarHitos() || usuario.puedeEvaluarHitos()) {
                                OutlinedButton(
                                    onClick = {
                                        val fechaInicial = FechasHito.leer(hito.fechaLimite) ?: LocalDate.now()
                                        val selector = DatePickerDialog(
                                            contexto,
                                            { _, anio, mes, dia ->
                                                val fecha = FechasHito.mostrar(LocalDate.of(anio, mes + 1, dia))
                                                modelo.actualizarFechaLimite(hito.id, fecha)
                                            },
                                            fechaInicial.year,
                                            fechaInicial.monthValue - 1,
                                            fechaInicial.dayOfMonth
                                        )
                                        selector.show()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Cambiar fecha límite")
                                }
                            }

                            Text("Estado: ${hito.estado.label}")
                            Text("Progreso: ${hito.porcentajeAvance}%")

                            LinearProgressIndicator(
                                progress = { hito.porcentajeAvance / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (usuario.puedeEvaluarHitos()) {
                                Button(
                                    onClick = {
                                        hitoParaEvaluar = hito
                                        evalEstado = hito.estado
                                        evalPorcentaje = hito.porcentajeAvance.toString()
                                        evalComentario = hito.comentariosDocente
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Evaluar / comentar hito")
                                }
                            }

                            HorizontalDivider()

                            Text("Avances registrados", style = MaterialTheme.typography.titleMedium)

                            if (avancesDelHito.isEmpty()) {
                                Text("Aún no hay avances registrados.")
                            }

                            avancesDelHito.forEach { avance ->
                                Text(avance.titulo, style = MaterialTheme.typography.titleSmall)
                                Text(avance.descripcion)
                                Text("Fecha: ${avance.fecha}")

                                if (usuario.puedeRegistrarAvances()) {
                                    TextButton(onClick = { avanceParaEliminar = avance }) {
                                        Text("Eliminar avance")
                                    }
                                }
                                HorizontalDivider()
                            }

                            if (usuario.puedeRegistrarAvances() && hito.estado != EstadoHito.APROBADO) {
                                OutlinedButton(
                                    onClick = { modelo.alternarFormularioAvance(hito.id) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (mostrarFormulario) "Cancelar" else "Registrar avance")
                                }
                            }

                            AnimatedVisibility(
                                visible = mostrarFormulario && usuario.puedeRegistrarAvances(),
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = formulario.titulo,
                                        onValueChange = modelo::onTituloAvanceChange,
                                        label = { Text("Título del avance") },
                                        isError = formulario.errorTitulo != null,
                                        trailingIcon = {
                                            if (formulario.errorTitulo != null) {
                                                Icon(
                                                    imageVector = Icons.Default.Warning,
                                                    contentDescription = "Error",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        },
                                        supportingText = { formulario.errorTitulo?.let { Text(it) } },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = formulario.descripcion,
                                        onValueChange = modelo::onDescripcionAvanceChange,
                                        label = { Text("Descripción") },
                                        isError = formulario.errorDescripcion != null,
                                        trailingIcon = {
                                            if (formulario.errorDescripcion != null) {
                                                Icon(
                                                    imageVector = Icons.Default.Warning,
                                                    contentDescription = "Error",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        },
                                        supportingText = { formulario.errorDescripcion?.let { Text(it) } },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    formulario.errorGeneral?.let { mensaje ->
                                        Text(
                                            mensaje,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }

                                    Button(
                                        onClick = { modelo.registrarAvance() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Guardar avance")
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
