package com.example.psicoappmpaz.model

data class Asistencia(
    val id: Long = 0L,
    val fecha: String, // Formato "YYYY-MM-DD"
    val presente: Boolean = true,
    val estado: String = "PENDIENTE", // "PENDIENTE" o "ASISTIDO"
    val fechaInicio: String? = null,
    val fechaTermino: String? = null,
    val estudiante: Estudiante? = null,
    val registradoPor: Usuario? = null
)