package com.miscelaneasandy.service

import com.miscelaneasandy.dto.PartidaVenta
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.UsuarioRepository
import com.miscelaneasandy.repository.VentaRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal

// Sin @Transactional: cada venta hace su propio commit o rollback, como en la tienda
@SpringBootTest
@ActiveProfiles("test")
class VentaServiceTest {

    @Autowired
    private lateinit var ventaService: VentaService

    @Autowired
    private lateinit var productoRepository: ProductoRepository

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    @Autowired
    private lateinit var ventaRepository: VentaRepository

    private lateinit var cajero: Usuario

    @BeforeEach
    fun prepararCajero() {
        cajero = usuarioRepository.save(
            Usuario(nombre = "Cajero de prueba", usuario = "cajero.servicio", contrasenaHash = "sin-acceso")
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

    private fun vender(vararg lineas: Pair<Producto, Int>) =
        ventaService.registrarVenta(
            cajero, lineas.map { PartidaVenta(it.first.id!!, it.second) }, MetodoPago.EFECTIVO
        )

    private fun existencia(producto: Producto) = productoRepository.findById(producto.id!!).get().stockActual

    // ---------- HU 8: registrar una venta ----------

    // Prueba de aceptación 7
    @Test
    fun `vender 3 de 32 piezas genera folio, deja 29 y cobra cantidad por precio`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 32)

        val venta = vender(refresco to 3)

        assertTrue(Regex("V-\\d{17}").matches(venta.folio), venta.folio)
        assertEquals(29, existencia(refresco))
        assertEquals(BigDecimal("54.00"), venta.total)
        assertEquals(BigDecimal("54.00"), ventaRepository.findById(venta.id!!).get().total)
    }

    @Test
    fun `cada venta tiene un folio distinto`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 32)

        assertNotEquals(vender(refresco to 1).folio, vender(refresco to 1).folio)
    }

    // Prueba de aceptación 9
    @Test
    fun `con tres productos el total es la suma de los subtotales`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)
        val galletas = producto("Galletas Marías", "12.50", 10)
        val jabon = producto("Jabón Zote", "15.00", 10)

        val venta = vender(refresco to 3, galletas to 2, jabon to 1)

        val subtotales = venta.detalles.map { it.subtotal }
        assertEquals(listOf(BigDecimal("54.00"), BigDecimal("25.00"), BigDecimal("15.00")), subtotales)
        assertEquals(subtotales.fold(BigDecimal.ZERO, BigDecimal::add), venta.total)
        assertEquals(BigDecimal("94.00"), venta.total)
    }

    @Test
    fun `no se registra una venta sin productos`() {
        val error = assertThrows(IllegalArgumentException::class.java) { vender() }

        assertEquals("La venta debe incluir al menos un producto", error.message)
        assertEquals(0, ventaRepository.count())
    }

    @Test
    fun `no se vende un producto dado de baja`() {
        val jabon = producto("Jabón Zote", "15.00", 10, activo = false)

        assertThrows(IllegalArgumentException::class.java) { vender(jabon to 1) }

        assertEquals(10, existencia(jabon))
        assertEquals(0, ventaRepository.count())
    }
}
