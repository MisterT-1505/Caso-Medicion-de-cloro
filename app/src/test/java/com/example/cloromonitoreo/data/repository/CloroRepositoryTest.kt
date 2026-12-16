package com.example.cloromonitoreo.data.repository

import com.example.cloromonitoreo.data.local.NotificacionHelper
import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.model.CloroEstado
import com.example.cloromonitoreo.data.model.TipoDesviacion
import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaDto
import com.example.cloromonitoreo.data.remote.dto.AlertaDto
import com.example.cloromonitoreo.data.remote.dto.MedicionDto
import com.example.cloromonitoreo.fakes.FakeAccionCorrectivaDao
import com.example.cloromonitoreo.fakes.FakeMedicionesApi
import com.example.cloromonitoreo.fakes.FakeMedicionDao
import com.example.cloromonitoreo.fakes.FakeOperacionesApi
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.ConnectException

class CloroRepositoryTest {

    private lateinit var medicionDao: FakeMedicionDao
    private lateinit var accionDao: FakeAccionCorrectivaDao
    private lateinit var medicionesApi: FakeMedicionesApi
    private lateinit var operacionesApi: FakeOperacionesApi
    private lateinit var notificaciones: NotificacionHelper
    private lateinit var repository: CloroRepository

    @Before
    fun setUp() {
        medicionDao = FakeMedicionDao()
        accionDao = FakeAccionCorrectivaDao()
        medicionesApi = FakeMedicionesApi()
        operacionesApi = FakeOperacionesApi()
        notificaciones = mockk(relaxed = true)
        repository = CloroRepository(
            medicionDao = medicionDao,
            accionCorrectivaDao = accionDao,
            medicionesApi = medicionesApi,
            notificacionHelper = notificaciones,
            operacionesApi = operacionesApi
        )
    }

