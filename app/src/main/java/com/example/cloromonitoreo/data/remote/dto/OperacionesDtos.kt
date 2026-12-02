package com.example.cloromonitoreo.data.remote.dto

import com.example.cloromonitoreo.data.local.entity.AccionCorrectivaEntity
import com.example.cloromonitoreo.data.model.Alerta
import com.example.cloromonitoreo.data.model.CloroEstado
import com.example.cloromonitoreo.data.model.RolUsuario
import com.example.cloromonitoreo.data.model.TipoDesviacion
import com.example.cloromonitoreo.data.model.Usuario
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val formatoFechaOperaciones = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

private fun formatearFechaOperaciones(fecha: String): String {
    return try {
        LocalDateTime.parse(fecha).format(formatoFechaOperaciones)
    } catch (_: Exception) {
        fecha
    }
}

data class LoginRequestDto(
    val correo: String,
    val contrasena: String
)

data class UsuarioDto(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: String,
    val granjaAsignada: String?
) {
    fun toDomain(): Usuario = Usuario(
        id = id,
        nombre = nombre,
        correo = correo,
        rol = runCatching { RolUsuario.valueOf(rol.uppercase()) }.getOrDefault(RolUsuario.OPERARIO),
        granjaAsignada = granjaAsignada.orEmpty()
    )
}

data class AlertaDto(
    val id: String,
    val puntoId: String,
    val granja: String,
    val galpon: String,
    val nivelPpm: Double,
    val tipoDesviacion: String,
    val nivelGravedad: String,
    val fechaHora: String,
    val resuelta: Boolean
) {
    fun toDomain(): Alerta {
        val tipo = if (tipoDesviacion.uppercase().contains("EXCESIV")) {
            TipoDesviacion.CLORO_EXCESIVO
        } else {
            TipoDesviacion.CLORO_INSUFICIENTE
        }
        val gravedad = when {
            nivelGravedad.uppercase().contains("CRIT") ||
                    nivelGravedad.uppercase().contains("CRÍT") -> CloroEstado.CRITICO
            nivelGravedad.uppercase().contains("ADV") -> CloroEstado.ADVERTENCIA
            nivelPpm < 2.00 || nivelPpm > 6.00 -> CloroEstado.CRITICO
            else -> CloroEstado.ADVERTENCIA
        }
        return Alerta(
            id = id,
            puntoId = puntoId,
            granja = granja,
            galpon = galpon,
            nivelPpm = nivelPpm,
            tipoDesviacion = tipo,
            nivelGravedad = gravedad,
            fechaHora = formatearFechaOperaciones(fechaHora),
            resuelta = resuelta
        )
    }
}

data class AlertaRequestDto(
    val puntoId: String,
    val granja: String,
    val galpon: String,
    val nivelPpm: Double,
    val tipoDesviacion: String,
    val nivelGravedad: String,
    val fechaHora: String? = null
)

data class AccionCorrectivaDto(
    val id: String,
    val alertaId: String,
    val puntoId: String,
    val descripcion: String,
    val responsable: String,
    val fechaHora: String,
    val nuevoNivelPpm: Double,
    val imagenUri: String? = null,
    val validadaPorSupervisor: Boolean = false
) {
    fun toEntity(localId: Int = 0): AccionCorrectivaEntity = AccionCorrectivaEntity(
        id = localId,
        remotoId = id,
        alertaId = alertaId,
        puntoId = puntoId,
        descripcion = descripcion,
        responsable = responsable,
        nuevoNivelPpm = nuevoNivelPpm,
        fechaHora = formatearFechaOperaciones(fechaHora),
        imagenUri = imagenUri,
        validadaPorSupervisor = validadaPorSupervisor
    )
}

data class AccionCorrectivaRequestDto(
    val alertaId: String,
    val puntoId: String,
    val descripcion: String,
    val responsable: String,
    val nuevoNivelPpm: Double,
    val fechaHora: String? = null,
    val imagenUri: String? = null
)