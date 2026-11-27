package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.remote.dto.GranjaDto
import com.example.cloromonitoreo.data.remote.dto.MedicionDto
import com.example.cloromonitoreo.data.remote.dto.MedicionRequestDto
import com.example.cloromonitoreo.data.remote.dto.PuntoDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MedicionesApi {

    @GET("api/granjas")
    suspend fun obtenerGranjas(): List<GranjaDto>

    @GET("api/puntos")
    suspend fun obtenerPuntos(@Query("granja") granja: String? = null): List<PuntoDto>

    @GET("api/mediciones")
    suspend fun obtenerMediciones(
        @Query("granja") granja: String? = null,
        @Query("puntoId") puntoId: String? = null
    ): List<MedicionDto>

    @GET("api/mediciones/ultimas")
    suspend fun obtenerUltimas(@Query("granja") granja: String? = null): List<MedicionDto>

    @GET("api/mediciones/punto/{puntoId}")
    suspend fun obtenerHistorialPunto(@Path("puntoId") puntoId: String): List<MedicionDto>

    @POST("api/mediciones")
    suspend fun crearMedicion(@Body request: MedicionRequestDto): MedicionDto

    @PUT("api/mediciones/{id}")
    suspend fun actualizarMedicion(
        @Path("id") id: Long,
        @Body request: MedicionRequestDto
    ): MedicionDto

    @DELETE("api/mediciones/{id}")
    suspend fun eliminarMedicion(@Path("id") id: Long)

    @POST("api/mediciones/simular")
    suspend fun simularMediciones(@Query("granja") granja: String): List<MedicionDto>
}
