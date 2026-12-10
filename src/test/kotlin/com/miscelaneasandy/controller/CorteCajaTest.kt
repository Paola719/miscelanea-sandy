package com.miscelaneasandy.controller

import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.model.Venta
import com.miscelaneasandy.repository.UsuarioRepository
import com.miscelaneasandy.repository.VentaRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

// HU 15: corte de caja
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CorteCajaTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var ventaRepository: VentaRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    private val administradora = user("admin.prueba").roles("ADMIN")
    private val operador = user("operador.prueba").roles("OPERADOR")
    private val hoy = LocalDate.now()

    private lateinit var cajero: Usuario

    @BeforeEach
    fun prepararCajero() {
        cajero = usuarioRepository.save(
            Usuario(nombre = "Cajero de prueba", usuario = "cajero.corte", contrasenaHash = "sin-acceso")
        )
    }

    private fun venta(folio: String, fechaHora: LocalDateTime, total: String, metodo: MetodoPago) =
        ventaRepository.save(
            Venta(folio = folio, fechaHora = fechaHora, usuario = cajero, total = BigDecimal(total), metodoPago = metodo)
        )

    private fun corte(consulta: String = "") =
        mockMvc.get("/ventas/corte$consulta") { with(administradora) }

    // Número de ventas, efectivo, tarjeta y total general, en el orden de la pantalla
    private fun cifras(html: String) =
        Regex("<dd[^>]*>([^<]*)</dd>").findAll(html).map { it.groupValues[1] }.toList()

    @Test
    fun `los totales coinciden con las ventas del dia por metodo de pago`() {
        venta("V-1", hoy.atStartOfDay(), "54.00", MetodoPago.EFECTIVO)
        venta("V-2", hoy.atTime(12, 30), "1200.50", MetodoPago.TARJETA)
        venta("V-3", hoy.atTime(23, 59, 59), "20.25", MetodoPago.EFECTIVO)
        venta("V-AYER", hoy.minusDays(1).atTime(23, 59, 59), "999.00", MetodoPago.EFECTIVO)
        venta("V-MANANA", hoy.plusDays(1).atStartOfDay(), "888.00", MetodoPago.TARJETA)

        val html = corte().andExpect {
            status { isOk() }
            view { name("ventas/corte") }
            content { string(not(containsString("No hay ventas registradas"))) }
        }.andReturn().response.contentAsString

        assertEquals(listOf("3", "$74.25", "$1,200.50", "$1,274.75"), cifras(html))
    }

    @Test
    fun `se puede consultar el corte de otra fecha`() {
        venta("V-HOY", hoy.atTime(10, 0), "50.00", MetodoPago.EFECTIVO)
        venta("V-AYER", hoy.minusDays(1).atTime(10, 0), "30.00", MetodoPago.TARJETA)

        val html = corte("?fecha=${hoy.minusDays(1)}").andExpect {
            content { string(containsString("value=\"${hoy.minusDays(1)}\"")) }
        }.andReturn().response.contentAsString

        assertEquals(listOf("1", "$0.00", "$30.00", "$30.00"), cifras(html))
    }

    @Test
    fun `sin ventas muestra ceros y un aviso`() {
        val html = corte().andExpect {
            status { isOk() }
            content { string(containsString("No hay ventas registradas en esta fecha.")) }
        }.andReturn().response.contentAsString

        assertEquals(listOf("0", "$0.00", "$0.00", "$0.00"), cifras(html))
    }

    @Test
    fun `una fecha invalida avisa y muestra el dia de hoy`() {
        corte("?fecha=ayer").andExpect {
            status { isOk() }
            content { string(containsString("La fecha no es válida; se muestra el día de hoy")) }
            content { string(containsString("value=\"$hoy\"")) }
        }
    }

    @Test
    fun `el operador recibe 403 y no ve el enlace en el menu`() {
        mockMvc.get("/ventas/corte") { with(operador) }.andExpect { status { isForbidden() } }
        mockMvc.get("/ventas/corte?fecha=$hoy") { with(operador) }.andExpect { status { isForbidden() } }

        mockMvc.get("/productos") { with(operador) }
            .andExpect { content { string(not(containsString("href=\"/ventas/corte\""))) } }
        mockMvc.get("/productos") { with(administradora) }
            .andExpect { content { string(containsString("href=\"/ventas/corte\"")) } }
    }
}
