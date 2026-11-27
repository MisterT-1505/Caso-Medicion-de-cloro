package com.example.cloromonitoreo.data.repository

import com.example.cloromonitoreo.data.model.ClimaGranja
import com.example.cloromonitoreo.data.remote.ClimaApi

class ClimaRepository(
    private val climaApi: ClimaApi
) {

    suspend fun obtenerClima(granja: String): ClimaGranja {
        val (latitud, longitud) = coordenadas(granja)
        val respuesta = climaApi.obtenerClimaActual(latitud, longitud)
        val actual = respuesta.current
            ?: throw IllegalStateException("Open-Meteo no entregó datos actuales")

        return ClimaGranja(
            granja = granja,
            temperaturaC = actual.temperatura,
            humedadPct = actual.humedad,
            precipitacionMm = actual.precipitation,
            actualizado = actual.time
        )
    }

    companion object {
        /**
         * Coordenadas aproximadas de cada comuna. Se usa el nombre de la granja
         * porque es lo que maneja la app; si aparece otra, se usa Santiago.
         */
        fun coordenadas(granja: String): Pair<Double, Double> = when {
            granja.contains("melipilla", ignoreCase = true) -> -33.69 to -71.21
            granja.contains("paine", ignoreCase = true) -> -33.81 to -70.74
            granja.contains("talagante", ignoreCase = true) -> -33.66 to -70.93
            else -> -33.45 to -70.66
        }
    }
}
