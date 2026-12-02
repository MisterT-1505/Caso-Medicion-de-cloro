package com.example.cloromonitoreo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloromonitoreo.data.model.Alerta
import com.example.cloromonitoreo.data.model.CloroEstado
import com.example.cloromonitoreo.data.model.TipoDesviacion
import com.example.cloromonitoreo.data.model.ultimasPorPunto
import com.example.cloromonitoreo.data.repository.CloroRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlertasUiState(
    val soloCriticas: Boolean = false,
    val granjaFiltro: String? = null,
    val cargando: Boolean = false,
    val mensajeEstado: String? = null
)

class AlertasViewModel(
    private val repository: CloroRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlertasUiState())
    val uiState: StateFlow<AlertasUiState> = _uiState.asStateFlow()

    private val _alertasRemotas = MutableStateFlow<List<Alerta>?>(null)

    init {
        cargarAlertas()
    }

    val alertasActivas: StateFlow<List<Alerta>> = combine(
        _alertasRemotas,
        repository.todasLasMediciones
    ) { remotas, mediciones ->
        if (remotas != null) {
            remotas
        } else {
            mediciones.ultimasPorPunto()
                .filter { it.nivelCloroPpm < 3.00 || it.nivelCloroPpm > 5.00 }
                .map { med ->
                    val tipo = if (med.nivelCloroPpm < 3.00) {
                        TipoDesviacion.CLORO_INSUFICIENTE
                    } else {
                        TipoDesviacion.CLORO_EXCESIVO
                    }

                    val gravedad = if (med.nivelCloroPpm < 2.00 || med.nivelCloroPpm > 6.00) {
                        CloroEstado.CRITICO
                    } else {
                        CloroEstado.ADVERTENCIA
                    }

                    Alerta(
                        id = "ALT-${med.id}",
                        puntoId = med.puntoId,
                        granja = med.granja,
                        galpon = med.galpon,
                        nivelPpm = med.nivelCloroPpm,
                        tipoDesviacion = tipo,
                        nivelGravedad = gravedad,
                        fechaHora = med.fechaHora
                    )
                }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun cargarAlertas() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true) }
            try {
                val remotas = repository.obtenerAlertasDesdeApi(
                    granja = _uiState.value.granjaFiltro,
                    resuelta = false
                )
                _alertasRemotas.value = remotas
                _uiState.update {
                    it.copy(
                        cargando = false,
                        mensajeEstado = "Alertas sincronizadas con ms-operaciones"
                    )
                }
            } catch (_: Exception) {
                _alertasRemotas.value = null
                _uiState.update {
                    it.copy(
                        cargando = false,
                        mensajeEstado = "Sin conexión a ms-operaciones. Mostrando alertas locales."
                    )
                }
            }
        }
    }

    fun toggleFiltroCriticas() {
        _uiState.update { it.copy(soloCriticas = !it.soloCriticas) }
    }
}