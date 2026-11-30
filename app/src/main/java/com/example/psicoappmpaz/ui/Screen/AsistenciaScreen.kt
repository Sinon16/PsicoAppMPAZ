package com.example.psicoappmpaz.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.psicoappmpaz.model.Estudiante
import com.example.psicoappmpaz.ui.components.AppBottomBar
import com.example.psicoappmpaz.ui.viewmodel.AsistenciaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaScreen(
    rolUsuario: String = "Defecto",
    nombreUsuario: String = "",
    viewModel: AsistenciaViewModel = viewModel(),
    onIrInicio: () -> Unit = {},
    onIrEvaluaciones: () -> Unit = {},
    onIrPerfil: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    var menuCursoAbierto by remember { mutableStateOf(false) }
    var estudianteDetalle by remember { mutableStateOf<Estudiante?>(null) }

    LaunchedEffect(Unit) {
        viewModel.cargarCursosIniciales()
    }

    // Diálogo de detalles del estudiante con fecha de inicio y término del test
    estudianteDetalle?.let { est ->
        val app = viewModel.obtenerUltimaAplicacion(est.id)
        val presente = viewModel.asistenciaMap[est.id] ?: false

        AlertDialog(
            onDismissRequest = { estudianteDetalle = null },
            title = { Text(est.nombre, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Curso: ${viewModel.cursoSeleccionado}")
                    Text("Asistencia hoy: ${if (presente) "Presente" else "Ausente"}")
                    HorizontalDivider()
                    if (app != null) {
                        Text(
                            text = "Evaluación: ${app.cuestionario?.titulo ?: "Asignada"}",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Código: ${app.codigoTemporal}")
                        Text("Estado: ${app.estado}")
                        Text("Fecha de inicio: ${app.fechaInicio ?: "Aún no iniciada"}")
                        Text("Fecha de finalización: ${app.fechaFinalizacion ?: "Pendiente de finalizar"}")
                        if (app.puntajeTotal != null) {
                            Text("Puntaje obtenido: ${app.puntajeTotal}")
                        }
                    } else {
                        Text(
                            text = "Este estudiante aún no tiene evaluaciones registradas.",
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { estudianteDetalle = null }) {
                    Text("Cerrar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Registro de Asistencia",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Escuela Escritora Marcela Paz",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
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
                itemSeleccionado = 2,
                rolUsuario = rolUsuario,
                nombreUsuario = nombreUsuario,
                onNavegarInicio = onIrInicio,
                onNavegarEvaluaciones = onIrEvaluaciones,
                onNavegarAsistencia = { /* Ya está aquí */ },
                onNavegarPerfil = onIrPerfil
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Selector de Curso
            ExposedDropdownMenuBox(
                expanded = menuCursoAbierto,
                onExpandedChange = { menuCursoAbierto = !menuCursoAbierto }
            ) {
                OutlinedTextField(
                    value = viewModel.cursoSeleccionado.ifEmpty { "Cargando cursos..." },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Seleccionar Curso") },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCursoAbierto) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = menuCursoAbierto,
                    onDismissRequest = { menuCursoAbierto = false }
                ) {
                    viewModel.cursosDisponibles.forEach { curso ->
                        DropdownMenuItem(
                            text = { Text(curso) },
                            onClick = {
                                menuCursoAbierto = false
                                viewModel.cargarEstudiantesPorCurso(curso)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Resumen de presentes
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Presentes: ${viewModel.asistenciaMap.values.count { it }} de ${viewModel.estudiantes.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = viewModel.cursoSeleccionado,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            viewModel.mensajeError?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            viewModel.mensajeExito?.let { ok ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = ok, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (viewModel.cargando) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (viewModel.estudiantes.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No hay estudiantes registrados en ${viewModel.cursoSeleccionado}")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(viewModel.estudiantes, key = { it.id }) { estudiante ->
                        val presente = viewModel.asistenciaMap[estudiante.id] ?: false
                        ElevatedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.asistenciaMap[estudiante.id] = !presente }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = presente,
                                    onCheckedChange = { viewModel.asistenciaMap[estudiante.id] = it }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = estudiante.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (presente) "Estado: Presente" else "Estado: Ausente",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                TextButton(onClick = { estudianteDetalle = estudiante }) {
                                    Text("Ver detalles")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { viewModel.guardarAsistencia() },
                enabled = !viewModel.guardando && viewModel.estudiantes.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (viewModel.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = "Guardar Asistencia")
                }
            }
        }
    }
}