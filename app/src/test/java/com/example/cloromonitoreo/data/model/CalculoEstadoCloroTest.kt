package com.example.cloromonitoreo.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculoEstadoCloroTest {

    @Test
    fun `niveles normales van de 3 a 5 ppm`() {
        assertEquals(CloroEstado.NORMAL, calcularEstadoCloro(3.00))
        assertEquals(CloroEstado.NORMAL, calcularEstadoCloro(4.20))
        assertEquals(CloroEstado.NORMAL, calcularEstadoCloro(5.00))
    }

    @Test
    fun `advertencia entre 2 y 3 y entre 5 y 6`() {
        assertEquals(CloroEstado.ADVERTENCIA, calcularEstadoCloro(2.00))
        assertEquals(CloroEstado.ADVERTENCIA, calcularEstadoCloro(2.99))
        assertEquals(CloroEstado.ADVERTENCIA, calcularEstadoCloro(5.01))
        assertEquals(CloroEstado.ADVERTENCIA, calcularEstadoCloro(6.00))
    }

    @Test
    fun `critico bajo 2 o sobre 6`() {
        assertEquals(CloroEstado.CRITICO, calcularEstadoCloro(1.99))
        assertEquals(CloroEstado.CRITICO, calcularEstadoCloro(0.00))
        assertEquals(CloroEstado.CRITICO, calcularEstadoCloro(6.01))
    }
}
