package com.example.cloromonitoreo.ui.viewmodel

import com.example.cloromonitoreo.data.model.ClimaGranja
import com.example.cloromonitoreo.data.repository.ClimaRepository
import com.example.cloromonitoreo.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class ClimaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: ClimaRepository
    private val climaMelipilla = ClimaGranja(
        granja = "Granja Melipilla",
        temperaturaC = 21.5,
        humedadPct = 60.0,
        precipitacionMm = 0.0,
        actualizado = "2026-12-14T10:00"
    )
    private val climaPaine = climaMelipilla.copy(granja = "Granja Paine", temperaturaC = 18.0)

    @Before
    fun setUp() {
        repository = mockk()
        coEvery { repository.obtenerClima("Granja Melipilla") } returns climaMelipilla
        coEvery { repository.obtenerClima("Granja Paine") } returns climaPaine
    }

    @Test
    fun cargar_conExito_actualizaElEstadoYApagaLaCarga() = runTest {
        val viewModel = ClimaViewModel(repository)

        viewModel.cargar("Granja Melipilla")

        assertFalse(viewModel.uiState.value.cargando)
        assertNull(viewModel.uiState.value.error)
        assertEquals(climaMelipilla, viewModel.uiState.value.clima)
        coVerify(exactly = 1) { repository.obtenerClima("Granja Melipilla") }
    }

    @Test
    fun cargar_laMismaGranjaSinForzar_noVuelveAPedirElClima() = runTest {
        val viewModel = ClimaViewModel(repository)

        viewModel.cargar("Granja Melipilla")
        viewModel.cargar("Granja Melipilla")

        coVerify(exactly = 1) { repository.obtenerClima("Granja Melipilla") }
        assertEquals(climaMelipilla, viewModel.uiState.value.clima)
    }

    @Test
    fun cargar_conForzar_siVuelveAPedirAunqueSeaLaMismaGranja() = runTest {
        val viewModel = ClimaViewModel(repository)

        viewModel.cargar("Granja Melipilla")
        viewModel.cargar("Granja Melipilla", forzar = true)

        coVerify(exactly = 2) { repository.obtenerClima("Granja Melipilla") }
    }

    @Test
    fun cargar_otraGranja_pideElClimaDeLaNueva() = runTest {
        val viewModel = ClimaViewModel(repository)

        viewModel.cargar("Granja Melipilla")
        viewModel.cargar("Granja Paine")

        coVerify(exactly = 1) { repository.obtenerClima("Granja Paine") }
        assertEquals("Granja Paine", viewModel.uiState.value.clima?.granja)
        assertEquals(18.0, viewModel.uiState.value.clima!!.temperaturaC, 0.001)
    }

    @Test
    fun cargar_conError_exponeElMensajeYSinClima() = runTest {
        coEvery { repository.obtenerClima("Granja Melipilla") } throws IOException("sin red")
        val viewModel = ClimaViewModel(repository)

        viewModel.cargar("Granja Melipilla")

        assertFalse(viewModel.uiState.value.cargando)
        assertNull(viewModel.uiState.value.clima)
        assertEquals("Clima no disponible (sin red)", viewModel.uiState.value.error)
    }
}
