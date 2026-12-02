package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.remote.dto.LoginRequestDto
import com.example.cloromonitoreo.data.remote.dto.UsuarioDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface OperacionesApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): UsuarioDto

    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>
}