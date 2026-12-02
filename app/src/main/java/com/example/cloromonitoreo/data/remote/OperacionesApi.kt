package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaDto
import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaRequestDto
import com.example.cloromonitoreo.data.remote.dto.AlertaDto
import com.example.cloromonitoreo.data.remote.dto.AlertaRequestDto
import com.example.cloromonitoreo.data.remote.dto.LoginRequestDto
import com.example.cloromonitoreo.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface OperacionesApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): UsuarioDto

    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @GET("api/alertas")
    suspend fun listarAlertas(
        @Query("granja") granja: String? = null,
        @Query("resuelta") resuelta: Boolean? = null
    ): List<AlertaDto>

    @POST("api/alertas")
    suspend fun crearAlerta(@Body request: AlertaRequestDto): AlertaDto

    @PATCH("api/alertas/{id}/resolver")
    suspend fun resolverAlerta(@Path("id") id: String): AlertaDto

    @GET("api/acciones")
    suspend fun listarAcciones(
        @Query("puntoId") puntoId: String? = null,
        @Query("alertaId") alertaId: String? = null
    ): List<AccionCorrectivaDto>

    @POST("api/acciones")
    suspend fun crearAccion(@Body request: AccionCorrectivaRequestDto): AccionCorrectivaDto

    @PUT("api/acciones/{id}")
    suspend fun actualizarAccion(
        @Path("id") id: String,
        @Body request: AccionCorrectivaRequestDto
    ): AccionCorrectivaDto

    @DELETE("api/acciones/{id}")
    suspend fun eliminarAccion(@Path("id") id: String): Response<Unit>

    @PATCH("api/acciones/{id}/validar")
    suspend fun validarAccion(@Path("id") id: String): AccionCorrectivaDto
}