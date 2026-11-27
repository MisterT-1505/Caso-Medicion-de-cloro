package com.example.cloromonitoreo.data.model

import com.example.cloromonitoreo.data.local.entity.MedicionEntity

/**
 * Devuelve la última medición de cada punto.
 * Se usa en el panel, en la lista de puntos y en las alertas para no contar
 * varias veces el mismo punto cuando el historial crece.
 */
fun List<MedicionEntity>.ultimasPorPunto(): List<MedicionEntity> =
    groupBy { it.puntoId }
        .map { (_, mediciones) ->
            mediciones.maxWithOrNull(
                compareBy<MedicionEntity>({ it.fechaHora }, { it.id })
            )!!
        }
        .sortedBy { it.puntoId }
