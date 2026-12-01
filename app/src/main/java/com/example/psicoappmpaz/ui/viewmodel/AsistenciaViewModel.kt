package com.example.psicoappmpaz.ui.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.psicoappmpaz.data.models.AsistenciaRequest
import com.example.psicoappmpaz.data.models.IdRef
import com.example.psicoappmpaz.model.Aplicacion
import com.example.psicoappmpaz.model.Estudiante
import com.example.psicoappmpaz.network.RetrofitClient
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AsistenciaViewModel : ViewModel() {

    var cursosDisponibles by mutableStateOf<List<String>>(emptyList())
    var cursoSeleccionado by mutableStateOf("")
    var fechaSeleccionada by mutableStateOf(
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    )
    var textoBusqueda by mutableStateOf("")

    var estudiantes by mutableStateOf<List<Estudiante>>(emptyList())
    var aplicaciones by mutableStateOf<List<Aplicacion>>(emptyList())
    var asistenciaMap = mutableStateMapOf<Long, Boolean>()
    var tieneRegistroGuardado by mutableStateOf(false)

    var cargando by mutableStateOf(false)
    var guardando by mutableStateOf(false)
    var mensajeError by mutableStateOf<String?>(null)
    var mensajeExito by mutableStateOf<String?>(null)

    // Lista filtrada por el buscador dentro del curso actual
    val estudiantesFiltrados: List<Estudiante>
        get() {
            val query = textoBusqueda.trim()
            return if (query.isBlank()) {
                estudiantes
            } else {
                estudiantes.filter { it.nombre.contains(query, ignoreCase = true) }
            }
        }

    fun cargarCursosIniciales() {
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        cargando = true
        mensajeError = null

        viewModelScope.launch {
            try {
                val res = RetrofitClient.apiService.getCursos(token)
                if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                    cursosDisponibles = res.body()!!.map { it.nombre }
                    val cursoInicial = cursoSeleccionado.ifBlank { cursosDisponibles.first() }
                    cargarEstudiantesPorCurso(cursoInicial)
                } else {
                    mensajeError = "No se pudieron cargar los cursos (${res.code()})"
                    cargando = false
                }
            } catch (e: Exception) {
                mensajeError = "Error de conexión al cargar cursos: ${e.localizedMessage}"
                cargando = false
            }
        }
    }

    fun cambiarFecha(nuevaFecha: String) {
        fechaSeleccionada = nuevaFecha
        if (cursoSeleccionado.isNotBlank()) {
            cargarEstudiantesPorCurso(cursoSeleccionado)
        }
    }

    fun cargarEstudiantesPorCurso(curso: String) {
        cursoSeleccionado = curso
        textoBusqueda = ""
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        cargando = true
        mensajeError = null
        mensajeExito = null
        tieneRegistroGuardado = false

        viewModelScope.launch {
            try {
                // 1. Traer estudiantes del curso
                val response = RetrofitClient.apiService.getEstudiantesPorCurso(token, curso)
                if (response.isSuccessful && response.body() != null) {
                    val lista = response.body()!!
                    estudiantes = lista
                    asistenciaMap.clear()
                    // Por defecto presentes si aún no hay registro guardado ese día
                    lista.forEach { est ->
                        asistenciaMap[est.id] = true
                    }

                    // 2. Consultar si ya existe asistencia guardada para esa fecha y curso
                    val resAsis = RetrofitClient.apiService.getAsistencias(
                        token = token,
                        fecha = fechaSeleccionada,
                        curso = curso
                    )
                    if (resAsis.isSuccessful && !resAsis.body().isNullOrEmpty()) {
                        tieneRegistroGuardado = true
                        // Si hubiese duplicados en BD, prevalece el último guardado
                        resAsis.body()!!.forEach { reg ->
                            reg.estudiante?.id?.let { idEst ->
                                if (asistenciaMap.containsKey(idEst)) {
                                    asistenciaMap[idEst] = reg.presente
                                }
                            }
                        }
                    }
                } else {
                    mensajeError = "Error al cargar el curso (${response.code()})"
                }

                // 3. Cargar aplicaciones para el diálogo "Ver detalles"
                val resApps = RetrofitClient.apiService.getAplicaciones(token)
                if (resApps.isSuccessful && resApps.body() != null) {
                    aplicaciones = resApps.body()!!
                }
            } catch (e: Exception) {
                mensajeError = "Error de conexión: ${e.localizedMessage}"
            } finally {
                cargando = false
            }
        }
    }

    fun obtenerUltimaAplicacion(estudianteId: Long): Aplicacion? {
        return aplicaciones.lastOrNull { it.estudiante?.id == estudianteId }
    }

    fun guardarAsistencia(idRegistrador: Long = RetrofitClient.currentUserId) {
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer " || estudiantes.isEmpty()) return

        guardando = true
        mensajeError = null
        mensajeExito = null

        viewModelScope.launch {
            try {
                val listaAsistencias = estudiantes.map { est ->
                    val presente = asistenciaMap[est.id] ?: false
                    AsistenciaRequest(
                        fecha = fechaSeleccionada,
                        presente = presente,
                        estudiante = IdRef(est.id),
                        registradoPor = IdRef(idRegistrador)
                    )
                }

                val response = RetrofitClient.apiService.registrarAsistencias(token, listaAsistencias)

                if (response.isSuccessful) {
                    tieneRegistroGuardado = true
                    mensajeExito = "Asistencia de $cursoSeleccionado guardada ($fechaSeleccionada)"
                } else {
                    mensajeError = "Error al guardar asistencia (${response.code()})"
                }
            } catch (e: Exception) {
                mensajeError = "Error al guardar asistencia: ${e.localizedMessage}"
            } finally {
                guardando = false
            }
        }
    }
}