package com.example.psicoappmpaz.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.psicoappmpaz.data.models.CrearCuestionarioRequest
import com.example.psicoappmpaz.data.models.CrearPreguntaRequest
import com.example.psicoappmpaz.model.Cuestionario
import com.example.psicoappmpaz.network.RetrofitClient
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerEvaluacionesScreen(
    idCuestionario: Long,
    rolUsuario: String = "PSICOLOGO",
    onVolver: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val esPsicologo = rolUsuario.uppercase() == "PSICOLOGO"

    var cuestionario by remember { mutableStateOf<Cuestionario?>(null) }
    var cargando by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var eliminando by remember { mutableStateOf(false) }
    var modoEdicion by remember { mutableStateOf(false) }
    var mostrarDialogoEliminar by remember { mutableStateOf(false) }

    var mensajeError by remember { mutableStateOf<String?>(null) }
    var mensajeExito by remember { mutableStateOf<String?>(null) }

    // Campos editables del cuestionario
    var tituloEdit by remember { mutableStateOf("") }
    var descripcionEdit by remember { mutableStateOf("") }
    var rangoEdadEdit by remember { mutableStateOf("") }
    var tiempoMinutosEdit by remember { mutableStateOf("") }
    var instruccionesProfesorEdit by remember { mutableStateOf("") }
    var especificacionesPsicologoEdit by remember { mutableStateOf("") }
    val preguntasEdit = remember { mutableStateListOf<String>() }

    fun cargarCuestionario() {
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") {
            mensajeError = "Sesión no válida. Vuelve a iniciar sesión."
            return
        }
        if (idCuestionario <= 0L) {
            mensajeError = "ID de cuestionario inválido."
            return
        }

        scope.launch {
            cargando = true
            mensajeError = null
            try {
                val res = RetrofitClient.apiService.getCuestionarioPorId(token, idCuestionario)
                if (res.isSuccessful && res.body() != null) {
                    val data = res.body()!!
                    val minutos = data.tiempoEstimadoMinutos ?: 0
                    cuestionario = data
                    tituloEdit = data.titulo.orEmpty()
                    descripcionEdit = data.descripcion.orEmpty()
                    rangoEdadEdit = data.rangoEdad.orEmpty()
                    tiempoMinutosEdit = if (minutos > 0) minutos.toString() else "15"
                    instruccionesProfesorEdit = data.instruccionesProfesor.orEmpty()
                    especificacionesPsicologoEdit = data.especificacionesTecnicasPsicologo.orEmpty()
                    preguntasEdit.clear()
                    preguntasEdit.addAll(
                        data.preguntas
                            .sortedBy { it.orden }
                            .map { it.enunciado.orEmpty() }
                    )
                } else {
                    mensajeError = "Error al cargar el cuestionario (${res.code()})"
                }
            } catch (e: Exception) {
                mensajeError = "Error de conexión: ${e.localizedMessage ?: "Error inesperado"}"
            } finally {
                cargando = false
            }
        }
    }

    fun guardarCambios() {
        val actual = cuestionario ?: return
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        val preguntasLimpias = preguntasEdit
            .mapIndexedNotNull { idx, texto ->
                val limpio = texto.trim()
                if (limpio.isNotEmpty()) CrearPreguntaRequest(enunciado = limpio, orden = idx + 1)
                else null
            }

        if (tituloEdit.isBlank() || preguntasLimpias.isEmpty()) {
            mensajeError = "El título y al menos una pregunta son obligatorios."
            return
        }

        val minutosActuales = actual.tiempoEstimadoMinutos ?: 0
        val edadActual = actual.rangoEdad.orEmpty()

        scope.launch {
            guardando = true
            mensajeError = null
            mensajeExito = null
            try {
                val request = CrearCuestionarioRequest(
                    titulo = tituloEdit.trim(),
                    descripcion = descripcionEdit.trim(),
                    instruccionesProfesor = instruccionesProfesorEdit.trim().ifBlank { null },
                    especificacionesTecnicasPsicologo = especificacionesPsicologoEdit.trim().ifBlank { null },
                    rangoEdad = rangoEdadEdit.trim().ifBlank { edadActual.ifBlank { "6 - 14 años" } },
                    tiempoEstimadoMinutos = tiempoMinutosEdit.toIntOrNull()
                        ?: minutosActuales.takeIf { it > 0 }
                        ?: 15,
                    preguntas = preguntasLimpias
                )
                val res = RetrofitClient.apiService.actualizarCuestionario(token, actual.id, request)
                if (res.isSuccessful && res.body() != null) {
                    cuestionario = res.body()
                    modoEdicion = false
                    mensajeExito = "Cuestionario actualizado correctamente."
                    cargarCuestionario()
                } else {
                    mensajeError = "Error al actualizar cuestionario (${res.code()})"
                }
            } catch (e: Exception) {
                mensajeError = "Error de red al guardar: ${e.localizedMessage ?: "Error inesperado"}"
            } finally {
                guardando = false
            }
        }
    }

    fun eliminarCuestionario() {
        val actual = cuestionario ?: return
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        scope.launch {
            eliminando = true
            mensajeError = null
            try {
                val res = RetrofitClient.apiService.eliminarCuestionario(token, actual.id)
                if (res.isSuccessful) {
                    mostrarDialogoEliminar = false
                    onVolver()
                } else {
                    mensajeError = "No se pudo eliminar (${res.code()}). Verifica si tiene evaluaciones asignadas o tus permisos."
                    mostrarDialogoEliminar = false
                }
            } catch (e: Exception) {
                mensajeError = "Error de red al eliminar: ${e.localizedMessage ?: "Error inesperado"}"
                mostrarDialogoEliminar = false
            } finally {
                eliminando = false
            }
        }
    }

    LaunchedEffect(idCuestionario) {
        cargarCuestionario()
    }

    if (mostrarDialogoEliminar) {
        AlertDialog(
            onDismissRequest = { if (!eliminando) mostrarDialogoEliminar = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Eliminar cuestionario", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "¿Estás seguro de que deseas eliminar '${cuestionario?.titulo.orEmpty().ifBlank { "este cuestionario" }}'? Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                Button(
                    onClick = { eliminarCuestionario() },
                    enabled = !eliminando,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    if (eliminando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("Eliminar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarDialogoEliminar = false },
                    enabled = !eliminando
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (modoEdicion) "Editar Cuestionario" else "Detalle de Cuestionario",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (modoEdicion) {
                                modoEdicion = false
                                cargarCuestionario()
                            } else {
                                onVolver()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (esPsicologo && cuestionario != null && !modoEdicion) {
                        IconButton(onClick = {
                            mensajeExito = null
                            mensajeError = null
                            modoEdicion = true
                        }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar cuestionario",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = { mostrarDialogoEliminar = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar cuestionario",
                                tint = Color.White
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                cargando && cuestionario == null -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                cuestionario == null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = mensajeError ?: "No se encontró el cuestionario #$idCuestionario.",
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { cargarCuestionario() }) {
                            Text("Reintentar")
                        }
                    }
                }

                else -> {
                    val actual = cuestionario!!
                    val descripcionActual = actual.descripcion.orEmpty()
                    val rangoEdadActual = actual.rangoEdad.orEmpty()
                    val minutosActuales = actual.tiempoEstimadoMinutos ?: 0
                    val instruccionesActuales = actual.instruccionesProfesor.orEmpty()
                    val especificacionesActuales = actual.especificacionesTecnicasPsicologo.orEmpty()

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (mensajeExito != null) {
                            item {
                                Surface(
                                    color = Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF2E7D32)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = mensajeExito!!,
                                            color = Color(0xFF2E7D32),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        if (mensajeError != null) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = mensajeError!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (modoEdicion) {
                                        OutlinedTextField(
                                            value = tituloEdit,
                                            onValueChange = { tituloEdit = it },
                                            label = { Text("Título del cuestionario") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = descripcionEdit,
                                            onValueChange = { descripcionEdit = it },
                                            label = { Text("Descripción") },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = rangoEdadEdit,
                                                onValueChange = { rangoEdadEdit = it },
                                                label = { Text("Rango edad") },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                            OutlinedTextField(
                                                value = tiempoMinutosEdit,
                                                onValueChange = { tiempoMinutosEdit = it },
                                                label = { Text("Minutos") },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true
                                            )
                                        }
                                        OutlinedTextField(
                                            value = instruccionesProfesorEdit,
                                            onValueChange = { instruccionesProfesorEdit = it },
                                            label = { Text("Instrucciones para el profesor") },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2
                                        )
                                        OutlinedTextField(
                                            value = especificacionesPsicologoEdit,
                                            onValueChange = { especificacionesPsicologoEdit = it },
                                            label = { Text("Especificaciones técnicas (psicólogo)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2
                                        )
                                    } else {
                                        Text(
                                            text = actual.titulo.orEmpty(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (descripcionActual.isNotBlank()) {
                                            Text(
                                                text = descripcionActual,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        HorizontalDivider()
                                        Text(
                                            text = "Rango de edad: ${rangoEdadActual.ifBlank { "No especificado" }} • Duración: ${if (minutosActuales > 0) "$minutosActuales min" else "No especificada"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                        if (instruccionesActuales.isNotBlank()) {
                                            Text(
                                                text = "Instrucciones docente: $instruccionesActuales",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (esPsicologo && especificacionesActuales.isNotBlank()) {
                                            Text(
                                                text = "Especificaciones técnicas: $especificacionesActuales",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Preguntas (${if (modoEdicion) preguntasEdit.size else actual.preguntas.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (modoEdicion) {
                                    OutlinedButton(onClick = { preguntasEdit.add("") }) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Agregar")
                                    }
                                }
                            }
                        }

                        if (modoEdicion) {
                            itemsIndexed(preguntasEdit) { index, enunciado ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = enunciado,
                                            onValueChange = { preguntasEdit[index] = it },
                                            label = { Text("Pregunta ${index + 1}") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (preguntasEdit.size > 1) {
                                            IconButton(onClick = { preguntasEdit.removeAt(index) }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Quitar pregunta",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Button(
                                    onClick = { guardarCambios() },
                                    enabled = !guardando,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    if (guardando) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Guardando cambios...")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Guardar cambios")
                                    }
                                }
                            }
                        } else {
                            val preguntasOrdenadas = actual.preguntas.sortedBy { it.orden }
                            itemsIndexed(preguntasOrdenadas) { index, preg ->
                                val num = if (preg.orden > 0) preg.orden else (index + 1)
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "$num. ${preg.enunciado.orEmpty()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp)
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