package com.example.psicoappmpaz.model

data class Estudiante(
    val id: Long = 0L,
    val nombre: String,
    val curso: CursoEstudiante? = null,
    val esTemporal: Boolean = false
)