package com.miscelaneasandy.config

import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.model.Rol
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.UsuarioRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

// Al arrancar, crea las categorías básicas y los usuarios iniciales que falten
@Component
class DatosIniciales(
    private val categoriaRepository: CategoriaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    @Value("\${app.admin-password:}") private val contrasenaAdmin: String,
    @Value("\${app.operador-password:}") private val contrasenaOperador: String
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(DatosIniciales::class.java)

    @Transactional
    override fun run(args: ApplicationArguments) {
        crearCategorias()
        crearAdministradora()
        crearOperador()
    }

    private fun crearCategorias() {
        listOf("Bebidas", "Abarrotes", "Limpieza", "Botanas", "Lácteos")
            .filterNot { categoriaRepository.existsByNombreIgnoreCase(it) }
            .forEach { categoriaRepository.save(Categoria(nombre = it)) }
    }

    private fun crearAdministradora() {
        if (usuarioRepository.count() > 0) return
        if (contrasenaAdmin.isBlank()) {
            log.warn("No hay usuarios y falta la variable ADMIN_PASSWORD: no se creó sandy.admin")
            return
        }
        crearUsuario("Administradora Sandy", "sandy.admin", contrasenaAdmin, Rol.ADMIN)
    }

    private fun crearOperador() {
        if (contrasenaOperador.isBlank() || usuarioRepository.existsByUsuario("cajero")) return
        // Sin ningún usuario no se crea el cajero: impediría crear sandy.admin en el siguiente arranque
        if (usuarioRepository.count() == 0L) {
            log.warn("No se creó el usuario cajero porque todavía no existe la administradora")
            return
        }
        crearUsuario("Cajero de pruebas", "cajero", contrasenaOperador, Rol.OPERADOR)
    }

    private fun crearUsuario(nombre: String, usuario: String, contrasena: String, rol: Rol) {
        usuarioRepository.save(
            Usuario(
                nombre = nombre,
                usuario = usuario,
                contrasenaHash = passwordEncoder.encode(contrasena),
                rol = rol
            )
        )
        log.info("Usuario inicial creado: {} ({})", usuario, rol)
    }
}
