package com.miscelaneasandy.controller

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

// El sistema debe verse completo sin internet: estilos, scripts e íconos salen de la propia app
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecursosLocalesTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    private val enlaces = Regex("(?:href|src)=\"([^\"]+)\"")

    private fun recursosDe(ruta: String): List<String> {
        val html = mockMvc.get(ruta).andReturn().response.contentAsString
        return enlaces.findAll(html).map { it.groupValues[1] }.toList()
    }

    @Test
    fun `los recursos de la pantalla de inicio de sesion cargan sin sesion`() {
        val recursos = recursosDe("/login").filter { it.endsWith(".css") || it.endsWith(".js") }
        assertEquals(4, recursos.size)

        val fuenteDeIconos = "/webjars/bootstrap-icons/font/fonts/bootstrap-icons.woff2"
        (recursos + fuenteDeIconos + "/webjars/bootstrap/js/bootstrap.bundle.min.js").forEach {
            mockMvc.get(it).andExpect { status { isOk() } }
        }
    }

    @Test
    @WithMockUser(roles = ["ADMIN"])
    fun `ninguna pantalla apunta a direcciones externas`() {
        val recursos = recursosDe("/login") + recursosDe("/productos") + recursosDe("/ventas/nueva") +
            recursosDe("/ventas/hoy")

        assertFalse(recursos.any { it.startsWith("http") || it.startsWith("//") }, recursos.toString())
    }
}
