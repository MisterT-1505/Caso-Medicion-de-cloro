package com.example.cloromonitoreo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloromonitoreo.data.model.RolUsuario
import com.example.cloromonitoreo.data.model.Usuario
import com.example.cloromonitoreo.data.remote.OperacionesApi
import com.example.cloromonitoreo.data.remote.RetrofitClient
import com.example.cloromonitoreo.data.remote.dto.LoginRequestDto
import com.example.cloromonitoreo.data.repository.PreferenciasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class AuthUiState(
    val correo: String = "",
    val contrasena: String = "",
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val usuarioAutenticado: Usuario? = null,
    val isLoading: Boolean = false,
    val errorGeneral: String? = null
)

class AuthViewModel(
    private val preferenciasRepository: PreferenciasRepository,
    private val operacionesApi: OperacionesApi = RetrofitClient.operacionesApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onCorreoChange(correo: String) {
        _uiState.update { it.copy(correo = correo, errorCorreo = null, errorGeneral = null) }
    }

    fun onContrasenaChange(contrasena: String) {
        _uiState.update { it.copy(contrasena = contrasena, errorContrasena = null, errorGeneral = null) }
    }

    fun iniciarSesion(onSuccess: (RolUsuario) -> Unit) {
        val correo = _uiState.value.correo.trim()
        val clave = _uiState.value.contrasena.trim()

        var hayError = false
        var errorCorreo: String? = null
        var errorClave: String? = null

        if (correo.isBlank()) {
            errorCorreo = "El correo electrónico es obligatorio"
            hayError = true
        } else if (!EMAIL_REGEX.matches(correo)) {
            errorCorreo = "Formato de correo no válido"
            hayError = true
        }

        if (clave.length < 4) {
            errorClave = "La contraseña debe tener al menos 4 caracteres"
            hayError = true
        }

        if (hayError) {
            _uiState.update { it.copy(errorCorreo = errorCorreo, errorContrasena = errorClave) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorGeneral = null) }
            try {
                val usuario = operacionesApi.login(LoginRequestDto(correo, clave)).toDomain()
                preferenciasRepository.guardarSesion(
                    nombre = usuario.nombre,
                    correo = usuario.correo,
                    rol = usuario.rol.name
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        usuarioAutenticado = usuario,
                        errorGeneral = null
                    )
                }
                onSuccess(usuario.rol)
            } catch (e: HttpException) {
                val mensaje = when (e.code()) {
                    401 -> "Correo o contraseña incorrectos"
                    400 -> "Datos de inicio de sesión inválidos"
                    else -> "Error del servidor (${e.code()})"
                }
                _uiState.update { it.copy(isLoading = false, errorGeneral = mensaje) }
            } catch (e: IOException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorGeneral = "No se pudo conectar con el servidor de operaciones"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorGeneral = e.message ?: "Error inesperado al iniciar sesión"
                    )
                }
            }
        }
    }

    fun cerrarSesion(onComplete: () -> Unit) {
        viewModelScope.launch {
            preferenciasRepository.cerrarSesion()
            _uiState.update { AuthUiState() }
            onComplete()
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}