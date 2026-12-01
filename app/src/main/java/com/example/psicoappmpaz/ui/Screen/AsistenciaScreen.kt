package com.example.psicoappmpaz.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.psicoappmpaz.model.Estudiante
import com.example.psicoappmpaz.ui.viewmodel.AsistenciaViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaScreen(
    rolUsuario: String = "Defecto",
    nombreUsuario: String = "",
    viewModel: AsistenciaViewModel = viewModel(),
    onIrInicio: () -> Unit = {},
    onIrEvaluaciones: () -> Unit = {},
    onIrTodasAplicaciones: () -> Unit = {},
    onIrPerfil: () -> Unit = {},
    onVolver: () -> Unit = {}
) {
    var menuCursoAbierto by remember { mutableStateOf(false) }
    var mostrarSelectorFecha by remember { mutableStateOf(false) }
    var estudianteDetalle by remember { mutableStateOf<Estudiante?>(null) }

    LaunchedEffect(Unit) {
        viewModel.cargarCursosIniciales()
    }

    // Selector de fecha (DatePickerDialog)
    if (mostrarSelectorFecha) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { mostrarSelectorFecha = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            viewModel.cambiarFecha(sdf.format(Date(millis)))
                        }
                        mostrarSelectorFecha = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarSelectorFecha = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Diálogo de detalles del estudiante (sin puntaje)
    estudianteDetalle?.let { est ->
        val app = viewModel.obtenerUltimaAplicacion(est.id)
        val presente = viewModel.asistenciaMap[est.id] ?: false

        AlertDialog(
            onDismissRequest = { estudianteDetalle = null },
            title = { Text(est.nombre, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Curso: ${viewModel.cursoSeleccionado}")
                    Text("Fecha consultada: ${viewModel.fechaSeleccionada}")
                    Text("Asistencia: ${if (presente) "Presente" else "Ausente"}")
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
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver al inicio",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Fila de filtros: Curso + Fecha
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = menuCursoAbierto,
                    onExpandedChange = { menuCursoAbierto = !menuCursoAbierto },
                    modifier = Modifier.weight(1.3f)
                ) {
                    OutlinedTextField(
                        value = viewModel.cursoSeleccionado.ifEmpty { "Cargando..." },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Curso") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuCursoAbierto) },
                        singleLine = true,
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

                OutlinedTextField(
                    value = viewModel.fechaSeleccionada,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fecha") },
                    trailingIcon = {
                        IconButton(onClick = { mostrarSelectorFecha = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = "Cambiar fecha")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { mostrarSelectorFecha = true }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Buscador por alumno específico dentro del curso
            OutlinedTextField(
                value = viewModel.textoBusqueda,
                onValueChange = { viewModel.textoBusqueda = it },
                label = { Text("Buscar estudiante por nombre") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (viewModel.textoBusqueda.isNotEmpty()) {
                        IconButton(onClick = { viewModel.textoBusqueda = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Resumen de presentes y estado en BD
            val totalPresentes = viewModel.estudiantes.count { viewModel.asistenciaMap[it.id] == true }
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
                    Column {
                        Text(
                            text = "Presentes: $totalPresentes de ${viewModel.estudiantes.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (viewModel.tieneRegistroGuardado) {
                                "Asistencia cargada desde BD"
                            } else {
                                "Sin registro guardado en esta fecha"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = viewModel.cursoSeleccionado,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            viewModel.mensajeError?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            viewModel.mensajeExito?.let { ok ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = ok, color = Color(0xFF2E7D32), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(12.dp))

            val listaMostrar = viewModel.estudiantesFiltrados

            if (viewModel.cargando) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (viewModel.estudiantes.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No hay estudiantes registrados en ${viewModel.cursoSeleccionado}")
                }
            } else if (listaMostrar.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No se encontró ningún alumno con '${viewModel.textoBusqueda}'",
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(listaMostrar, key = { it.id }) { estudiante ->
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
                                        color = if (presente) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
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
                    Text(text = if (viewModel.tieneRegistroGuardado) "Actualizar Asistencia" else "Guardar Asistencia")
                }
            }
        }
    }
}