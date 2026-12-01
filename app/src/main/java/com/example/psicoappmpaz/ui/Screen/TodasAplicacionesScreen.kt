package com.example.psicoappmpaz.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.psicoappmpaz.ui.components.AppBottomBar
import com.example.psicoappmpaz.ui.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodasAplicacionesScreen(
    rolUsuario: String,
    nombreUsuario: String,
    onVerDetalle: (Int) -> Unit,
    onIrInicio: () -> Unit,
    onIrEvaluaciones: () -> Unit,
    onIrPerfil: () -> Unit,
    onIrAsistencia: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val esProfesor = rolUsuario.equals("PROFESOR", ignoreCase = true)
    val filtros = listOf("TODAS", "PENDIENTE", "COMPLETADA", "REVISADA")
    var filtroSeleccionado by remember { mutableStateOf("TODAS") }

    LaunchedEffect(Unit) {
        viewModel.cargarAplicaciones()
    }

    val listaFiltrada = remember(viewModel.aplicaciones, filtroSeleccionado) {
        val ordenadas = viewModel.aplicaciones.reversed()
        if (filtroSeleccionado == "TODAS") ordenadas
        else ordenadas.filter { it.estado.equals(filtroSeleccionado, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (esProfesor) "Interpretación de Resultados" else "Resultados",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.cargarAplicaciones() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            AppBottomBar(
                itemSeleccionado = if (esProfesor) -1 else 2,
                rolUsuario = rolUsuario,
                nombreUsuario = nombreUsuario,
                onNavegarInicio = onIrInicio,
                onNavegarEvaluaciones = onIrEvaluaciones,
                onNavegarTodasAplicacionesScreen = {
                    if (esProfesor) onIrAsistencia()
                },
                onNavegarPerfil = onIrPerfil
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtros) { filtro ->
                    FilterChip(
                        selected = filtroSeleccionado == filtro,
                        onClick = { filtroSeleccionado = filtro },
                        label = { Text(filtro.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            when {
                viewModel.cargando && viewModel.aplicaciones.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                listaFiltrada.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = viewModel.mensajeError ?: "No hay evaluaciones en esta categoría.",
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(listaFiltrada) { app ->
                            val tituloTest = app.cuestionario?.titulo ?: "Evaluación #${app.id}"
                            val estudiante = app.estudiante?.nombre ?: "Sin asignar"
                            val fecha = app.fechaFinalizacion?.take(10) ?: app.fechaInicio?.take(10) ?: "Reciente"

                            ElevatedCard(
                                onClick = { onVerDetalle(app.id.toInt()) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (esProfesor) tituloTest else "$tituloTest (${app.codigoTemporal})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "$estudiante • $fecha",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                        AssistChip(
                                            onClick = { onVerDetalle(app.id.toInt()) },
                                            label = { Text(app.estado.uppercase()) }
                                        )
                                    }

                                    // Vista diferenciada en tarjeta según rol
                                    if (esProfesor) {
                                        val textoInterp = app.interpretacionPuntaje?.takeIf { it.isNotBlank() }
                                            ?: app.observacionesPsicologo?.takeIf { it.isNotBlank() }
                                            ?: "Sin interpretación registrada todavía"
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Interpretación: $textoInterp",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 2
                                        )
                                    } else if (app.puntajeTotal != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Puntaje total: ${app.puntajeTotal} pts",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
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