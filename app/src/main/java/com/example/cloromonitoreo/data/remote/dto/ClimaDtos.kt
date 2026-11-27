package com.example.cloromonitoreo.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ClimaRespuestaDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String? = null,
    val current: ClimaActualDto? = null
)

data class ClimaActualDto(
    val time: String = "",
    @SerializedName("temperature_2m")
    val temperatura: Double = 0.0,
    @SerializedName("relative_humidity_2m")
    val humedad: Double = 0.0,
    val precipitation: Double = 0.0
)
