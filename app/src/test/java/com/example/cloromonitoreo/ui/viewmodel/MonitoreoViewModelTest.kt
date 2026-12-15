package com.example.cloromonitoreo.ui.viewmodel

import com.example.cloromonitoreo.BuildConfig
import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.model.calcularEstadoCloro
import com.example.cloromonitoreo.data.repository.CloroRepository
import com.example.cloromonitoreo.data.repository.ResultadoRegistroMedicion
import com.example.cloromonitoreo.testutil.MainDispatcherRule
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.net.ConnectException

class MonitoreoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: CloroRepository
    private val medicionRemota = MedicionEntity(
        id = 99,
        puntoId = "G1-P1",
        granja = "Granja Melipilla",
        galpon = "Galpón 1",
        nivelCloroPpm = 4.2,
        estado = "Normal",
        fechaHora = "2026-12-14 10:00"
    )

    @Before
    fun setUp() {
        repository = mockk()
        every { repository.todasLasMediciones } returns flowOf(emptyList<MedicionEntity>())
        every { repository.todasLasAcciones } returns flowOf(emptyList<AccionCorrectivaEntity>())
        coEvery { repository.sembrarDatosIniciales() } just Runs
        coEvery { repository.refrescarAccionesDesdeApi() } just Runs
        coEvery { repository.refrescarDesdeApi(any()) } just Runs
        coEvery { repository.sincronizarMedicionesDesdeApi(any()) } returns 0
        coEvery { repository.registrarMedicion(any()) } returns
            ResultadoRegistroMedicion.EnBackend(medicionRemota)
        coEvery { repository.validarAccionCorrectiva(any()) } just Runs
        coEvery { repository.eliminarAccionCorrectiva(any()) } just Runs
    }

    @Test
    fun init_cargaDatosInicialesYRefrescaLaGranjaPorDefecto() = runTest {
        val viewModel = MonitoreoViewModel(repository)

        assertEquals("Datos cargados desde el backend", viewModel.uiState.value.mensajeApi)
        assertEquals("Granja Melipilla", viewModel.uiState.value.granjaSeleccionada)
        coVerify { repository.sembrarDatosIniciales() }
        coVerify { repository.refrescarAccionesDesdeApi() }
        coVerify { repository.refrescarDesdeApi("Granja Melipilla") }
    }

    @Test
    fun init_sinConexion_avisaQueUsaDatosLocales() = runTest {
        coEvery { repository.refrescarDesdeApi(any()) } throws ConnectException("sin red")

        val viewModel = MonitoreoViewModel(repository)

        assertEquals(
            "Sin conexión al backend. Usando datos locales.",
            viewModel.uiState.value.mensajeApi
        )
    }

    @Test
    fun seleccionarGranja_actualizaElEstadoYRefrescaLaApi() = runTest {
        val viewModel = MonitoreoViewModel(repository)

        viewModel.seleccionarGranja("Granja Paine")

        assertEquals("Granja Paine", viewModel.uiState.value.granjaSeleccionada)
        assertEquals("Datos de Granja Paine actualizados", viewModel.uiState.value.mensajeApi)
        coVerify { repository.refrescarDesdeApi("Granja Paine") }
    }

    @Test
    fun seleccionarGranja_conError_muestraMensajeDeRespaldoLocal() = runTest {
        coEvery { repository.refrescarDesdeApi("Granja Paine") } throws ConnectException("sin red")
        val viewModel = MonitoreoViewModel(repository)

        viewModel.seleccionarGranja("Granja Paine")

        assertEquals(
            "No se pudo conectar al backend. Se muestran datos locales.",
            viewModel.uiState.value.mensajeApi
        )
    }

    @Test
    fun seleccionarPuntoYPeriodo_actualizanElEstado() = runTest {
        val viewModel = MonitoreoViewModel(repository)

        viewModel.seleccionarPunto("G1-P2")
        viewModel.seleccionarPeriodoHistorial("7 días")

        assertEquals("G1-P2", viewModel.uiState.value.puntoSeleccionadoId)
        assertEquals("7 días", viewModel.uiState.value.periodoHistorial)
    }

    @Test
    fun sincronizarDesdeApi_sinCriticas_muestraMensajeNormal() = runTest {
        coEvery { repository.sincronizarMedicionesDesdeApi("Granja Melipilla") } returns 0
        val viewModel = MonitoreoViewModel(repository)

        viewModel.sincronizarDesdeApi()

        assertEquals(
            "API sincronizada: Puntos actualizados con normalidad",
            viewModel.uiState.value.mensajeApi
        )
        assertFalse(viewModel.uiState.value.sincronizandoApi)
    }

    @Test
    fun sincronizarDesdeApi_conCriticas_muestraLaCantidad() = runTest {
        coEvery { repository.sincronizarMedicionesDesdeApi("Granja Melipilla") } returns 2
        val viewModel = MonitoreoViewModel(repository)

        viewModel.sincronizarDesdeApi()

        assertEquals(
            "API sincronizada: 2 alerta(s) detectada(s)",
            viewModel.uiState.value.mensajeApi
        )
        assertFalse(viewModel.uiState.value.sincronizandoApi)
    }

    @Test
    fun sincronizarDesdeApi_conError_muestraElDetalleYApagaElIndicador() = runTest {
        coEvery {
            repository.sincronizarMedicionesDesdeApi("Granja Melipilla")
        } throws ConnectException("sin red")
        val viewModel = MonitoreoViewModel(repository)

        viewModel.sincronizarDesdeApi()

        val mensaje = viewModel.uiState.value.mensajeApi
        assertTrue(mensaje!!.startsWith("Error: no se pudo conectar con el backend"))
        assertTrue(mensaje.contains("sin red"))
        assertFalse(viewModel.uiState.value.sincronizandoApi)
    }

    @Test
    fun registrarNuevaMedicion_enBackend_muestraConfirmacion() = runTest {
        val viewModel = MonitoreoViewModel(repository)

        viewModel.registrarNuevaMedicion("G1-P1", "Granja Melipilla", "Galpón 1", 4.2)

        assertEquals(
            "Medición guardada en el backend: G1-P1 = 4.2 ppm",
            viewModel.uiState.value.mensajeRegistro
        )
        coVerify {
            repository.registrarMedicion(
                match {
                    it.puntoId == "G1-P1" &&
                        it.nivelCloroPpm == 4.2 &&
                        it.estado == calcularEstadoCloro(4.2).etiqueta
                }
            )
        }
    }

    @Test
    fun registrarNuevaMedicion_soloLocal_avisaYMuestraLaUrl() = runTest {
        coEvery { repository.registrarMedicion(any()) } returns
            ResultadoRegistroMedicion.SoloLocal(
                medicionRemota.copy(id = 0),
                "no se pudo conectar al backend"
            )
        val viewModel = MonitoreoViewModel(repository)

        viewModel.registrarNuevaMedicion("G1-P1", "Granja Melipilla", "Galpón 1", 1.5)

        val mensaje = viewModel.uiState.value.mensajeRegistro!!
        assertTrue(mensaje.contains("quedó solo en el teléfono"))
        assertTrue(mensaje.contains("no se pudo conectar al backend"))
        assertTrue(mensaje.contains(BuildConfig.API_MEDICIONES_BASE_URL))
    }

    @Test
    fun validarYEliminarAccion_deleganEnElRepositorio() = runTest {
        val accion = AccionCorrectivaEntity(
            id = 3,
            alertaId = "ALT-1",
            puntoId = "G1-P1",
            descripcion = "Ajuste",
            responsable = "Operario",
            nuevoNivelPpm = 4.0,
            fechaHora = "2026-12-14 10:00"
        )
        val viewModel = MonitoreoViewModel(repository)

        viewModel.validarAccionPorSupervisor(accion)
        viewModel.eliminarAccionCorrectiva(accion)

        coVerify { repository.validarAccionCorrectiva(accion) }
        coVerify { repository.eliminarAccionCorrectiva(accion) }
    }
}
