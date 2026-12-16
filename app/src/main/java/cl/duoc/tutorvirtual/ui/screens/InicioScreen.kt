package cl.duoc.tutorvirtual.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.tutorvirtual.R
import cl.duoc.tutorvirtual.data.model.UsuarioSistema

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaInicio(
    usuario: UsuarioSistema,
    onNavigate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }

        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_carabineros_chile),
                        contentDescription = "Carabineros de Chile",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1024f / 369f),
                        contentScale = ContentScale.Fit
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = usuario.obtenerMensajeBienvenida(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = usuario.resumenInstitucional(),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Tarjeta de privilegios polimórficos del rol activo
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Privilegios del rol: ${usuario.rol.nombreVisible}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    usuario.obtenerAccionesPrincipales().forEach { accion ->
                        Text(
                            text = "• $accion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (usuario.puedeRegistrarAvances()) {
                            AssistChip(onClick = { onNavigate("avances") }, label = { Text("Registrar avances") })
                        }
                        if (usuario.puedeEvaluarHitos()) {
                            AssistChip(onClick = { onNavigate("avances") }, label = { Text("Evaluar hitos") })
                        }
                        if (usuario.puedeAdministrarHitos()) {
                            AssistChip(onClick = { onNavigate("avances") }, label = { Text("Administrar hitos") })
                        }
                        if (usuario.puedeGestionarFaqs()) {
                            AssistChip(onClick = { onNavigate("faq") }, label = { Text("Gestionar FAQs") })
                        }
                        if (usuario.puedeGestionarUsuarios()) {
                            AssistChip(onClick = { onNavigate("usuarios") }, label = { Text("Gestionar usuarios") })
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Accesos principales",
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if ("guia" in usuario.obtenerRutasPermitidas()) {
            item {
                AccesoCard(
                    icono = Icons.AutoMirrored.Filled.List,
                    titulo = "Guía metodológica",
                    descripcion = "Revisa las etapas y referencias académicas Crossref para tu tesis.",
                    onClick = { onNavigate("guia") }
                )
            }
        }

        item {
            AccesoCard(
                icono = Icons.Default.Info,
                titulo = if (usuario.puedeGestionarFaqs()) "Gestionar FAQs" else "Preguntas frecuentes",
                descripcion = if (usuario.puedeGestionarFaqs()) {
                    "Consulta, crea, edita o elimina preguntas frecuentes en academico-service."
                } else {
                    "Resuelve dudas de metodología, APA 7, formato y defensa ESUCAR."
                },
                onClick = { onNavigate("faq") }
            )
        }

        item {
            AccesoCard(
                icono = Icons.Default.CheckCircle,
                titulo = if (usuario.puedeAdministrarHitos() || usuario.puedeEvaluarHitos()) {
                    "Gestión y evaluación de hitos"
                } else {
                    "Mis avances y hitos"
                },
                descripcion = "Seguimiento conectado a academico-service (Calendario 2026) y recordatorios.",
                onClick = { onNavigate("avances") }
            )
        }

        if (usuario.puedeGestionarUsuarios()) {
            item {
                AccesoCard(
                    icono = Icons.Default.AdminPanelSettings,
                    titulo = "Gestión de usuarios y roles",
                    descripcion = "Administra cuentas institucionales y asigna los 4 roles en usuarios-service.",
                    onClick = { onNavigate("usuarios") }
                )
            }
        }

        item {
            AccesoCard(
                icono = Icons.Default.Person,
                titulo = "Mi perfil",
                descripcion = "Actualiza tus datos institucionales y tu fotografía de credencial.",
                onClick = { onNavigate("perfil") }
            )
        }

        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.logo_gobierno_chile),
                            contentDescription = "Gobierno de Chile",
                            modifier = Modifier.size(76.dp),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Proyecto académico",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Prototipo estudiantil no oficial, desarrollado con fines educativos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccesoCard(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .widthIn(max = 700.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
