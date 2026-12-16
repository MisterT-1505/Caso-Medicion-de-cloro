package com.example.cloromonitoreo.fakes

import com.example.cloromonitoreo.data.local.dao.AccionCorrectivaDao
import com.example.cloromonitoreo.data.local.dao.MedicionDao
import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.remote.ClimaApi
import com.example.cloromonitoreo.data.remote.MedicionesApi
import com.example.cloromonitoreo.data.remote.OperacionesApi
import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaDto
import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaRequestDto
import com.example.cloromonitoreo.data.remote.dto.AlertaDto
import com.example.cloromonitoreo.data.remote.dto.AlertaRequestDto
import com.example.cloromonitoreo.data.remote.dto.ClimaActualDto
import com.example.cloromonitoreo.data.remote.dto.ClimaRespuestaDto
import com.example.cloromonitoreo.data.remote.dto.GranjaDto
import com.example.cloromonitoreo.data.remote.dto.LoginRequestDto
import com.example.cloromonitoreo.data.remote.dto.MedicionDto
import com.example.cloromonitoreo.data.remote.dto.MedicionRequestDto
import com.example.cloromonitoreo.data.remote.dto.PuntoDto
import com.example.cloromonitoreo.data.remote.dto.UsuarioDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import retrofit2.Response

/**
 * Dobles de prueba escritos a mano para las pruebas unitarias de la app.
 * No usan Room ni Retrofit reales: permiten probar la lógica sin emulador.
 */

class FakeMedicionDao : MedicionDao {
    val mediciones = mutableListOf<MedicionEntity>()
    private val estado = MutableStateFlow<List<MedicionEntity>>(emptyList())

    private fun publicar() {
        estado.value = mediciones.toList()
    }

    override suspend fun insertar(medicion: MedicionEntity) {
        mediciones.add(medicion.copy(id = medicion.id.takeIf { it != 0 } ?: (mediciones.size + 1)))
        publicar()
    }

    override suspend fun insertarTodas(mediciones: List<MedicionEntity>) {
        this.mediciones.addAll(mediciones)
        publicar()
    }

    override fun obtenerTodas(): Flow<List<MedicionEntity>> = estado

    override fun obtenerPorGranja(granja: String): Flow<List<MedicionEntity>> =
        estado.map { lista -> lista.filter { it.granja == granja } }

    override fun obtenerHistorialPunto(puntoId: String): Flow<List<MedicionEntity>> =
        estado.map { lista -> lista.filter { it.puntoId == puntoId } }

    override suspend fun contarMediciones(): Int = mediciones.size

    override suspend fun eliminarPorGranja(granja: String) {
        mediciones.removeAll { it.granja == granja }
        publicar()
    }
}

class FakeAccionCorrectivaDao : AccionCorrectivaDao {
    val acciones = mutableListOf<AccionCorrectivaEntity>()
    private val estado = MutableStateFlow<List<AccionCorrectivaEntity>>(emptyList())

    private fun publicar() {
        estado.value = acciones.toList()
    }

    override suspend fun insertar(accion: AccionCorrectivaEntity) {
        acciones.add(accion.copy(id = accion.id.takeIf { it != 0 } ?: (acciones.size + 1)))
        publicar()
    }

    override suspend fun insertarTodas(acciones: List<AccionCorrectivaEntity>) {
        this.acciones.addAll(acciones)
        publicar()
    }

    override suspend fun actualizar(accion: AccionCorrectivaEntity) {
        val indice = acciones.indexOfFirst { it.id == accion.id }
        if (indice >= 0) acciones[indice] = accion else acciones.add(accion)
        publicar()
    }

    override suspend fun eliminar(accion: AccionCorrectivaEntity) {
        acciones.removeAll { it.id == accion.id }
        publicar()
    }

    override suspend fun eliminarTodas() {
        acciones.clear()
        publicar()
    }

    override fun obtenerTodas(): Flow<List<AccionCorrectivaEntity>> = estado

    override fun obtenerPorPunto(puntoId: String): Flow<List<AccionCorrectivaEntity>> =
        estado.map { lista -> lista.filter { it.puntoId == puntoId } }
}

