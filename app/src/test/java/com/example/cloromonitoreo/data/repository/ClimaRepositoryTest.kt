package com.example.cloromonitoreo.data.repository

import com.example.cloromonitoreo.data.remote.dto.ClimaActualDto
import com.example.cloromonitoreo.data.remote.dto.ClimaRespuestaDto
import com.example.cloromonitoreo.fakes.FakeClimaApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ClimaRepositoryTest {

    private val api = FakeClimaApi()
    private val repository = ClimaRepository(api)

    @Test
    fun obtenerClima_usaLasCoordenadasDeLaGranjaYDevuelveElClima() = runTest {
        api.respuesta = ClimaRespuestaDto(
            current = ClimaActualDto(
                time = "2026-12-14T10:00",
                temperatura = 21.5,
                humedad = 60.0,
                precipitation = 0.0
            )
        )

        val clima = repository.obtenerClima("Granja Paine")

        assertEquals(-33.81, api.ultimaLatitud!!, 0.0001)
        assertEquals(-70.74, api.ultimaLongitud!!, 0.0001)
        assertEquals("Granja Paine", clima.granja)
        assertEquals(21.5, clima.temperaturaC, 0.0001)
        assertEquals(60.0, clima.humedadPct, 0.0001)
        assertEquals(0.0, clima.precipitacionMm, 0.0001)
        assertEquals("2026-12-14T10:00", clima.actualizado)
    }

    @Test
    fun obtenerClima_sinDatosActuales_lanzaUnErrorClaro() = runTest {
        api.respuesta = ClimaRespuestaDto(current = null)

        try {
            repository.obtenerClima("Granja Melipilla")
            throw AssertionError("Se esperaba IllegalStateException")
        } catch (e: IllegalStateException) {
            assertEquals("Open-Meteo no entregó datos actuales", e.message)
        }
    }

    @Test
    fun coordenadas_granjaDesconocida_usaSantiagoComoRespaldo() {
        assertEquals(-33.45 to -70.66, ClimaRepository.coordenadas("Granja Nueva"))
    }

    @Test
    fun coordenadas_ignoraMayusculasYMinusculas() {
        assertEquals(-33.69 to -71.21, ClimaRepository.coordenadas("GRANJA MELIPILLA"))
        assertEquals(-33.66 to -70.93, ClimaRepository.coordenadas("granja talagante"))
    }
}
