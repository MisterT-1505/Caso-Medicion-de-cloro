package com.example.cloromonitoreo.ui.viewmodel

import com.example.cloromonitoreo.data.model.Alerta
import com.example.cloromonitoreo.data.model.CloroEstado
import com.example.cloromonitoreo.data.model.TipoDesviacion
import com.example.cloromonitoreo.data.repository.CloroRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlertasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: CloroRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        every { repository.todasLasMediciones } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cargarAlertas_exitoso_actualizaMensajeDeSincronizacion() = runTest {
        val alertaDemo = Alerta(
            id = "ALT-1",
            puntoId = "G1-P1",
            granja = "Granja Melipilla",
            galpon = "Galpón 1",
            nivelPpm = 1.5,
            tipoDesviacion = TipoDesviacion.CLORO_INSUFICIENTE,
            nivelGravedad = CloroEstado.CRITICO,
            fechaHora = "2026-12-15 18:00"
        )
        coEvery { repository.obtenerAlertasDesdeApi(any(), any()) } returns listOf(alertaDemo)

        val viewModel = AlertasViewModel(repository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals("Alertas sincronizadas con ms-operaciones", viewModel.uiState.value.mensajeEstado)
    }

    @Test
    fun cargarAlertas_sinConexion_muestraMensajeFallbackLocal() = runTest {
        coEvery { repository.obtenerAlertasDesdeApi(any(), any()) } throws RuntimeException("Sin red")

        val viewModel = AlertasViewModel(repository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.cargando)
        assertEquals(
            "Sin conexión a ms-operaciones. Mostrando alertas locales.",
            viewModel.uiState.value.mensajeEstado
        )
    }

    @Test
    fun toggleFiltroCriticas_alternaEstadoCorrectamente() = runTest {
        coEvery { repository.obtenerAlertasDesdeApi(any(), any()) } returns emptyList()
        val viewModel = AlertasViewModel(repository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.soloCriticas)
        viewModel.toggleFiltroCriticas()
        assertTrue(viewModel.uiState.value.soloCriticas)
    }
}