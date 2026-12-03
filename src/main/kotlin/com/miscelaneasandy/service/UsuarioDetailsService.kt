package com.miscelaneasandy.service

import com.miscelaneasandy.repository.UsuarioRepository
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

// Conecta la tabla usuarios con Spring Security (la contraseña se compara contra el hash BCrypt)
@Service
class UsuarioDetailsService(private val usuarioRepository: UsuarioRepository) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val usuario = usuarioRepository.findByUsuarioAndActivoTrue(username)
            ?: throw UsernameNotFoundException("Usuario o contraseña incorrectos")

        return User.withUsername(usuario.usuario)
            .password(usuario.contrasenaHash)
            .roles(usuario.rol.name) // genera ROLE_ADMIN o ROLE_OPERADOR
            .build()
    }
}
