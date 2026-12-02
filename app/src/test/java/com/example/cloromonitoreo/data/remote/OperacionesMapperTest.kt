package com.example.cloromonitoreo.data.remote

import com.example.cloromonitoreo.data.model.CloroEstado
import com.example.cloromonitoreo.data.model.RolUsuario
import com.example.cloromonitoreo.data.model.TipoDesviacion
import com.example.cloromonitoreo.data.remote.dto.AccionCorrectivaDto
import com.example.cloromonitoreo.data.remote.dto.AlertaDto
import com.example.cloromonitoreo.data.remote.dto.UsuarioDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OperacionesMapperTest {

    @Test
    fun usuarioDto_toDomain_mapeaRolValidoYGranja() {
        val dto = UsuarioDto(
            id = "USR-001",
            nombre = "Laura Supervisor",
            correo = "supervisor@appcloro.cl",
            rol = "supervisor",
            granjaAsignada = "Granja Melipilla"
        )

        val usuario = dto.toDomain()

        assertEquals("USR-001", usuario.id)
        assertEquals("Laura Supervisor", usuario.nombre)
        assertEquals(RolUsuario.SUPERVISOR, usuario.rol)
        assertEquals("Granja Melipilla", usuario.granjaAsignada)
    }

    @Test
    fun usuarioDto_toDomain_rolDesconocidoCaeEnOperario() {
        val dto = UsuarioDto(
            id = "USR-099",
            nombre = "Usuario Prueba",
            correo = "test@appcloro.cl",
            rol = "ROL_INEXISTENTE",
            granjaAsignada = null
        )

        val usuario = dto.toDomain()

        assertEquals(RolUsuario.OPERARIO, usuario.rol)
        assertEquals("", usuario.granjaAsignada)
    }

    @Test
    fun alertaDto_toDomain_mapeaDesviacionCriticaYFormateaFecha() {
        val dto = AlertaDto(
            id = "ALT-100",
            puntoId = "G1-P3",
            granja = "Granja Melipilla",
            galpon = "Galpón 3",
            nivelPpm = 1.45,
            tipoDesviacion = "CLORO_INSUFICIENTE",
            nivelGravedad = "CRITICO",
            fechaHora = "2026-12-01T14:30:00",
            resuelta = false
        )

        val alerta = dto.toDomain()

        assertEquals("ALT-100", alerta.id)
        assertEquals(TipoDesviacion.CLORO_INSUFICIENTE, alerta.tipoDesviacion)
        assertEquals(CloroEstado.CRITICO, alerta.nivelGravedad)
        assertEquals("2026-12-01 14:30", alerta.fechaHora)
        assertFalse(alerta.resuelta)
    }

    @Test
    fun alertaDto_toDomain_mapeaCloroExcesivoYAdvertencia() {
        val dto = AlertaDto(
            id = "ALT-101",
            puntoId = "G1-P2",
            granja = "Granja Melipilla",
            galpon = "Galpón 2",
            nivelPpm = 5.40,
            tipoDesviacion = "CLORO_EXCESIVO",
            nivelGravedad = "ADVERTENCIA",
            fechaHora = "2026-12-01 15:00",
            resuelta = true
        )

        val alerta = dto.toDomain()

        assertEquals(TipoDesviacion.CLORO_EXCESIVO, alerta.tipoDesviacion)
        assertEquals(CloroEstado.ADVERTENCIA, alerta.nivelGravedad)
        assertEquals("2026-12-01 15:00", alerta.fechaHora)
        assertTrue(alerta.resuelta)
    }

    @Test
    fun accionCorrectivaDto_toEntity_conservaRemotoIdYValidacion() {
        val dto = AccionCorrectivaDto(
            id = "ACC-001",
            alertaId = "ALT-100",
            puntoId = "G1-P3",
            descripcion = "Ajuste de bomba dosificadora",
            responsable = "Carlos Operario",
            fechaHora = "2026-12-01T16:15:00",
            nuevoNivelPpm = 3.80,
            imagenUri = null,
            validadaPorSupervisor = true
        )

        val entity = dto.toEntity(localId = 7)

        assertEquals(7, entity.id)
        assertEquals("ACC-001", entity.remotoId)
        assertEquals("ALT-100", entity.alertaId)
        assertEquals("2026-12-01 16:15", entity.fechaHora)
        assertEquals(3.80, entity.nuevoNivelPpm, 0.001)
        assertTrue(entity.validadaPorSupervisor)
    }
}