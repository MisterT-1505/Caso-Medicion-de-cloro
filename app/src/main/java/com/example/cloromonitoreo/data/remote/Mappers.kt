package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.local.entity.MedicionEntity
import com.example.cloromonitoreo.data.remote.dto.MedicionDto
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val formatoFechaApp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

fun MedicionDto.toEntity(): MedicionEntity = MedicionEntity(
    id = 0,
    puntoId = puntoId,
    granja = granja,
    galpon = galpon,
    nivelCloroPpm = nivelCloroPpm,
    estado = estado,
    fechaHora = formatearFecha(fechaHora)
)

private fun formatearFecha(iso: String): String {
    return try {
        LocalDateTime.parse(iso).format(formatoFechaApp)
    } catch (e: Exception) {
        // Si el backend cambia el formato, se muestra tal como llega.
        iso
    }
}
