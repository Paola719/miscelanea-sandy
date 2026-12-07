package com.miscelaneasandy.controller

import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.UsuarioRepository
import com.miscelaneasandy.repository.VentaRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.text.MatchesPattern.matchesPattern
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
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
import java.math.BigDecimal

// Sin @Transactional: cada petición hace su propio commit o rollback, como en la tienda
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VentaTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var productoRepository: ProductoRepository

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    @Autowired
    private lateinit var ventaRepository: VentaRepository

    private val operador = user("cajero.controlador").roles("OPERADOR")

    private lateinit var cajero: Usuario

    @BeforeEach
    fun prepararCajero() {
        cajero = usuarioRepository.save(
            Usuario(nombre = "Cajero de prueba", usuario = "cajero.controlador", contrasenaHash = "sin-acceso")
        )
    }

    @AfterEach
    fun limpiar() {
        ventaRepository.deleteAll()
        productoRepository.deleteAll()
        usuarioRepository.delete(cajero)
    }

    private fun producto(nombre: String, precio: String, existencia: Int, activo: Boolean = true): Producto =
        productoRepository.save(
            Producto(
                nombre = nombre,
                categoria = categoriaRepository.findAllByOrderByNombreAsc().first(),
                precioCompra = BigDecimal("1.00"),
                precioVenta = BigDecimal(precio),
                stockActual = existencia,
                activo = activo
            )
        )

    private fun puntoDeVenta(): ResultActionsDsl = mockMvc.get("/ventas/nueva") { with(operador) }

    private fun registrar(vararg lineas: Pair<Producto, Any>, extra: Map<String, String> = emptyMap()) =
        mockMvc.post("/ventas/registrar") {
            with(operador)
            with(csrf())
            lineas.forEachIndexed { i, (producto, cantidad) ->
                param("partidas[$i].idProducto", producto.id.toString())
                param("partidas[$i].cantidad", cantidad.toString())
            }
            (mapOf("metodoPago" to "EFECTIVO") + extra).forEach { (nombre, valor) -> param(nombre, valor) }
        }

    private fun existencia(producto: Producto) = productoRepository.findById(producto.id!!).get().stockActual

    private fun ResultActionsDsl.rechazadaCon(mensaje: String) {
        andExpect {
            redirectedUrl("/ventas/nueva")
            flash { attribute("error", mensaje) }
        }
        assertEquals(0, ventaRepository.count())
    }

    // ---------- HU 8: registrar una venta ----------

    @Test
    fun `el punto de venta ofrece solo productos activos y con existencia`() {
        producto("Coca Cola 600 ml", "18.00", 32)
        producto("Galletas agotadas", "12.50", 0)
        producto("Jabón dado de baja", "15.00", 10, activo = false)

        puntoDeVenta().andExpect {
            status { isOk() }
            view { name("ventas/nueva") }
            content { string(containsString("Coca Cola 600 ml")) }
            content { string(containsString("data-precio=\"18.00\"")) }
            content { string(containsString("Registrar venta")) }
            content { string(containsString("Efectivo")) }
            content { string(containsString("Tarjeta")) }
            content { string(not(containsString("Galletas agotadas"))) }
            content { string(not(containsString("Jabón dado de baja"))) }
        }
    }

    // Prueba de aceptación 7
    @Test
    fun `al registrar la venta se muestra el folio, el total y baja la existencia`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 32)

        val resultado = registrar(refresco to 3).andExpect { redirectedUrl("/ventas/nueva") }.andReturn()

        val venta = ventaRepository.findAll().single()
        val mensaje = "Venta ${venta.folio} registrada. Total: $54.00"
        assertEquals(mensaje, resultado.flashMap["exito"])
        assertEquals(29, existencia(refresco))
        assertEquals(MetodoPago.EFECTIVO, venta.metodoPago)
        mockMvc.get("/ventas/nueva") {
            with(operador)
            flashAttr("exito", mensaje)
        }.andExpect { content { string(containsString(venta.folio)) } }
    }

    // Prueba de aceptación 9
    @Test
    fun `el total lo calcula el servidor como suma de los subtotales`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)
        val galletas = producto("Galletas Marías", "12.50", 10)
        val jabon = producto("Jabón Zote", "15.00", 10)

        // Un total enviado desde el navegador no se toma en cuenta
        val resultado = registrar(
            refresco to 3, galletas to 2, jabon to 1,
            extra = mapOf("total" to "1.00", "metodoPago" to "TARJETA")
        ).andReturn()

        val venta = ventaRepository.findAll().single()
        assertEquals(BigDecimal("94.00"), venta.total)
        assertEquals(MetodoPago.TARJETA, venta.metodoPago)
        assertEquals("Venta ${venta.folio} registrada. Total: $94.00", resultado.flashMap["exito"])
    }

    @Test
    fun `una venta sin productos no se registra`() {
        registrar().rechazadaCon("La venta debe incluir al menos un producto")
    }

    @Test
    fun `una linea con cantidad cero rechaza la venta completa`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)
        val jabon = producto("Jabón Zote", "15.00", 10)

        registrar(refresco to 2, jabon to 0).rechazadaCon("La cantidad debe ser mayor a cero")

        assertEquals(10, existencia(refresco))
    }

    @Test
    fun `una cantidad que no es numero muestra un mensaje`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)

        registrar(refresco to "dos").rechazadaCon("Revisa la venta: las cantidades deben ser números enteros")
    }

    @Test
    fun `un producto dado de baja no se vende aunque se envie en el formulario`() {
        val jabon = producto("Jabón Zote", "15.00", 10, activo = false)

        registrar(jabon to 1).rechazadaCon("El producto Jabón Zote está dado de baja")
    }

    // ---------- HU 9: actualizar el inventario al vender ----------

    // Prueba de aceptación 8
    @Test
    fun `sin existencia suficiente se muestra Stock insuficiente y no se guarda nada`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)
        val jabon = producto("Jabón Zote", "15.00", 2)

        val resultado = registrar(refresco to 3, jabon to 5, extra = mapOf("metodoPago" to "TARJETA"))
        resultado.rechazadaCon("Stock insuficiente para Jabón Zote")

        assertEquals(10, existencia(refresco))
        assertEquals(2, existencia(jabon))

        // La pantalla muestra el mensaje y conserva la venta capturada y el método de pago
        val flash = resultado.andReturn().flashMap
        mockMvc.get("/ventas/nueva") {
            with(operador)
            flash.forEach { (nombre, valor) -> flashAttr(nombre as String, valor!!) }
        }.andExpect {
            content { string(containsString("Stock insuficiente para Jabón Zote")) }
            content { string(containsString("data-id=\"${refresco.id}\" data-cantidad=\"3\"")) }
            content { string(containsString("data-id=\"${jabon.id}\" data-cantidad=\"5\"")) }
            content { string(matchesPattern("(?s).*value=\"TARJETA\"\\s+selected.*")) }
        }
    }

    @Test
    fun `despues de una venta registrada la pantalla queda vacia`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)

        registrar(refresco to 1).andExpect { flash { attributeCount(1) } }

        puntoDeVenta().andExpect { content { string(not(containsString("partida-previa"))) } }
    }
}
