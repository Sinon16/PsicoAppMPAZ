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

    var estudiantes by mutableStateOf<List<Estudiante>>(emptyList())
    var aplicaciones by mutableStateOf<List<Aplicacion>>(emptyList())
    var asistenciaMap = mutableStateMapOf<Long, Boolean>()

    var cargando by mutableStateOf(false)
    var guardando by mutableStateOf(false)
    var mensajeError by mutableStateOf<String?>(null)
    var mensajeExito by mutableStateOf<String?>(null)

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
                    cargarEstudiantesPorCurso(cursosDisponibles.first())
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

    fun cargarEstudiantesPorCurso(curso: String) {
        cursoSeleccionado = curso
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        cargando = true
        mensajeError = null
        mensajeExito = null

        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.getEstudiantesPorCurso(token, curso)
                if (response.isSuccessful && response.body() != null) {
                    val lista = response.body()!!
                    estudiantes = lista
                    asistenciaMap.clear()
                    lista.forEach { est ->
                        asistenciaMap[est.id] = true
                    }
                } else {
                    mensajeError = "Error al cargar el curso (${response.code()})"
                }

                // Cargar aplicaciones para mostrar fechaInicio y fechaFinalizacion en "Ver detalles"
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
        if (token == "Bearer " || asistenciaMap.isEmpty()) return

        guardando = true
        mensajeError = null
        mensajeExito = null

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val fechaHoy = sdf.format(Date())

        viewModelScope.launch {
            try {
                val listaAsistencias = asistenciaMap.map { (idEstudiante, presente) ->
                    AsistenciaRequest(
                        fecha = fechaHoy,
                        presente = presente,
                        estudiante = IdRef(idEstudiante),
                        registradoPor = IdRef(idRegistrador)
                    )
                }

                val response = RetrofitClient.apiService.registrarAsistencias(token, listaAsistencias)

                if (response.isSuccessful) {
                    mensajeExito = "Asistencia guardada correctamente"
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