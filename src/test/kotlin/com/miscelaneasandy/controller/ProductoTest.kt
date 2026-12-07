package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.request.RequestPostProcessor
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProductoTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var productoRepository: ProductoRepository

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    private val administradora = user("admin.prueba").roles("ADMIN")
    private val operador = user("operador.prueba").roles("OPERADOR")

    private lateinit var categoria: Categoria

    @BeforeEach
    fun prepararCategoria() {
        categoria = categoriaRepository.findAllByOrderByNombreAsc().first { it.nombre == "Bebidas" }
    }

    private fun datos(vararg cambios: Pair<String, String>): Map<String, String> =
        mapOf(
            "nombre" to "Refresco de cola 600 ml",
            "categoria" to categoria.id.toString(),
            "precioCompra" to "12.50",
            "precioVenta" to "18.00",
            "stockActual" to "24",
            "stockMinimo" to "5",
            "unidadMedida" to "pieza"
        ) + cambios

    private fun guardar(campos: Map<String, String>, quien: RequestPostProcessor = administradora): ResultActionsDsl =
        mockMvc.post("/productos/guardar") {
            with(quien)
            with(csrf())
            campos.forEach { (nombre, valor) -> param(nombre, valor) }
        }

    private fun catalogo(quien: RequestPostProcessor = administradora): ResultActionsDsl =
        mockMvc.get("/productos") { with(quien) }

    // ---------- HU 3: registrar un nuevo producto ----------

    // Prueba de aceptación 3
    @Test
    fun `con los datos completos el producto se guarda y aparece en el catalogo`() {
        mockMvc.get("/productos/nuevo") { with(administradora) }.andExpect {
            status { isOk() }
            view { name("productos/formulario") }
        }

        guardar(datos()).andExpect {
            redirectedUrl("/productos")
            flash { attribute("exito", "Producto guardado correctamente") }
        }

        val producto = productoRepository.findAll().single()
        assertEquals("Refresco de cola 600 ml", producto.nombre)
        assertEquals(categoria.id, producto.categoria?.id)
        assertEquals(BigDecimal("12.50"), producto.precioCompra)
        assertEquals(BigDecimal("18.00"), producto.precioVenta)
        assertEquals(24, producto.stockActual)
        assertTrue(producto.activo)
        catalogo().andExpect {
            content { string(containsString("Refresco de cola 600 ml")) }
            content { string(containsString("$18.00")) }
        }
    }

    // Prueba de aceptación 4
    @Test
    fun `sin nombre se rechaza el formulario y se senala el campo`() {
        guardar(datos("nombre" to "")).andExpect {
            status { isOk() }
            view { name("productos/formulario") }
            model { attributeHasFieldErrors("producto", "nombre") }
            content { string(containsString("El nombre es obligatorio")) }
        }

        assertEquals(0, productoRepository.count())
    }

    @Test
    fun `cada campo obligatorio vacio muestra su mensaje`() {
        val vacios = datos().mapValues { "" }

        guardar(vacios).andExpect {
            view { name("productos/formulario") }
            model {
                attributeHasFieldErrors(
                    "producto", "nombre", "categoria", "precioCompra", "precioVenta",
                    "stockActual", "stockMinimo", "unidadMedida"
                )
            }
            content { string(containsString("La categoría es obligatoria")) }
            content { string(containsString("El precio de compra es obligatorio")) }
            content { string(containsString("El precio de venta es obligatorio")) }
            content { string(containsString("La existencia es obligatoria")) }
            content { string(containsString("El stock mínimo es obligatorio")) }
            content { string(containsString("La unidad de medida es obligatoria")) }
        }

        assertEquals(0, productoRepository.count())
    }

    @Test
    fun `valores que no caben en la base de datos se rechazan con un mensaje`() {
        guardar(datos("nombre" to "a".repeat(121), "precioCompra" to "abc", "precioVenta" to "123456789.00"))
            .andExpect {
                status { isOk() }
                model { attributeHasFieldErrors("producto", "nombre", "precioCompra", "precioVenta") }
                content { string(containsString("Escribe el precio de compra con números")) }
            }

        assertEquals(0, productoRepository.count())
    }

    @Test
    fun `el operador consulta el catalogo pero no ve el boton de alta`() {
        catalogo(operador).andExpect {
            status { isOk() }
            content { string(not(containsString("Nuevo producto"))) }
        }
        catalogo().andExpect { content { string(containsString("Nuevo producto")) } }
    }

    @Test
    fun `el operador no puede registrar productos`() {
        mockMvc.get("/productos/nuevo") { with(operador) }.andExpect { status { isForbidden() } }
        guardar(datos(), operador).andExpect { status { isForbidden() } }

        assertEquals(0, productoRepository.count())
    }
}
