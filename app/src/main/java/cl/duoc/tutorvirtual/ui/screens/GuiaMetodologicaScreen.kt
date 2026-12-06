package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tutorvirtual.data.repository.GuiaRepository
import cl.duoc.tutorvirtual.ui.viewmodel.GuiaViewModel

@Composable
fun GuiaMetodologicaScreen() {
    val modelo: GuiaViewModel = viewModel()
    val referencias = modelo.referencias.collectAsState().value
    val mensaje = modelo.mensaje.collectAsState().value

    var etapaSeleccionada by remember { mutableStateOf<Int?>(null) }
    val etapas = GuiaRepository.etapas
    val etapa = etapas.firstOrNull { it.id == etapaSeleccionada }

    AnimatedVisibility(
        visible = etapa == null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Guía metodológica", style = MaterialTheme.typography.headlineSmall)
                Text("Selecciona una etapa para revisar sus orientaciones.")
            }

            items(etapas) { etapaGuia ->
                OutlinedButton(
                    onClick = { etapaSeleccionada = etapaGuia.id },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${etapaGuia.id}. ${etapaGuia.titulo}")
                }
            }

            item {
                Text("Referencias de Crossref", style = MaterialTheme.typography.titleMedium)
            }

            if (mensaje.isNotEmpty()) {
                item { Text(mensaje) }
            }

            items(referencias) { referencia ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = referencia.title?.firstOrNull() ?: "Referencia académica",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "DOI ${referencia.DOI}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = etapa != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        if (etapa != null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(etapa.titulo, style = MaterialTheme.typography.headlineSmall)
                Text(etapa.descripcion)
                Text("Orientaciones", style = MaterialTheme.typography.titleMedium)
                etapa.orientaciones.forEachIndexed { index, orientacion ->
                    Text("${index + 1}. $orientacion")
                }
                OutlinedButton(onClick = { etapaSeleccionada = null }) {
                    Text("Volver a las etapas")
                }
            }
        }
    }
}