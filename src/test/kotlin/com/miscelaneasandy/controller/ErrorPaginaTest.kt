package com.miscelaneasandy.controller

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

// MockMvc no reenvía a /error como lo hace el contenedor, así que se prueba en dos pasos:
// (el estado 403 se conserva en la respuesta de /error; el navegador pide text/html)
// 1) el OPERADOR recibe 403 en /ventas/hoy; 2) /error con ese estado muestra la página en español.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorPaginaTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private val operador = user("operador.prueba").roles("OPERADOR")

    @Test
    fun `un operador recibe 403 en las ventas del dia`() {
        mockMvc.get("/ventas/hoy") { with(operador) }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `la pagina 403 esta en espanol y no es la de Spring`() {
        mockMvc.get("/error") {
            with(operador)
            accept = MediaType.TEXT_HTML
            requestAttr("jakarta.servlet.error.status_code", 403)
        }.andExpect {
            status { isForbidden() }
            content {
                string(containsString("Acceso denegado"))
                string(containsString("No tienes permiso para ver esta sección. Esta pantalla es solo para administradores."))
                string(containsString("Volver al catálogo"))
                string(not(containsString("Whitelabel")))
            }
        }
    }

    @Test
    fun `la pagina de error es publica y no redirige al login`() {
        mockMvc.get("/error") {
            accept = MediaType.TEXT_HTML
            requestAttr("jakarta.servlet.error.status_code", 403)
        }.andExpect {
                status { isForbidden() }
                content { string(containsString("Acceso denegado")) }
            }
    }

    @Test
    fun `la pagina 404 esta en espanol`() {
        mockMvc.get("/error") {
            with(operador)
            accept = MediaType.TEXT_HTML
            requestAttr("jakarta.servlet.error.status_code", 404)
        }.andExpect {
            content {
                string(containsString("Página no encontrada"))
                string(not(containsString("Whitelabel")))
            }
        }
    }
}
