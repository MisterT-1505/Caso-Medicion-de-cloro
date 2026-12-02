package com.example.cloromonitoreo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloromonitoreo.BuildConfig
import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.model.calcularEstadoCloro
import com.example.cloromonitoreo.data.repository.CloroRepository
import com.example.cloromonitoreo.data.repository.ResultadoRegistroMedicion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MonitoreoUiState(
    val granjaSeleccionada: String = "Granja Melipilla",
    val granjasDisponibles: List<String> = listOf("Granja Melipilla", "Granja Paine", "Granja Talagante"),
    val puntoSeleccionadoId: String? = null,
    val periodoHistorial: String = "24 horas",
    val sincronizandoApi: Boolean = false,
    val mensajeApi: String? = null,
    /** Resultado del último registro manual hecho desde el detalle del punto. */
    val mensajeRegistro: String? = null
)

class MonitoreoViewModel(
    private val repository: CloroRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MonitoreoUiState())
    val uiState: StateFlow<MonitoreoUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sembrarDatosIniciales()
            runCatching { repository.refrescarAccionesDesdeApi() }
            try {
                repository.refrescarDesdeApi(_uiState.value.granjaSeleccionada)
                _uiState.update { it.copy(mensajeApi = "Datos cargados desde el backend") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(mensajeApi = "Sin conexión al backend. Usando datos locales.")
                }
            }
        }
    }

    val mediciones: StateFlow<List<MedicionEntity>> = repository.todasLasMediciones
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val accionesCorrectivas: StateFlow<List<AccionCorrectivaEntity>> = repository.todasLasAcciones
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun refrescarAcciones() {
        viewModelScope.launch {
            runCatching { repository.refrescarAccionesDesdeApi() }
        }
    }

    fun seleccionarGranja(granja: String) {
        _uiState.update { it.copy(granjaSeleccionada = granja, mensajeApi = null) }
        viewModelScope.launch {
            try {
                repository.refrescarDesdeApi(granja)
                _uiState.update { it.copy(mensajeApi = "Datos de $granja actualizados") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(mensajeApi = "No se pudo conectar al backend. Se muestran datos locales.")
                }
            }
        }
    }

    fun seleccionarPunto(puntoId: String) {
        _uiState.update { it.copy(puntoSeleccionadoId = puntoId) }
    }

    fun seleccionarPeriodoHistorial(periodo: String) {
        _uiState.update { it.copy(periodoHistorial = periodo) }
    }

    fun sincronizarDesdeApi() {
        val granjaActual = _uiState.value.granjaSeleccionada
        viewModelScope.launch {
            _uiState.update { it.copy(sincronizandoApi = true, mensajeApi = "Consultando sensores...") }
            try {
                val criticas = repository.sincronizarMedicionesDesdeApi(granjaActual)
                val resumen = if (criticas > 0) {
                    "API sincronizada: $criticas alerta(s) detectada(s)"
                } else {
                    "API sincronizada: Puntos actualizados con normalidad"
                }
                _uiState.update { it.copy(sincronizandoApi = false, mensajeApi = resumen) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        sincronizandoApi = false,
                        mensajeApi = "Error: no se pudo conectar con el backend (${e.message ?: "sin conexión"})"
                    )
                }
            }
        }
    }

    fun registrarNuevaMedicion(puntoId: String, granja: String, galpon: String, nivelPpm: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(mensajeRegistro = "Guardando medición...") }
            val estadoCalculado = calcularEstadoCloro(nivelPpm)
            val formatoFecha = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val nuevaMedicion = MedicionEntity(
                puntoId = puntoId,
                granja = granja,
                galpon = galpon,
                nivelCloroPpm = nivelPpm,
                estado = estadoCalculado.etiqueta,
                fechaHora = formatoFecha.format(Date())
            )

            when (val resultado = repository.registrarMedicion(nuevaMedicion)) {
                is ResultadoRegistroMedicion.EnBackend -> _uiState.update {
                    it.copy(
                        mensajeRegistro = "Medición guardada en el backend: " +
                                "$puntoId = ${resultado.medicion.nivelCloroPpm} ppm"
                    )
                }

                is ResultadoRegistroMedicion.SoloLocal -> _uiState.update {
                    it.copy(
                        mensajeRegistro = "ATENCIÓN: la medición quedó solo en el teléfono " +
                                "(${resultado.motivo}). No llegó al backend " +
                                "(${BuildConfig.API_MEDICIONES_BASE_URL})."
                    )
                }
            }
        }
    }

    fun validarAccionPorSupervisor(accion: AccionCorrectivaEntity) {
        viewModelScope.launch {
            repository.validarAccionCorrectiva(accion)
        }
    }

    fun eliminarAccionCorrectiva(accion: AccionCorrectivaEntity) {
        viewModelScope.launch {
            repository.eliminarAccionCorrectiva(accion)
        }
    }
}