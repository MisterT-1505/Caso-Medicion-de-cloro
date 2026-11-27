package com.example.cloromonitoreo.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ClimaCoordenadasTest {

    @Test
    fun `asigna coordenadas por comuna`() {
        assertEquals(-33.69 to -71.21, ClimaRepository.coordenadas("Granja Melipilla"))
        assertEquals(-33.81 to -70.74, ClimaRepository.coordenadas("Granja Paine"))
        assertEquals(-33.66 to -70.93, ClimaRepository.coordenadas("Granja Talagante"))
    }

    @Test
    fun `no distingue mayusculas ni acentos de la comuna`() {
        assertEquals(-33.69 to -71.21, ClimaRepository.coordenadas("granja MELIPILLA"))
    }

    @Test
    fun `usa Santiago para una granja desconocida`() {
        assertEquals(-33.45 to -70.66, ClimaRepository.coordenadas("Granja Nueva"))
    }
}
