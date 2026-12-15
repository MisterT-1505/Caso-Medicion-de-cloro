package com.example.cloromonitoreo.ui.viewmodel

import com.example.cloromonitoreo.data.repository.CloroRepository
import com.example.cloromonitoreo.data.repository.ResultadoRegistroMedicion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroAccionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: CloroRepository
    private lateinit var viewModel: RegistroAccionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        viewModel = RegistroAccionViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun inicializarFormulario_asignaValoresYAlertaPorDefecto() {
        viewModel.inicializarFormulario(
            puntoId = "G1-P1",
            granja = "Granja Melipilla",
            galpon = "Galpón 1",
            responsable = "Carlos Operario"
        )

        val state = viewModel.uiState.value
        assertEquals("ALT-G1-P1", state.alertaId)
        assertEquals("G1-P1", state.puntoId)
        assertEquals("Carlos Operario", state.responsable)
        assertFalse(state.guardadoExitoso)
    }

    @Test
    fun guardarAccion_camposVaciosOPpmNegativo_marcaErrores() {
        viewModel.inicializarFormulario("G1-P1", "Granja Melipilla", "Galpón 1", "")
        viewModel.onDescripcionChange("")
        viewModel.onNuevoPpmChange("-2.5")

        viewModel.guardarAccionCorrectiva {}

        val state = viewModel.uiState.value
        assertEquals("Debe describir la acción correctiva realizada", state.errorDescripcion)
        assertEquals("El responsable es obligatorio", state.errorResponsable)
        assertEquals("Ingrese un valor válido de cloro (ppm)", state.errorNuevoPpm)
        assertFalse(state.guardadoExitoso)
    }

    @Test
    fun guardarAccion_datosValidosConComa_registraAccionYMedicion() = runTest {
        coEvery { repository.registrarAccionCorrectiva(any()) } just runs
        coEvery { repository.registrarMedicion(any()) } returns mockk<ResultadoRegistroMedicion.EnBackend>()

        viewModel.inicializarFormulario("G1-P1", "Granja Melipilla", "Galpón 1", "Carlos Operario", "ALT-1")
        viewModel.onDescripcionChange("Ajuste de dosificación")
        viewModel.onNuevoPpmChange("3,80")

        var exito = false
        viewModel.guardarAccionCorrectiva { exito = true }
        advanceUntilIdle()

        assertTrue(exito)
        assertTrue(viewModel.uiState.value.guardadoExitoso)
        assertNull(viewModel.uiState.value.errorDescripcion)
        coVerify(exactly = 1) { repository.registrarAccionCorrectiva(any()) }
        coVerify(exactly = 1) { repository.registrarMedicion(any()) }
    }
}