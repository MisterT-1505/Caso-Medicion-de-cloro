package com.example.cloromonitoreo.data.repository

import com.example.cloromonitoreo.data.local.NotificacionHelper
import com.example.cloromonitoreo.data.local.dao.AccionCorrectivaDao
import com.example.cloromonitoreo.data.local.dao.MedicionDao
import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.remote.MedicionesApi
import com.example.cloromonitoreo.data.remote.dto.MedicionRequestDto
import com.example.cloromonitoreo.data.remote.toEntity
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CloroRepository(
    private val medicionDao: MedicionDao,
    private val accionCorrectivaDao: AccionCorrectivaDao,
    private val medicionesApi: MedicionesApi,
    private val notificacionHelper: NotificacionHelper? = null
) {
    val todasLasMediciones: Flow<List<MedicionEntity>> = medicionDao.obtenerTodas()
    val todasLasAcciones: Flow<List<AccionCorrectivaEntity>> = accionCorrectivaDao.obtenerTodas()

    fun obtenerPorGranja(granja: String): Flow<List<MedicionEntity>> = medicionDao.obtenerPorGranja(granja)
    fun obtenerHistorialPunto(puntoId: String): Flow<List<MedicionEntity>> = medicionDao.obtenerHistorialPunto(puntoId)

    /**
     * Trae el historial de una granja desde ms-mediciones y reemplaza la caché
     * local de esa granja. Así el panel no acumula registros repetidos.
     */
    suspend fun refrescarDesdeApi(granja: String) {
        val remotas = medicionesApi.obtenerMediciones(granja = granja)
        medicionDao.eliminarPorGranja(granja)
        medicionDao.insertarTodas(remotas.map { it.toEntity() })
    }

    suspend fun registrarMedicion(medicion: MedicionEntity) {
        try {
            val remota = medicionesApi.crearMedicion(
                MedicionRequestDto(
                    puntoId = medicion.puntoId,
                    granja = medicion.granja,
                    galpon = medicion.galpon,
                    nivelCloroPpm = medicion.nivelCloroPpm,
                    fechaHora = null
                )
            )
            medicionDao.insertar(remota.toEntity())
        } catch (e: Exception) {
            // Si el backend no está disponible, se conserva el registro local.
            medicionDao.insertar(medicion)
        }

        if (medicion.nivelCloroPpm < 2.00 || medicion.nivelCloroPpm > 6.00) {
            notificacionHelper?.enviarAlertaCritica(
                medicion.puntoId,
                medicion.granja,
                medicion.galpon,
                medicion.nivelCloroPpm
            )
        }
    }

    suspend fun sincronizarMedicionesDesdeApi(granja: String): Int {
        val nuevasMediciones = medicionesApi.simularMediciones(granja).map { it.toEntity() }
        medicionDao.insertarTodas(nuevasMediciones)

        var alertasCriticas = 0
        nuevasMediciones.forEach { med ->
            if (med.nivelCloroPpm < 2.00 || med.nivelCloroPpm > 6.00) {
                alertasCriticas++
                notificacionHelper?.enviarAlertaCritica(
                    med.puntoId,
                    med.granja,
                    med.galpon,
                    med.nivelCloroPpm
                )
            }
        }
        return alertasCriticas
    }

    suspend fun registrarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        accionCorrectivaDao.insertar(accion)
    }

    suspend fun actualizarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        accionCorrectivaDao.actualizar(accion)
    }

    suspend fun eliminarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        accionCorrectivaDao.eliminar(accion)
    }

    suspend fun sembrarDatosIniciales() {
        if (medicionDao.contarMediciones() == 0) {
            val hoy = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val semillas = listOf(
                MedicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", galpon = "Galpón 1", nivelCloroPpm = 3.80, estado = "Normal", fechaHora = "$hoy 10:00"),
                MedicionEntity(puntoId = "G1-P2", granja = "Granja Melipilla", galpon = "Galpón 2", nivelCloroPpm = 2.40, estado = "Advertencia", fechaHora = "$hoy 10:05"),
                MedicionEntity(puntoId = "G1-P3", granja = "Granja Melipilla", galpon = "Galpón 3", nivelCloroPpm = 1.60, estado = "Crítico", fechaHora = "$hoy 10:10"),
                MedicionEntity(puntoId = "G1-P4", granja = "Granja Melipilla", galpon = "Galpón 4", nivelCloroPpm = 4.20, estado = "Normal", fechaHora = "$hoy 10:15")
            )
            medicionDao.insertarTodas(semillas)
        }
    }
}
