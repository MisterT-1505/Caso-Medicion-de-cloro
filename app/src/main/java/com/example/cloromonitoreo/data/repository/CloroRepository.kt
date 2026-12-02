package com.example.cloromonitoreo.data.repository

import com.example.cloromonitoreo.data.local.NotificacionHelper
import com.example.cloromonitoreo.data.local.dao.AccionCorrectivaDao
import com.example.cloromonitoreo.data.local.dao.MedicionDao
import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.model.Alerta
import com.example.cloromonitoreo.data.remote.MedicionesApi
import com.example.cloromonitoreo.data.remote.OperacionesApi
import com.example.cloromonitoreo.data.remote.RetrofitClient
import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaRequestDto
import com.example.cloromonitoreo.data.remote.dto.AlertaRequestDto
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
    private val notificacionHelper: NotificacionHelper? = null,
    private val operacionesApi: OperacionesApi = RetrofitClient.operacionesApi
) {
    val todasLasMediciones: Flow<List<MedicionEntity>> = medicionDao.obtenerTodas()
    val todasLasAcciones: Flow<List<AccionCorrectivaEntity>> = accionCorrectivaDao.obtenerTodas()

    fun obtenerPorGranja(granja: String): Flow<List<MedicionEntity>> = medicionDao.obtenerPorGranja(granja)
    fun obtenerHistorialPunto(puntoId: String): Flow<List<MedicionEntity>> = medicionDao.obtenerHistorialPunto(puntoId)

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
            medicionDao.insertar(medicion)
            ResultadoRegistroMedicion.SoloLocal(medicion, describirError(e))
        }

        if (medicion.nivelCloroPpm < 3.00 || medicion.nivelCloroPpm > 5.00) {
            crearAlertaSiHayDesviacion(medicion)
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

    /**
     * Crea una alerta en ms-operaciones cuando la medición está fuera del
     * rango normal (3.00 a 5.00 ppm).
     *
     * Se usa tanto al registrar una medición a mano como al sincronizar los
     * sensores simulados. Si ms-operaciones no responde, se ignora: la
     * medición ya quedó guardada y la app no debe fallar por una alerta.
     */
    private suspend fun crearAlertaSiHayDesviacion(medicion: MedicionEntity) {
        val ppm = medicion.nivelCloroPpm
        if (ppm in 3.00..5.00) return

        val tipoDesviacion = if (ppm < 3.00) "CLORO_INSUFICIENTE" else "CLORO_EXCESIVO"
        val nivelGravedad = if (ppm < 2.00 || ppm > 6.00) "CRITICO" else "ADVERTENCIA"

        runCatching {
            operacionesApi.crearAlerta(
                AlertaRequestDto(
                    puntoId = medicion.puntoId,
                    granja = medicion.granja,
                    galpon = medicion.galpon,
                    nivelPpm = ppm,
                    tipoDesviacion = tipoDesviacion,
                    nivelGravedad = nivelGravedad,
                    fechaHora = medicion.fechaHora
                )
            )
        }
    }

    suspend fun sincronizarMedicionesDesdeApi(granja: String): Int {
        val nuevasMediciones = medicionesApi.simularMediciones(granja).map { it.toEntity() }
        medicionDao.insertarTodas(nuevasMediciones)

        var alertasCriticas = 0
        nuevasMediciones.forEach { med ->
            crearAlertaSiHayDesviacion(med)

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

    suspend fun obtenerAlertasDesdeApi(
        granja: String? = null,
        resuelta: Boolean? = false
    ): List<Alerta> {
        return operacionesApi.listarAlertas(granja = granja, resuelta = resuelta)
            .map { it.toDomain() }
    }

    suspend fun resolverAlertaEnApi(alertaId: String) {
        operacionesApi.resolverAlerta(alertaId)
    }

    suspend fun refrescarAccionesDesdeApi() {
        val remotas = operacionesApi.listarAcciones()
        accionCorrectivaDao.eliminarTodas()
        accionCorrectivaDao.insertarTodas(remotas.map { it.toEntity() })
    }

    suspend fun registrarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        val entidadFinal = try {
            val creada = operacionesApi.crearAccion(
                AccionCorrectivaRequestDto(
                    alertaId = accion.alertaId,
                    puntoId = accion.puntoId,
                    descripcion = accion.descripcion,
                    responsable = accion.responsable,
                    nuevoNivelPpm = accion.nuevoNivelPpm,
                    fechaHora = accion.fechaHora,
                    imagenUri = accion.imagenUri
                )
            )
            runCatching { operacionesApi.resolverAlerta(accion.alertaId) }
            creada.toEntity()
        } catch (_: Exception) {
            accion
        }
        accionCorrectivaDao.insertar(entidadFinal)
    }

    suspend fun validarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        val entidadValidada = try {
            if (!accion.remotoId.isNullOrBlank()) {
                operacionesApi.validarAccion(accion.remotoId).toEntity(localId = accion.id)
            } else {
                accion.copy(validadaPorSupervisor = true)
            }
        } catch (_: Exception) {
            accion.copy(validadaPorSupervisor = true)
        }
        accionCorrectivaDao.actualizar(entidadValidada)
    }

    suspend fun actualizarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        val entidadActualizada = try {
            if (!accion.remotoId.isNullOrBlank()) {
                operacionesApi.actualizarAccion(
                    accion.remotoId,
                    AccionCorrectivaRequestDto(
                        alertaId = accion.alertaId,
                        puntoId = accion.puntoId,
                        descripcion = accion.descripcion,
                        responsable = accion.responsable,
                        nuevoNivelPpm = accion.nuevoNivelPpm,
                        fechaHora = accion.fechaHora,
                        imagenUri = accion.imagenUri
                    )
                ).toEntity(localId = accion.id)
            } else {
                accion
            }
        } catch (_: Exception) {
            accion
        }
        accionCorrectivaDao.actualizar(entidadActualizada)
    }

    suspend fun eliminarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        if (!accion.remotoId.isNullOrBlank()) {
            runCatching { operacionesApi.eliminarAccion(accion.remotoId) }
        }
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