class FakeMedicionesApi : MedicionesApi {
    var mediciones: List<MedicionDto> = emptyList()
    var simuladas: List<MedicionDto> = emptyList()
    var errorRefrescar: Exception? = null
    var errorCrear: Exception? = null
    var errorSimular: Exception? = null
    var crearLlamadas = 0
    var simulacionesLlamadas = 0
    var ultimaCreacion: MedicionRequestDto? = null

    override suspend fun obtenerGranjas(): List<GranjaDto> = emptyList()

    override suspend fun obtenerPuntos(granja: String?): List<PuntoDto> = emptyList()

    override suspend fun obtenerMediciones(
        granja: String?,
        puntoId: String?
    ): List<MedicionDto> {
        errorRefrescar?.let { throw it }
        return mediciones.filter { medicion ->
            (granja == null || medicion.granja == granja) &&
                (puntoId == null || medicion.puntoId == puntoId)
        }
    }

    override suspend fun obtenerUltimas(granja: String?): List<MedicionDto> =
        mediciones.filter { granja == null || it.granja == granja }

    override suspend fun obtenerHistorialPunto(puntoId: String): List<MedicionDto> =
        mediciones.filter { it.puntoId == puntoId }

    override suspend fun crearMedicion(request: MedicionRequestDto): MedicionDto {
        crearLlamadas++
        ultimaCreacion = request
        errorCrear?.let { throw it }
        return MedicionDto(
            id = 99,
            puntoId = request.puntoId,
            granja = request.granja ?: "Granja Melipilla",
            galpon = request.galpon ?: "Galpón 1",
            nivelCloroPpm = request.nivelCloroPpm,
            estado = "Normal",
            fechaHora = "2026-12-14T10:00:00"
        )
    }

    override suspend fun actualizarMedicion(
        id: Long,
        request: MedicionRequestDto
    ): MedicionDto = MedicionDto(
        id = id,
        puntoId = request.puntoId,
        granja = request.granja ?: "Granja Melipilla",
        galpon = request.galpon ?: "Galpón 1",
        nivelCloroPpm = request.nivelCloroPpm,
        estado = "Normal",
        fechaHora = "2026-12-14T10:00:00"
    )

    override suspend fun eliminarMedicion(id: Long) = Unit

    override suspend fun simularMediciones(granja: String): List<MedicionDto> {
        simulacionesLlamadas++
        errorSimular?.let { throw it }
        return simuladas
    }
}

class FakeOperacionesApi : OperacionesApi {
    var alertas: List<AlertaDto> = emptyList()
    var acciones: List<AccionCorrectivaDto> = emptyList()
    var accionValidada: AccionCorrectivaDto? = null
    var alertasCreadas = mutableListOf<AlertaRequestDto>()
    var alertasResueltas = mutableListOf<String>()
    var accionesCreadas = mutableListOf<AccionCorrectivaRequestDto>()
    var accionesActualizadas = mutableListOf<String>()
    var accionesValidadas = mutableListOf<String>()
    var accionesEliminadas = mutableListOf<String>()
    var errorCrearAlerta: Exception? = null
    var errorCrearAccion: Exception? = null
    var errorListarAcciones: Exception? = null
    var errorValidar: Exception? = null
    var errorActualizar: Exception? = null

    override suspend fun login(request: LoginRequestDto): UsuarioDto = UsuarioDto(
        id = "U1",
        nombre = "Operario",
        correo = request.correo,
        rol = "OPERARIO",
        granjaAsignada = "Granja Melipilla"
    )

    override suspend fun listarUsuarios(): List<UsuarioDto> = emptyList()

    override suspend fun listarAlertas(
        granja: String?,
        resuelta: Boolean?
    ): List<AlertaDto> = alertas.filter { alerta ->
        (granja == null || alerta.granja == granja) &&
            (resuelta == null || alerta.resuelta == resuelta)
    }