    @Test
    fun refrescarDesdeApi_reemplazaLasMedicionesDeLaGranja() = runTest {
        medicionDao.insertarTodas(
            listOf(medicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", ppm = 3.0))
        )
        medicionesApi.mediciones = listOf(
            medicionDto(puntoId = "G1-P1", granja = "Granja Melipilla", ppm = 4.2),
            medicionDto(puntoId = "G1-P2", granja = "Granja Melipilla", ppm = 2.5)
        )

        repository.refrescarDesdeApi("Granja Melipilla")

        assertEquals(2, medicionDao.mediciones.size)
        assertEquals(listOf("G1-P1", "G1-P2"), medicionDao.mediciones.map { it.puntoId })
        assertEquals(4.2, medicionDao.mediciones[0].nivelCloroPpm, 0.001)
    }

    @Test
    fun registrarMedicionEnBackend_guardaLaRespuestaYNoAlertaSiEsNormal() = runTest {
        val resultado = repository.registrarMedicion(
            medicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", ppm = 4.2)
        )

        assertTrue(resultado is ResultadoRegistroMedicion.EnBackend)
        assertEquals(1, medicionDao.mediciones.size)
        assertEquals(4.2, medicionDao.mediciones[0].nivelCloroPpm, 0.001)
        assertEquals(1, medicionesApi.crearLlamadas)
        assertTrue(operacionesApi.alertasCreadas.isEmpty())
        verify(exactly = 0) {
            notificaciones.enviarAlertaCritica(any(), any(), any(), any())
        }
    }

    @Test
    fun registrarMedicionSinConexion_guardaSoloLocalYCreaAlertaCritica() = runTest {
        medicionesApi.errorCrear = ConnectException("sin red")

        val resultado = repository.registrarMedicion(
            medicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", ppm = 1.5)
        )

        assertTrue(resultado is ResultadoRegistroMedicion.SoloLocal)
        assertEquals(
            "no se pudo conectar al backend",
            (resultado as ResultadoRegistroMedicion.SoloLocal).motivo
        )
        assertEquals(1, medicionDao.mediciones.size)
        assertEquals(1.5, medicionDao.mediciones[0].nivelCloroPpm, 0.001)

        assertEquals(1, operacionesApi.alertasCreadas.size)
        assertEquals("CLORO_INSUFICIENTE", operacionesApi.alertasCreadas[0].tipoDesviacion)
        assertEquals("CRITICO", operacionesApi.alertasCreadas[0].nivelGravedad)
        verify {
            notificaciones.enviarAlertaCritica(
                "G1-P1",
                "Granja Melipilla",
                "Galpón 1",
                1.5
            )
        }
    }

    @Test
    fun registrarMedicionConAdvertencia_creaAlertaSinNotificar() = runTest {
        val resultado = repository.registrarMedicion(
            medicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", ppm = 5.5)
        )

        assertTrue(resultado is ResultadoRegistroMedicion.EnBackend)
        assertEquals(1, operacionesApi.alertasCreadas.size)
        assertEquals("CLORO_EXCESIVO", operacionesApi.alertasCreadas[0].tipoDesviacion)
        assertEquals("ADVERTENCIA", operacionesApi.alertasCreadas[0].nivelGravedad)
        verify(exactly = 0) {
            notificaciones.enviarAlertaCritica(any(), any(), any(), any())
        }
    }

    @Test
    fun sincronizarMediciones_insertaTodasYCuentaLasCriticas() = runTest {
        medicionesApi.simuladas = listOf(
            medicionDto(puntoId = "G1-P1", ppm = 1.5),
            medicionDto(puntoId = "G1-P2", ppm = 2.5),
            medicionDto(puntoId = "G1-P3", ppm = 4.0),
            medicionDto(puntoId = "G1-P4", ppm = 6.5)
        )

        val criticas = repository.sincronizarMedicionesDesdeApi("Granja Melipilla")

        assertEquals(2, criticas)
        assertEquals(4, medicionDao.mediciones.size)
        assertEquals(3, operacionesApi.alertasCreadas.size)
        verify(exactly = 2) {
            notificaciones.enviarAlertaCritica(any(), any(), any(), any())
        }
    }

    @Test
    fun sincronizarMediciones_siFallaLaApi_propagaLaExcepcion() = runTest {
        medicionesApi.errorSimular = IOException("backend caído")

        try {
            repository.sincronizarMedicionesDesdeApi("Granja Melipilla")
            throw AssertionError("Se esperaba una excepción de conexión")
        } catch (e: IOException) {
            assertEquals("backend caído", e.message)
        }
    }

    @Test
    fun registrarAccionCorrectiva_exitosa_resuelveAlertaYGuardaRemota() = runTest {
        repository.registrarAccionCorrectiva(
            accionEntity(alertaId = "ALT-1", remotoId = null, ppm = 4.0)
        )

        assertEquals(1, operacionesApi.accionesCreadas.size)
        assertEquals(listOf("ALT-1"), operacionesApi.alertasResueltas)
        assertEquals(1, accionDao.acciones.size)
        assertEquals("ACC-1", accionDao.acciones[0].remotoId)
        assertFalse(accionDao.acciones[0].validadaPorSupervisor)
    }

    @Test
    fun registrarAccionCorrectiva_sinConexion_guardaSoloLocal() = runTest {
        operacionesApi.errorCrearAccion = IOException("sin red")

        repository.registrarAccionCorrectiva(
            accionEntity(alertaId = "ALT-1", remotoId = null, ppm = 4.0)
        )

        assertEquals(1, accionDao.acciones.size)
        assertNull(accionDao.acciones[0].remotoId)
        assertTrue(operacionesApi.alertasResueltas.isEmpty())
    }

    @Test
    fun validarAccionCorrectiva_conRemotoId_actualizaDesdeLaApi() = runTest {
        val accion = accionEntity(id = 5, remotoId = "ACC-1", validada = false)
        accionDao.insertar(accion)
        operacionesApi.accionValidada = accionDto(id = "ACC-1", validada = true)

        repository.validarAccionCorrectiva(accion)

        assertEquals(listOf("ACC-1"), operacionesApi.accionesValidadas)
        assertTrue(accionDao.acciones.first { it.id == 5 }.validadaPorSupervisor)
    }

    @Test
    fun validarAccionCorrectiva_sinRemotoId_marcaLocalSinLlamarLaApi() = runTest {
        val accion = accionEntity(id = 5, remotoId = null, validada = false)
        accionDao.insertar(accion)

        repository.validarAccionCorrectiva(accion)

        assertTrue(operacionesApi.accionesValidadas.isEmpty())
        assertTrue(accionDao.acciones.first { it.id == 5 }.validadaPorSupervisor)
    }

    @Test
    fun eliminarAccionCorrectiva_conRemotoId_eliminaEnApiYEnRoom() = runTest {
        val accion = accionEntity(id = 5, remotoId = "ACC-1")
        accionDao.insertar(accion)

        repository.eliminarAccionCorrectiva(accion)

        assertEquals(listOf("ACC-1"), operacionesApi.accionesEliminadas)
        assertTrue(accionDao.acciones.isEmpty())
    }

    @Test
    fun refrescarAccionesDesdeApi_reemplazaLaCacheLocal() = runTest {
        accionDao.insertar(accionEntity(id = 1, remotoId = "ACC-VIEJA"))
        operacionesApi.acciones = listOf(accionDto(id = "ACC-9", remotoId = "ACC-9"))

        repository.refrescarAccionesDesdeApi()

        assertEquals(1, accionDao.acciones.size)
        assertEquals("ACC-9", accionDao.acciones[0].remotoId)
    }

    @Test
    fun obtenerAlertasDesdeApi_mapeaGravedadYTipo() = runTest {
        operacionesApi.alertas = listOf(
            alertaDto(
                id = "ALT-1",
                granja = "Granja Melipilla",
                nivelPpm = 1.5,
                gravedad = "CRITICO",
                tipo = "CLORO_INSUFICIENTE",
                resuelta = false
            )
        )

        val alertas = repository.obtenerAlertasDesdeApi("Granja Melipilla", resuelta = false)

        assertEquals(1, alertas.size)
        assertEquals(CloroEstado.CRITICO, alertas[0].nivelGravedad)
        assertEquals(TipoDesviacion.CLORO_INSUFICIENTE, alertas[0].tipoDesviacion)
        assertFalse(alertas[0].resuelta)
    }

    @Test
    fun sembrarDatosIniciales_soloInsertaSiLaTablaEstaVacia() = runTest {
        repository.sembrarDatosIniciales()
        assertEquals(4, medicionDao.mediciones.size)

        repository.sembrarDatosIniciales()
        assertEquals(4, medicionDao.mediciones.size)
    }

    @Test
    fun obtenerPorGranja_filtraLasMedicionesDeLaGranja() = runTest {
        medicionDao.insertarTodas(
            listOf(
                medicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", ppm = 3.5),
                medicionEntity(puntoId = "G2-P1", granja = "Granja Paine", ppm = 4.0)
            )
        )

        val mediciones = repository.obtenerPorGranja("Granja Melipilla").first()

        assertEquals(listOf("G1-P1"), mediciones.map { it.puntoId })
    }

    @Test
    fun obtenerHistorialPunto_filtraPorPunto() = runTest {
        medicionDao.insertarTodas(
            listOf(
                medicionEntity(puntoId = "G1-P1", ppm = 3.5),
                medicionEntity(puntoId = "G1-P2", ppm = 4.0)
            )
        )

        val historial = repository.obtenerHistorialPunto("G1-P2").first()

        assertEquals(1, historial.size)
        assertEquals("G1-P2", historial[0].puntoId)
    }

    @Test
    fun obtenerAlertasDesdeApi_sinParametros_usaFiltrosPorDefecto() = runTest {
        operacionesApi.alertas = listOf(
            alertaDto(
                id = "ALT-1",
                granja = "Granja Melipilla",
                nivelPpm = 4.5,
                gravedad = "ADVERTENCIA",
                tipo = "CLORO_EXCESIVO",
                resuelta = false
            ),
            alertaDto(
                id = "ALT-2",
                granja = "Granja Melipilla",
                nivelPpm = 1.0,
                gravedad = "CRITICO",
                tipo = "CLORO_INSUFICIENTE",
                resuelta = true
            )
        )

        val alertas = repository.obtenerAlertasDesdeApi()

        assertEquals(1, alertas.size)
        assertFalse(alertas[0].resuelta)
    }

    @Test
    fun resolverAlertaEnApi_llamaAlBackend() = runTest {
        repository.resolverAlertaEnApi("ALT-7")

        assertEquals(listOf("ALT-7"), operacionesApi.alertasResueltas)
    }

    @Test
    fun validarAccionCorrectiva_siLaApiFalla_marcaLaLocallyNoPropagaError() = runTest {
        val accion = accionEntity(id = 6, remotoId = "ACC-6", validada = false)
        accionDao.insertar(accion)
        operacionesApi.errorValidar = IOException("sin red")

        repository.validarAccionCorrectiva(accion)

        assertTrue(accionDao.acciones.first { it.id == 6 }.validadaPorSupervisor)
    }

    @Test
    fun actualizarAccionCorrectiva_conRemotoId_actualizaApiYRoom() = runTest {
        val accion = accionEntity(id = 7, remotoId = "ACC-7", ppm = 4.5)
        accionDao.insertar(accion)

        repository.actualizarAccionCorrectiva(accion.copy(descripcion = "Nueva descripción"))

        assertEquals(listOf("ACC-7"), operacionesApi.accionesActualizadas)
        assertEquals("Nueva descripción", accionDao.acciones.first { it.id == 7 }.descripcion)
    }

    @Test
    fun actualizarAccionCorrectiva_sinRemotoId_soloActualizaRoom() = runTest {
        val accion = accionEntity(id = 8, remotoId = null, ppm = 4.2)
        accionDao.insertar(accion)

        repository.actualizarAccionCorrectiva(accion.copy(descripcion = "Solo local"))

        assertTrue(operacionesApi.accionesActualizadas.isEmpty())
        assertEquals("Solo local", accionDao.acciones.first { it.id == 8 }.descripcion)
    }

    @Test
    fun actualizarAccionCorrectiva_siLaApiFalla_mantieneLosDatosLocales() = runTest {
        val accion = accionEntity(id = 9, remotoId = "ACC-9", ppm = 3.8)
        accionDao.insertar(accion)
        operacionesApi.errorActualizar = IOException("sin red")

        repository.actualizarAccionCorrectiva(accion.copy(descripcion = "Sin sincronizar"))

        assertEquals("Sin sincronizar", accionDao.acciones.first { it.id == 9 }.descripcion)
    }

    private fun medicionEntity(
        puntoId: String = "G1-P1",
        granja: String = "Granja Melipilla",
        galpon: String = "Galpón 1",
        ppm: Double
    ) = MedicionEntity(
        puntoId = puntoId,
        granja = granja,
        galpon = galpon,
        nivelCloroPpm = ppm,
        estado = if (ppm in 3.00..5.00) "Normal" else "Advertencia",
        fechaHora = "2026-12-14 10:00"
    )

    private fun medicionDto(
        puntoId: String = "G1-P1",
        granja: String = "Granja Melipilla",
        galpon: String = "Galpón 1",
        ppm: Double
    ) = MedicionDto(
        id = 1,
        puntoId = puntoId,
        granja = granja,
        galpon = galpon,
        nivelCloroPpm = ppm,
        estado = "Normal",
        fechaHora = "2026-12-14T10:00:00"
    )

    private fun accionEntity(
        id: Int = 0,
        remotoId: String? = null,
        alertaId: String = "ALT-1",
        ppm: Double = 4.0,
        validada: Boolean = false
    ) = AccionCorrectivaEntity(
        id = id,
        remotoId = remotoId,
        alertaId = alertaId,
        puntoId = "G1-P1",
        descripcion = "Se ajustó la dosificación de cloro",
        responsable = "Operario",
        nuevoNivelPpm = ppm,
        fechaHora = "2026-12-14 10:00",
        imagenUri = "content://foto/1",
        validadaPorSupervisor = validada
    )

    private fun accionDto(
        id: String,
        remotoId: String = id,
        validada: Boolean = false
    ) = AccionCorrectivaDto(
        id = remotoId,
        alertaId = "ALT-1",
        puntoId = "G1-P1",
        descripcion = "Se ajustó la dosificación de cloro",
        responsable = "Operario",
        fechaHora = "2026-12-14T10:00:00",
        nuevoNivelPpm = 4.0,
        imagenUri = "content://foto/1",
        validadaPorSupervisor = validada
    )

    private fun alertaDto(
        id: String,
        granja: String,
        nivelPpm: Double,
        gravedad: String,
        tipo: String,
        resuelta: Boolean
    ) = AlertaDto(
        id = id,
        puntoId = "G1-P1",
        granja = granja,
        galpon = "Galpón 1",
        nivelPpm = nivelPpm,
        tipoDesviacion = tipo,
        nivelGravedad = gravedad,
        fechaHora = "2026-12-14T10:00:00",
        resuelta = resuelta
    )
}
