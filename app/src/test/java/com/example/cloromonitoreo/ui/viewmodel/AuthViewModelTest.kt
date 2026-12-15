package com.example.cloromonitoreo.ui.viewmodel

import com.example.cloromonitoreo.data.model.RolUsuario
import com.example.cloromonitoreo.data.remote.OperacionesApi
import com.example.cloromonitoreo.data.remote.dto.UsuarioDto
import com.example.cloromonitoreo.data.repository.PreferenciasRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var preferenciasRepository: PreferenciasRepository
    private lateinit var operacionesApi: OperacionesApi
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        preferenciasRepository = mockk(relaxed = true)
        operacionesApi = mockk()
        viewModel = AuthViewModel(preferenciasRepository, operacionesApi)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun iniciarSesion_correoVacioYClaveCorta_marcaErroresDeValidacion() {
        viewModel.onCorreoChange("")
        viewModel.onContrasenaChange("123")

        viewModel.iniciarSesion {}

        val state = viewModel.uiState.value
        assertEquals("El correo electrónico es obligatorio", state.errorCorreo)
        assertEquals("La contraseña debe tener al menos 4 caracteres", state.errorContrasena)
    }

    @Test
    fun iniciarSesion_correoInvalido_marcaErrorDeFormato() {
        viewModel.onCorreoChange("correo-sin-arroba")
        viewModel.onContrasenaChange("123456")

        viewModel.iniciarSesion {}

        assertEquals("Formato de correo no válido", viewModel.uiState.value.errorCorreo)
        assertNull(viewModel.uiState.value.errorContrasena)
    }

    @Test
    fun iniciarSesion_credencialesValidas_autenticaYGuardaSesion() = runTest {
        val dto = UsuarioDto(
            id = "USR-1",
            nombre = "Carlos Operario",
            correo = "operario@appcloro.cl",
            rol = "OPERARIO",
            granjaAsignada = "Granja Melipilla"
        )
        coEvery { operacionesApi.login(any()) } returns dto
        coEvery { preferenciasRepository.guardarSesion(any(), any(), any()) } just runs

        var rolRecibido: RolUsuario? = null
        viewModel.onCorreoChange("operario@appcloro.cl")
        viewModel.onContrasenaChange("123456")
        viewModel.iniciarSesion { rolRecibido = it }
        advanceUntilIdle()

        assertEquals(RolUsuario.OPERARIO, rolRecibido)
        assertNotNull(viewModel.uiState.value.usuarioAutenticado)
        assertNull(viewModel.uiState.value.errorGeneral)
        coVerify { preferenciasRepository.guardarSesion("Carlos Operario", "operario@appcloro.cl", "OPERARIO") }
    }

    @Test
    fun iniciarSesion_error401_muestraMensajeCredencialesIncorrectas() = runTest {
        val http401 = mockk<HttpException>()
        every { http401.code() } returns 401
        coEvery { operacionesApi.login(any()) } throws http401

        viewModel.onCorreoChange("operario@appcloro.cl")
        viewModel.onContrasenaChange("clave-mala")
        viewModel.iniciarSesion {}
        advanceUntilIdle()

        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun iniciarSesion_errorRed_muestraMensajeSinConexion() = runTest {
        coEvery { operacionesApi.login(any()) } throws IOException("Sin red")

        viewModel.onCorreoChange("operario@appcloro.cl")
        viewModel.onContrasenaChange("123456")
        viewModel.iniciarSesion {}
        advanceUntilIdle()

        assertEquals(
            "No se pudo conectar con el servidor de operaciones",
            viewModel.uiState.value.errorGeneral
        )
    }

    @Test
    fun cerrarSesion_limpiaEstadoYEjecutaCallback() = runTest {
        coEvery { preferenciasRepository.cerrarSesion() } just runs
        var completado = false

        viewModel.cerrarSesion { completado = true }
        advanceUntilIdle()

        assertTrue(completado)
        assertNull(viewModel.uiState.value.usuarioAutenticado)
        coVerify { preferenciasRepository.cerrarSesion() }
    }
}