    override suspend fun crearAlerta(request: AlertaRequestDto): AlertaDto {
        errorCrearAlerta?.let { throw it }
        alertasCreadas.add(request)
        return AlertaDto(
            id = "ALT-${alertasCreadas.size}",
            puntoId = request.puntoId,
            granja = request.granja,
            galpon = request.galpon,
            nivelPpm = request.nivelPpm,
            tipoDesviacion = request.tipoDesviacion,
            nivelGravedad = request.nivelGravedad,
            fechaHora = request.fechaHora ?: "2026-12-14T10:00:00",
            resuelta = false
        )
    }

    override suspend fun resolverAlerta(id: String): AlertaDto {
        alertasResueltas.add(id)
        return AlertaDto(
            id = id,
            puntoId = "G1-P1",
            granja = "Granja Melipilla",
            galpon = "Galpón 1",
            nivelPpm = 2.0,
            tipoDesviacion = "CLORO_INSUFICIENTE",
            nivelGravedad = "ADVERTENCIA",
            fechaHora = "2026-12-14T10:00:00",
            resuelta = true
        )
    }

    override suspend fun listarAcciones(
        puntoId: String?,
        alertaId: String?
    ): List<AccionCorrectivaDto> {
        errorListarAcciones?.let { throw it }
        return acciones.filter { accion ->
            (puntoId == null || accion.puntoId == puntoId) &&
                (alertaId == null || accion.alertaId == alertaId)
        }
    }

    override suspend fun crearAccion(request: AccionCorrectivaRequestDto): AccionCorrectivaDto {
        errorCrearAccion?.let { throw it }
        accionesCreadas.add(request)
        return AccionCorrectivaDto(
            id = "ACC-${accionesCreadas.size}",
            alertaId = request.alertaId,
            puntoId = request.puntoId,
            descripcion = request.descripcion,
            responsable = request.responsable,
            fechaHora = request.fechaHora ?: "2026-12-14T10:00:00",
            nuevoNivelPpm = request.nuevoNivelPpm,
            imagenUri = request.imagenUri,
            validadaPorSupervisor = false
        )
    }

    override suspend fun actualizarAccion(
        id: String,
        request: AccionCorrectivaRequestDto
    ): AccionCorrectivaDto {
        errorActualizar?.let { throw it }
        accionesActualizadas.add(id)
        return AccionCorrectivaDto(
            id = id,
            alertaId = request.alertaId,
            puntoId = request.puntoId,
            descripcion = request.descripcion,
            responsable = request.responsable,
            fechaHora = request.fechaHora ?: "2026-12-14T10:00:00",
            nuevoNivelPpm = request.nuevoNivelPpm,
            imagenUri = request.imagenUri,
            validadaPorSupervisor = false
        )
    }

    override suspend fun eliminarAccion(id: String): Response<Unit> {
        accionesEliminadas.add(id)
        return Response.success(Unit)
    }

    override suspend fun validarAccion(id: String): AccionCorrectivaDto {
        errorValidar?.let { throw it }
        accionesValidadas.add(id)
        return accionValidada ?: AccionCorrectivaDto(
            id = id,
            alertaId = "ALT-1",
            puntoId = "G1-P1",
            descripcion = "Corrección aplicada",
            responsable = "Operario",
            fechaHora = "2026-12-14T10:00:00",
            nuevoNivelPpm = 4.0,
            validadaPorSupervisor = true
        )
    }
}

class FakeClimaApi : ClimaApi {
    var respuesta: ClimaRespuestaDto = ClimaRespuestaDto(
        latitude = -33.69,
        longitude = -71.21,
        timezone = "America/Santiago",
        current = ClimaActualDto(
            time = "2026-12-14T10:00",
            temperatura = 21.5,
            humedad = 60.0,
            precipitation = 0.0
        )
    )
    var error: Exception? = null
    var ultimaLatitud: Double? = null
    var ultimaLongitud: Double? = null

    override suspend fun obtenerClimaActual(
        latitud: Double,
        longitud: Double,
        variables: String,
        zonaHoraria: String
    ): ClimaRespuestaDto {
        ultimaLatitud = latitud
        ultimaLongitud = longitud
        error?.let { throw it }
        return respuesta
    }
}
