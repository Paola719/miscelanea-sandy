package com.miscelaneasandy.config

import com.miscelaneasandy.model.Rol
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.UsuarioRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.test.context.ActiveProfiles
import java.util.UUID

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // respeta H2 en modo MySQL
@ActiveProfiles("test")
class DatosInicialesTest {

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    private val encoder = BCryptPasswordEncoder()

    // Contraseñas aleatorias: no se escriben en el código
    private val claveAdmin = UUID.randomUUID().toString()
    private val claveOperador = UUID.randomUUID().toString()

    private fun arrancar(admin: String = "", operador: String = "") =
        DatosIniciales(categoriaRepository, usuarioRepository, encoder, admin, operador)
            .run(DefaultApplicationArguments())

    @Test
    fun `arrancar dos veces no duplica categorias ni usuarios`() {
        arrancar(claveAdmin, claveOperador)
        arrancar(claveAdmin, claveOperador)

        assertEquals(5, categoriaRepository.count())
        assertEquals(2, usuarioRepository.count())
    }

    @Test
    fun `los usuarios tienen su rol y la contrasena cifrada con BCrypt`() {
        arrancar(claveAdmin, claveOperador)

        val admin = usuarioRepository.findByUsuarioAndActivoTrue("sandy.admin")!!
        val cajero = usuarioRepository.findByUsuarioAndActivoTrue("cajero")!!
        assertEquals(Rol.ADMIN, admin.rol)
        assertEquals(Rol.OPERADOR, cajero.rol)
        assertNotEquals(claveAdmin, admin.contrasenaHash)
        assertTrue(encoder.matches(claveAdmin, admin.contrasenaHash))
        assertTrue(encoder.matches(claveOperador, cajero.contrasenaHash))
    }

    @Test
    fun `sin OPERADOR_PASSWORD solo se crea la administradora`() {
        arrancar(admin = claveAdmin)

        assertEquals(listOf("sandy.admin"), usuarioRepository.findAll().map { it.usuario })
    }

    @Test
    fun `sin ADMIN_PASSWORD no se crea ningun usuario y despues si se puede crear la administradora`() {
        arrancar(operador = claveOperador)
        assertEquals(0, usuarioRepository.count())

        arrancar(claveAdmin, claveOperador)
        assertEquals(2, usuarioRepository.count())
    }
}
