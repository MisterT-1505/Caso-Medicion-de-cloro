package com.example.cloromonitoreo.data.remote.dto

data class GranjaDto(
    val id: String,
    val nombre: String,
    val ubicacion: String,
    val totalGalpones: Int
)

data class PuntoDto(
    val id: String,
    val granja: String,
    val galpon: String,
    val ubicacion: String,
    val nivelCloroPpm: Double,
    val estado: String,
    val ultimaActualizacion: String
)

data class MedicionDto(
    val id: Long,
    val puntoId: String,
    val granja: String,
    val galpon: String,
    val nivelCloroPpm: Double,
    val estado: String,
    val fechaHora: String
)

data class MedicionRequestDto(
    val puntoId: String,
    val granja: String? = null,
    val galpon: String? = null,
    val nivelCloroPpm: Double,
    val fechaHora: String? = null
)
