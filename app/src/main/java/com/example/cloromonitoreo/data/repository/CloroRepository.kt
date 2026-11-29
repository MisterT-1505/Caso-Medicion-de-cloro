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

/** Resultado de registrar una medición: si se pudo enviar al backend o no. */
sealed interface ResultadoRegistroMedicion {
    /** La medición quedó guardada en ms-mediciones y en la caché local. */
    data class EnBackend(val medicion: MedicionEntity) : ResultadoRegistroMedicion

    /** El backend no respondió: quedó solo en Room y hay que reintentar. */
    data class SoloLocal(val medicion: MedicionEntity, val motivo: String) : ResultadoRegistroMedicion
}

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

    suspend fun registrarMedicion(medicion: MedicionEntity): ResultadoRegistroMedicion {
        val resultado = try {
            val remota = medicionesApi.crearMedicion(
                MedicionRequestDto(
                    puntoId = medicion.puntoId,
                    granja = medicion.granja,
                    galpon = medicion.galpon,
                    nivelCloroPpm = medicion.nivelCloroPpm,
                    fechaHora = null
                )
            )
            val entidad = remota.toEntity()
            medicionDao.insertar(entidad)
            ResultadoRegistroMedicion.EnBackend(entidad)
        } catch (e: Exception) {
            // Si el backend no está disponible, se conserva el registro local
            // y se informa al usuario para que sepa que NO llegó al servidor.
            medicionDao.insertar(medicion)
            ResultadoRegistroMedicion.SoloLocal(medicion, describirError(e))
        }

        if (medicion.nivelCloroPpm < 2.00 || medicion.nivelCloroPpm > 6.00) {
            notificacionHelper?.enviarAlertaCritica(
                medicion.puntoId,
                medicion.granja,
                medicion.galpon,
                medicion.nivelCloroPpm
            )
        }

        return resultado
    }

    private fun describirError(e: Exception): String = when (e) {
        is java.net.ConnectException -> "no se pudo conectar al backend"
        is java.net.SocketTimeoutException -> "el backend no respondió a tiempo"
        is java.net.UnknownHostException -> "host del backend desconocido"
        is retrofit2.HttpException -> "el backend respondió con error ${e.code()}"
        else -> e.message ?: e.javaClass.simpleName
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
            val formato = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val ahora = System.currentTimeMillis()
            fun haceMinutos(minutos: Int): String =
                formato.format(Date(ahora - minutos * 60_000L))

            val semillas = listOf(
                MedicionEntity(puntoId = "G1-P1", granja = "Granja Melipilla", galpon = "Galpón 1", nivelCloroPpm = 3.80, estado = "Normal", fechaHora = haceMinutos(30)),
                MedicionEntity(puntoId = "G1-P2", granja = "Granja Melipilla", galpon = "Galpón 2", nivelCloroPpm = 2.40, estado = "Advertencia", fechaHora = haceMinutos(25)),
                MedicionEntity(puntoId = "G1-P3", granja = "Granja Melipilla", galpon = "Galpón 3", nivelCloroPpm = 1.60, estado = "Crítico", fechaHora = haceMinutos(20)),
                MedicionEntity(puntoId = "G1-P4", granja = "Granja Melipilla", galpon = "Galpón 4", nivelCloroPpm = 4.20, estado = "Normal", fechaHora = haceMinutos(15))
            )
            medicionDao.insertarTodas(semillas)
        }
    }
}
