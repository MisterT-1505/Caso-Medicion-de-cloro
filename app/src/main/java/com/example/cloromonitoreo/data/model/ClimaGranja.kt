package com.example.cloromonitoreo.data.model

/** Clima actual de la comuna donde está la granja, obtenido de Open-Meteo. */
data class ClimaGranja(
    val granja: String,
    val temperaturaC: Double,
    val humedadPct: Double,
    val precipitacionMm: Double,
    val actualizado: String
)
