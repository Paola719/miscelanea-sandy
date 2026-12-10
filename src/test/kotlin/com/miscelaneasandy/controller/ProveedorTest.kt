package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Proveedor
import com.miscelaneasandy.repository.ProveedorRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.transaction.annotation.Transactional

// HU 13: administrar proveedores
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProveedorTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var proveedorRepository: ProveedorRepository

    private val administradora = user("admin.prueba").roles("ADMIN")
    private val operador = user("operador.prueba").roles("OPERADOR")

    private fun guardar(nombre: String, telefono: String = "", direccion: String = "", id: Long? = null) =
        mockMvc.post("/proveedores/guardar") {
            with(administradora)
            with(csrf())
            if (id != null) param("id", id.toString())
            param("nombre", nombre)
            param("telefono", telefono)
            param("direccion", direccion)
        }

    private fun listado() = mockMvc.get("/proveedores") { with(administradora) }

    @Test
    fun `el alta solo con nombre se guarda y aparece en el listado`() {
        guardar("  Distribuidora del Centro  ").andExpect {
            redirectedUrl("/proveedores")
            flash { attribute("exito", "Proveedor guardado correctamente") }
        }

        val proveedor = proveedorRepository.findAll().single()
        assertEquals("Distribuidora del Centro", proveedor.nombre)
        assertNull(proveedor.telefono)
        assertNull(proveedor.direccion)
        listado().andExpect {
            status { isOk() }
            view { name("proveedores/lista") }
            content { string(containsString("Distribuidora del Centro")) }
        }
    }

    @Test
    fun `un nombre vacio se rechaza con mensaje`() {
        listOf("", "   ").forEach { nombre ->
            guardar(nombre, telefono = "5551234567").andExpect {
                status { isOk() }
                view { name("proveedores/formulario") }
                content { string(containsString("El nombre es obligatorio")) }
            }
        }

        assertEquals(0, proveedorRepository.count())
    }

    @Test
    fun `un telefono demasiado largo se rechaza`() {
        guardar("Lala", telefono = "1234567890123456").andExpect {
            content { string(containsString("El teléfono admite hasta 15 caracteres")) }
        }

        assertEquals(0, proveedorRepository.count())
    }

    @Test
    fun `un proveedor editado se refleja en el listado`() {
        val id = proveedorRepository.save(Proveedor(nombre = "Bimbo", telefono = "5550000000")).id!!

        mockMvc.get("/proveedores/$id/editar") { with(administradora) }
            .andExpect { content { string(containsString("value=\"Bimbo\"")) } }
        guardar("Bimbo Sucursal Norte", telefono = "5559999999", direccion = "Av. Juárez 10", id = id)
            .andExpect { redirectedUrl("/proveedores") }

        assertEquals(1, proveedorRepository.count())
        listado().andExpect {
            content { string(containsString("Bimbo Sucursal Norte")) }
            content { string(containsString("5559999999")) }
            content { string(containsString("Av. Juárez 10")) }
            content { string(not(containsString("5550000000"))) }
        }
    }

    @Test
    fun `un proveedor inexistente avisa y regresa al listado`() {
        mockMvc.get("/proveedores/9999/editar") { with(administradora) }.andExpect {
            redirectedUrl("/proveedores")
            flash { attribute("error", "Proveedor no encontrado") }
        }
    }

    @Test
    fun `el operador recibe 403 y no ve el enlace en el menu`() {
        listOf("/proveedores", "/proveedores/nuevo").forEach { ruta ->
            mockMvc.get(ruta) { with(operador) }.andExpect { status { isForbidden() } }
        }
        mockMvc.post("/proveedores/guardar") {
            with(operador)
            with(csrf())
            param("nombre", "Intruso")
        }.andExpect { status { isForbidden() } }
        assertEquals(0, proveedorRepository.count())

        mockMvc.get("/productos") { with(operador) }
            .andExpect { content { string(not(containsString("href=\"/proveedores\""))) } }
        mockMvc.get("/productos") { with(administradora) }
            .andExpect { content { string(containsString("href=\"/proveedores\"")) } }
    }
}
