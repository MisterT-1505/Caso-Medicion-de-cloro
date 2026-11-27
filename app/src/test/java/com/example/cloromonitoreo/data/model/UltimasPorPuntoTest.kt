package com.example.cloromonitoreo.data.model

import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class UltimasPorPuntoTest {

    private fun medicion(puntoId: String, fechaHora: String, ppm: Double) = MedicionEntity(
        id = 0,
        puntoId = puntoId,
        granja = "Granja Melipilla",
        galpon = "Galpón 1",
        nivelCloroPpm = ppm,
        estado = calcularEstadoCloro(ppm).etiqueta,
        fechaHora = fechaHora
    )

    @Test
    fun `devuelve solo la medicion mas reciente de cada punto`() {
        val historial = listOf(
            medicion("G1-P1", "2026-11-26 10:00", 3.50),
            medicion("G1-P1", "2026-11-26 12:30", 4.10),
            medicion("G1-P1", "2026-11-26 11:15", 2.50),
            medicion("G1-P2", "2026-11-26 09:00", 1.80)
        )

        val ultimas = historial.ultimasPorPunto()

        assertEquals(2, ultimas.size)
        assertEquals(4.10, ultimas.first { it.puntoId == "G1-P1" }.nivelCloroPpm, 0.001)
        assertEquals(1.80, ultimas.first { it.puntoId == "G1-P2" }.nivelCloroPpm, 0.001)
    }

    @Test
    fun `ordena el resultado por punto`() {
        val historial = listOf(
            medicion("G2-P2", "2026-11-26 10:00", 3.00),
            medicion("G1-P1", "2026-11-26 10:05", 3.10)
        )

        val ultimas = historial.ultimasPorPunto()

        assertEquals(listOf("G1-P1", "G2-P2"), ultimas.map { it.puntoId })
    }

    @Test
    fun `lista vacia devuelve lista vacia`() {
        assertEquals(emptyList<MedicionEntity>(), emptyList<MedicionEntity>().ultimasPorPunto())
    }
}
