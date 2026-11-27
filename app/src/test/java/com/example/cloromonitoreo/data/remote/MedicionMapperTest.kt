package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.remote.dto.MedicionDto
import org.junit.Assert.assertEquals
import org.junit.Test

class MedicionMapperTest {

    private fun dto(fechaHora: String) = MedicionDto(
        id = 7,
        puntoId = "G1-P1",
        granja = "Granja Melipilla",
        galpon = "Galpón 1",
        nivelCloroPpm = 3.75,
        estado = "Normal",
        fechaHora = fechaHora
    )

    @Test
    fun `convierte la fecha ISO al formato de la app`() {
        val entidad = dto("2026-11-26T10:15:00").toEntity()

        assertEquals("2026-11-26 10:15", entidad.fechaHora)
        assertEquals(0, entidad.id)
        assertEquals("G1-P1", entidad.puntoId)
        assertEquals("Granja Melipilla", entidad.granja)
        assertEquals(3.75, entidad.nivelCloroPpm, 0.001)
        assertEquals("Normal", entidad.estado)
    }

    @Test
    fun `si la fecha viene en otro formato la deja tal cual`() {
        val entidad = dto("26-11-2026 10:15").toEntity()

        assertEquals("26-11-2026 10:15", entidad.fechaHora)
    }
}
