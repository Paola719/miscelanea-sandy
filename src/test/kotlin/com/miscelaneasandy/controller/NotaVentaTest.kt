package com.miscelaneasandy.controller

import com.miscelaneasandy.dto.PartidaVenta
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.model.Venta
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.UsuarioRepository
import com.miscelaneasandy.repository.VentaRepository
import com.miscelaneasandy.service.VentaService
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.AfterEach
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
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

// HU 14: emitir nota de venta. Sin @Transactional: así se comprueba que la nota carga sus líneas
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotaVentaTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var ventaService: VentaService

    @Autowired
    private lateinit var ventaRepository: VentaRepository

    @Autowired
    private lateinit var productoRepository: ProductoRepository

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    private val operador = user("cajero.nota").roles("OPERADOR")
    private val administradora = user("admin.prueba").roles("ADMIN")

    private lateinit var cajero: Usuario

    @BeforeEach
    fun prepararCajero() {
        cajero = usuarioRepository.save(
            Usuario(nombre = "Cajero de prueba", usuario = "cajero.nota", contrasenaHash = "sin-acceso")
        )
    }

    @AfterEach
    fun limpiar() {
        ventaRepository.deleteAll()
        productoRepository.deleteAll()
        usuarioRepository.delete(cajero)
    }

    private fun producto(nombre: String, precio: String): Producto =
        productoRepository.save(
            Producto(
                nombre = nombre,
                categoria = categoriaRepository.findAllByOrderByNombreAsc().first(),
                precioCompra = BigDecimal("1.00"),
                precioVenta = BigDecimal(precio),
                stockActual = 20
            )
        )

    private fun vender(): Venta {
        val refresco = producto("Coca Cola 600 ml", "18.00")
        val galletas = producto("Galletas Marías", "12.50")
        return ventaService.registrarVenta(
            cajero, listOf(PartidaVenta(refresco.id!!, 3), PartidaVenta(galletas.id!!, 2)), MetodoPago.TARJETA
        )
    }

    @Test
    fun `la nota muestra los mismos datos que la venta`() {
        val venta = vender()

        val html = mockMvc.get("/ventas/${venta.id}/nota") { with(operador) }.andExpect {
            status { isOk() }
            view { name("ventas/nota") }
        }.andReturn().response.contentAsString

        val datos = Regex("<dd[^>]*>([^<]*)</dd>").findAll(html).map { it.groupValues[1] }.toList()
        val fecha = venta.fechaHora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        assertEquals(listOf(venta.folio, fecha, "cajero.nota", "Tarjeta"), datos)

        val renglones = html.substringAfter("<tbody>").substringBefore("</tbody>")
        val celdas = Regex("<td[^>]*>([^<]*)</td>").findAll(renglones).map { it.groupValues[1] }.toList()
        assertEquals(
            listOf(
                "Coca Cola 600 ml", "3", "$18.00", "$54.00",
                "Galletas Marías", "2", "$12.50", "$25.00"
            ),
            celdas
        )
        assertTrue(html.contains("$79.00"))
        assertTrue(html.contains("onclick=\"window.print()\""))
    }

    @Test
    fun `la nota conserva el precio cobrado aunque el producto cambie de precio`() {
        val venta = vender()
        productoRepository.saveAll(productoRepository.findAll().onEach { it.precioVenta = BigDecimal("99.00") })

        mockMvc.get("/ventas/${venta.id}/nota") { with(administradora) }.andExpect {
            status { isOk() }
            content { string(containsString("$18.00")) }
            content { string(containsString("$79.00")) }
        }
    }

    @Test
    fun `una venta inexistente muestra una pagina de error en espanol`() {
        listOf(operador, administradora).forEach { quien ->
            mockMvc.get("/ventas/999999/nota") { with(quien) }.andExpect {
                status { isNotFound() }
                view { name("ventas/nota-no-encontrada") }
                content { string(containsString("No encontramos esa venta")) }
            }
        }
    }

    @Test
    fun `despues de registrar una venta se ofrece ver su nota`() {
        val refresco = producto("Coca Cola 600 ml", "18.00")

        val flash = mockMvc.post("/ventas/registrar") {
            with(operador)
            with(csrf())
            param("partidas[0].idProducto", refresco.id.toString())
            param("partidas[0].cantidad", "1")
            param("metodoPago", "EFECTIVO")
        }.andReturn().flashMap
        val id = ventaRepository.findAll().single().id

        mockMvc.get("/ventas/nueva") {
            with(operador)
            flash.forEach { (nombre, valor) -> flashAttr(nombre as String, valor!!) }
        }.andExpect {
            content { string(containsString("href=\"/ventas/$id/nota\"")) }
            content { string(containsString("Ver nota")) }
        }
    }

    @Test
    fun `desde las ventas del dia se abre la nota de cada venta`() {
        val venta = vender()

        mockMvc.get("/ventas/hoy") { with(administradora) }
            .andExpect { content { string(containsString("href=\"/ventas/${venta.id}/nota\"")) } }
    }

    @Test
    fun `sin sesion la nota lleva al inicio de sesion`() {
        mockMvc.get("/ventas/1/nota").andExpect { redirectedUrlPattern("**/login") }
    }
}
