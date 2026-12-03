package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Rol
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.UsuarioRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated
import org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AutenticacionTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    // Contraseña aleatoria: no se escribe en el código
    private val clave = UUID.randomUUID().toString()

    @BeforeEach
    fun crearUsuarios() {
        crearUsuario("admin.prueba", Rol.ADMIN)
        crearUsuario("operador.prueba", Rol.OPERADOR)
    }

    private fun crearUsuario(usuario: String, rol: Rol) {
        usuarioRepository.save(
            Usuario(
                nombre = usuario,
                usuario = usuario,
                contrasenaHash = passwordEncoder.encode(clave),
                rol = rol
            )
        )
    }

    private fun iniciarSesion(usuario: String): MockHttpSession =
        mockMvc.perform(formLogin().user(usuario).password(clave))
            .andExpect(authenticated())
            .andReturn().request.session as MockHttpSession

    // HU 1, prueba de aceptación 1: credenciales correctas
    @Test
    fun `con credenciales correctas redirige al catalogo y la sesion queda activa con su rol`() {
        val sesion = mockMvc.perform(formLogin().user("admin.prueba").password(clave))
            .andExpect(redirectedUrl("/productos"))
            .andExpect(authenticated().withUsername("admin.prueba").withRoles("ADMIN"))
            .andReturn().request.session as MockHttpSession

        mockMvc.get("/productos") { session = sesion }.andExpect {
            status { isOk() }
            view { name("productos/lista") }
        }
    }

    // HU 1, prueba de aceptación 2: contraseña incorrecta
    @Test
    fun `con contrasena incorrecta muestra el mensaje y no inicia sesion`() {
        val sesion = mockMvc.perform(formLogin().user("admin.prueba").password(UUID.randomUUID().toString()))
            .andExpect(redirectedUrl("/login?error"))
            .andExpect(unauthenticated())
            .andReturn().request.session as MockHttpSession

        mockMvc.get("/login?error") { session = sesion }.andExpect {
            status { isOk() }
            content { string(containsString("Usuario o contraseña incorrectos")) }
        }
        mockMvc.get("/productos") { session = sesion }.andExpect {
            status { is3xxRedirection() }
            redirectedUrlPattern("**/login")
        }
    }

    @Test
    fun `la pantalla de inicio de sesion no muestra avisos al entrar por primera vez`() {
        mockMvc.get("/login").andExpect {
            status { isOk() }
            content { string(containsString("Sistema de ventas e inventario")) }
            content { string(not(containsString("Usuario o contraseña incorrectos"))) }
            content { string(not(containsString("La sesión se cerró correctamente"))) }
        }
    }

    // HU 2, criterio de validación: "Salir" termina la sesión y regresa al inicio de sesión
    @Test
    fun `al salir termina la sesion, avisa y exige volver a autenticarse`() {
        val sesion = iniciarSesion("operador.prueba")
        mockMvc.get("/productos") { session = sesion }.andExpect {
            content { string(containsString("action=\"/logout\"")) }
            content { string(containsString(">Salir</button>")) }
        }

        mockMvc.perform(post("/logout").session(sesion).with(csrf()))
            .andExpect(redirectedUrl("/login?logout"))
            .andExpect(unauthenticated())
        assertTrue(sesion.isInvalid)

        mockMvc.get("/login?logout").andExpect {
            status { isOk() }
            content { string(containsString("La sesión se cerró correctamente")) }
        }
        mockMvc.get("/productos") { session = sesion }.andExpect {
            status { is3xxRedirection() }
            redirectedUrlPattern("**/login")
        }
    }

    @Test
    fun `sin sesion no se puede entrar a productos`() {
        mockMvc.get("/productos").andExpect {
            status { is3xxRedirection() }
            redirectedUrlPattern("**/login")
        }
    }

    @Test
    fun `la administradora ve Reportes en la barra`() {
        val sesion = iniciarSesion("admin.prueba")

        mockMvc.get("/productos") { session = sesion }.andExpect {
            content { string(containsString("href=\"/reportes\"")) }
        }
    }

    @Test
    fun `el operador no ve Reportes en la barra`() {
        val sesion = iniciarSesion("operador.prueba")

        mockMvc.get("/productos") { session = sesion }.andExpect {
            content { string(containsString("href=\"/ventas/nueva\"")) }
            content { string(not(containsString("href=\"/reportes\""))) }
        }
    }
}
