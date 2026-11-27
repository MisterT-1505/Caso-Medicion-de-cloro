package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.remote.dto.ClimaRespuestaDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API pública de Open-Meteo (no requiere clave).
 * https://open-meteo.com/en/docs
 */
interface ClimaApi {

    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String =
            "temperature_2m,relative_humidity_2m,precipitation",
        @Query("timezone") zonaHoraria: String = "America/Santiago"
    ): ClimaRespuestaDto
}
