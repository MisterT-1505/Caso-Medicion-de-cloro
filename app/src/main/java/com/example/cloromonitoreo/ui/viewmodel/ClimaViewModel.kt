package com.example.cloromonitoreo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloromonitoreo.data.model.ClimaGranja
import com.example.cloromonitoreo.data.repository.ClimaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClimaUiState(
    val cargando: Boolean = false,
    val clima: ClimaGranja? = null,
    val error: String? = null
)

class ClimaViewModel(
    private val repository: ClimaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClimaUiState())
    val uiState: StateFlow<ClimaUiState> = _uiState.asStateFlow()

    private var granjaActual: String? = null

    /** Carga el clima solo si cambió la granja o si se pide refrescar. */
    fun cargar(granja: String, forzar: Boolean = false) {
        if (!forzar && granja == granjaActual && _uiState.value.clima != null) {
            return
        }
        granjaActual = granja

        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, error = null) }
            try {
                val clima = repository.obtenerClima(granja)
                _uiState.update {
                    it.copy(cargando = false, clima = clima, error = null)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        cargando = false,
                        error = "Clima no disponible (${e.message ?: "sin conexión"})"
                    )
                }
            }
        }
    }
}
