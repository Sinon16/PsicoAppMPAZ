package com.example.psicoappmpaz.ui.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.psicoappmpaz.data.models.CrearAplicacionRequest
import com.example.psicoappmpaz.data.models.IdRef
import com.example.psicoappmpaz.model.Cuestionario
import com.example.psicoappmpaz.model.Estudiante
import com.example.psicoappmpaz.network.RetrofitClient
import kotlinx.coroutines.launch

class CrearAplicacionViewModel : ViewModel() {

    // Estados de red y UI
    var cargando by mutableStateOf(false)
    var cargandoEstudiantes by mutableStateOf(false)
    var mensajeError by mutableStateOf<String?>(null)
    var creacionExitosa by mutableStateOf(false)

    // Cursos dinámicos desde el backend
    var cursosDisponibles by mutableStateOf<List<String>>(emptyList())
    var cursoSeleccionado by mutableStateOf("")

    // Formulario de creación
    var estudiantesDelCurso by mutableStateOf<List<Estudiante>>(emptyList())
    var estudianteSeleccionado by mutableStateOf<Estudiante?>(null)
    var codigoTemporal by mutableStateOf("EST-${(100..999).random()}")
    var diasVigencia by mutableIntStateOf(1)

    // Catálogo de cuestionarios
    var cuestionarios by mutableStateOf<List<Cuestionario>>(emptyList())
    var cuestionarioSeleccionado by mutableStateOf<Cuestionario?>(null)

    fun cargarDatosIniciales() {
        cargarCuestionarios()
        cargarCursos()
    }

    fun cargarCursos() {
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        viewModelScope.launch {
            try {
                val res = RetrofitClient.apiService.getCursos(token)
                if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                    cursosDisponibles = res.body()!!.map { it.nombre }
                    cargarEstudiantesPorCurso(cursosDisponibles.first())
                } else {
                    mensajeError = "No se pudieron cargar los cursos (${res.code()})"
                }
            } catch (e: Exception) {
                mensajeError = "Error de red al cargar cursos: ${e.localizedMessage}"
            }
        }
    }

    fun cargarCuestionarios() {
        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        viewModelScope.launch {
            try {
                val res = RetrofitClient.apiService.getCuestionarios(token)
                if (res.isSuccessful && !res.body().isNullOrEmpty()) {
                    cuestionarios = res.body()!!
                    cuestionarioSeleccionado = cuestionarios.first()
                }
            } catch (e: Exception) {
                mensajeError = "Error al cargar evaluaciones de la base de datos"
            }
        }
    }

    fun cargarEstudiantesPorCurso(curso: String) {
        cursoSeleccionado = curso
        estudianteSeleccionado = null
        estudiantesDelCurso = emptyList()

        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        cargandoEstudiantes = true
        mensajeError = null

        viewModelScope.launch {
            try {
                val res = RetrofitClient.apiService.getEstudiantesPorCurso(token, curso)
                if (res.isSuccessful && res.body() != null) {
                    estudiantesDelCurso = res.body()!!
                    estudianteSeleccionado = estudiantesDelCurso.firstOrNull()
                } else {
                    mensajeError = "Error al cargar estudiantes de $curso (${res.code()})"
                }
            } catch (e: Exception) {
                mensajeError = "Error de red al cargar estudiantes: ${e.localizedMessage}"
            } finally {
                cargandoEstudiantes = false
            }
        }
    }

    fun crearAplicacion(idUsuarioResponsable: Long = RetrofitClient.currentUserId) {
        val est = estudianteSeleccionado
        val cuest = cuestionarioSeleccionado

        if (est == null || cuest == null || codigoTemporal.isBlank()) {
            mensajeError = "Selecciona un estudiante, una evaluación y un código."
            return
        }

        val token = RetrofitClient.getBearerToken()
        if (token == "Bearer ") return

        cargando = true
        mensajeError = null

        viewModelScope.launch {
            try {
                val appReq = CrearAplicacionRequest(
                    codigoTemporal = codigoTemporal.trim(),
                    estado = "PENDIENTE",
                    estudiante = IdRef(est.id),
                    cuestionario = IdRef(cuest.id),
                    usuarioResponsable = IdRef(idUsuarioResponsable)
                )

                val responseApp = RetrofitClient.apiService.crearAplicacion(token, appReq)

                if (responseApp.isSuccessful) {
                    creacionExitosa = true
                } else {
                    mensajeError = "Error al asignar la evaluación (${responseApp.code()})"
                }
            } catch (e: Exception) {
                mensajeError = "Error de red: ${e.localizedMessage}"
            } finally {
                cargando = false
            }
        }
    }
}