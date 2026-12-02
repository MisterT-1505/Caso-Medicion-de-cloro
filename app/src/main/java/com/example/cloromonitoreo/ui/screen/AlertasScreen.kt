package com.example.cloromonitoreo.ui.screen

import android.annotation.SuppressLint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cloromonitoreo.data.model.Alerta
import com.example.cloromonitoreo.data.model.CloroEstado
import com.example.cloromonitoreo.ui.viewmodel.AlertasViewModel
import java.util.Locale

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun AlertasScreen(
    viewModel: AlertasViewModel,
    onResolverAlerta: (Alerta) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val alertas by viewModel.alertasActivas.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.cargarAlertas()
    }

    val alertasFiltradas = if (uiState.soloCriticas) {
        alertas.filter { it.nivelGravedad == CloroEstado.CRITICO }
    } else {
        alertas
    }

    val escalaTitulo by animateFloatAsState(
        targetValue = if (uiState.soloCriticas) 1.04f else 1f,
        label = "escalaTituloAlertas"
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth < 600.dp) {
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
                        text = "Alertas y Desviaciones",
                        modifier = Modifier.graphicsLayer {
                            scaleX = escalaTitulo
                            scaleY = escalaTitulo
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = viewModel::cargarAlertas, enabled = !uiState.cargando) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar alertas")
                    }
                }
                uiState.mensajeEstado?.let { mensaje ->
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FilterChip(
                    selected = uiState.soloCriticas,
                    onClick = viewModel::toggleFiltroCriticas,
                    label = { Text("Mostrar únicamente críticas (<2.00 o >6.00 ppm)") }
                )
                Spacer(modifier = Modifier.height(12.dp))
                ListaTarjetasAlertas(
                    alertas = alertasFiltradas,
                    onResolverAlerta = onResolverAlerta
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Alertas y Desviaciones",
                            modifier = Modifier.graphicsLayer {
                                scaleX = escalaTitulo
                                scaleY = escalaTitulo
                            },
                            style = MaterialTheme.typography.headlineSmall
                        )
                        IconButton(onClick = viewModel::cargarAlertas, enabled = !uiState.cargando) {
                            Icon(Icons.Default.Refresh, contentDescription = "Actualizar alertas")
                        }
                    }
                    uiState.mensajeEstado?.let { mensaje ->
                        Text(
                            text = mensaje,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Panel de supervisión rápida de anomalías sanitarias en bebederos. Filtre por eventos críticos para priorizar:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    FilterChip(
                        selected = uiState.soloCriticas,
                        onClick = viewModel::toggleFiltroCriticas,
                        label = { Text("Mostrar únicamente críticas (<2.00 o >6.00 ppm)") }
                    )
                }
                Column(
                    modifier = Modifier.weight(1.5f)
                ) {
                    ListaTarjetasAlertas(
                        alertas = alertasFiltradas,
                        onResolverAlerta = onResolverAlerta
                    )
                }
            }
        }
    }
}

@Composable
private fun ListaTarjetasAlertas(
    alertas: List<Alerta>,
    onResolverAlerta: (Alerta) -> Unit
) {
    if (alertas.isEmpty()) {
        Text(
            text = "No hay desviaciones activas en los bebederos.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 24.dp)
        )
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(alertas, key = { it.id }) { alerta ->
                val colorFondo by animateColorAsState(
                    targetValue = if (alerta.nivelGravedad == CloroEstado.CRITICO) {
                        Color(0xFFF8D7DA)
                    } else {
                        Color(0xFFFFF3CD)
                    },
                    label = "colorTarjetaAlerta"
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colorFondo)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${alerta.granja} - ${alerta.galpon}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                        }
                        Text(text = "Punto: ${alerta.puntoId} (${alerta.id})")
                        Text(text = "Desviación: ${alerta.tipoDesviacion.descripcion}")
                        Text(
                            text = "Nivel detectado: ${String.format(Locale.US, "%.2f", alerta.nivelPpm)} ppm",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(text = "Hora: ${alerta.fechaHora}")
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onResolverAlerta(alerta) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Aplicar Corrección")
                        }
                    }
                }
            }
        }
    }
}