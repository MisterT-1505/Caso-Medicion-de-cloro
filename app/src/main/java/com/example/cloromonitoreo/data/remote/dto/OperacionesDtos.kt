package com.example.cloromonitoreo.data.remote.dto

import com.example.cloromonitoreo.data.model.RolUsuario
import com.example.cloromonitoreo.data.model.Usuario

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