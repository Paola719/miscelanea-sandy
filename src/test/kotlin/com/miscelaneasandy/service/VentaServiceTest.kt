package com.miscelaneasandy.service

import com.miscelaneasandy.dto.PartidaVenta
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.model.StockInsuficienteException
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.model.Venta
import com.miscelaneasandy.repository.DetalleVentaRepository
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
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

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

    @Autowired
    private lateinit var detalleVentaRepository: DetalleVentaRepository

    @Autowired
    private lateinit var transacciones: PlatformTransactionManager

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

    // ---------- HU 9: actualizar el inventario al vender ----------

    @Test
    fun `al confirmar la venta cada producto disminuye en la cantidad vendida`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)
        val galletas = producto("Galletas Marías", "12.50", 8)

        vender(refresco to 3, galletas to 8)

        assertEquals(7, existencia(refresco))
        assertEquals(0, existencia(galletas))
    }

    // Prueba de aceptación 8
    @Test
    fun `pedir mas de lo que hay rechaza la venta con Stock insuficiente`() {
        val jabon = producto("Jabón Zote", "15.00", 2)

        val error = assertThrows(StockInsuficienteException::class.java) { vender(jabon to 3) }

        assertEquals("Stock insuficiente para Jabón Zote", error.message)
        assertEquals(2, existencia(jabon))
        assertEquals(0, ventaRepository.count())
    }

    @Test
    fun `si un producto no alcanza no se descuenta ningun otro`() {
        val refresco = producto("Coca Cola 600 ml", "18.00", 10)
        val jabon = producto("Jabón Zote", "15.00", 1)
        val galletas = producto("Galletas Marías", "12.50", 10)

        assertThrows(StockInsuficienteException::class.java) { vender(refresco to 3, jabon to 2, galletas to 4) }

        assertEquals(10, existencia(refresco))
        assertEquals(1, existencia(jabon))
        assertEquals(10, existencia(galletas))
        assertEquals(0, ventaRepository.count())
        assertEquals(0, detalleVentaRepository.count())
    }

    @Test
    fun `dos lineas del mismo producto no pueden pasar juntas la existencia`() {
        val jabon = producto("Jabón Zote", "15.00", 5)

        assertThrows(StockInsuficienteException::class.java) { vender(jabon to 3, jabon to 3) }

        assertEquals(5, existencia(jabon))
    }

    @Test
    fun `dos cajas a la vez no venden las mismas piezas`() {
        val jabon = producto("Jabón Zote", "15.00", 5)
        val primeraDescontada = CountDownLatch(1)
        val confirmarPrimera = CountDownLatch(1)

        // La primera caja descuenta las 5 piezas y todavía no confirma su transacción
        val primera = CompletableFuture.runAsync {
            TransactionTemplate(transacciones).executeWithoutResult {
                vender(jabon to 5)
                primeraDescontada.countDown()
                confirmarPrimera.await(10, TimeUnit.SECONDS)
            }
        }
        assertTrue(primeraDescontada.await(10, TimeUnit.SECONDS))

        // La segunda debe esperar a que termine la primera y leer la existencia ya descontada
        val segunda = CompletableFuture.supplyAsync { vender(jabon to 5) }
        try {
            assertThrows(TimeoutException::class.java) { segunda.get(500, TimeUnit.MILLISECONDS) }
        } finally {
            confirmarPrimera.countDown()
        }
        primera.get(10, TimeUnit.SECONDS)
        val error = assertThrows(ExecutionException::class.java) { segunda.get(10, TimeUnit.SECONDS) }

        assertTrue(error.cause is StockInsuficienteException, error.cause.toString())
        assertEquals(0, existencia(jabon))
        assertEquals(1, ventaRepository.count())
    }

    // ---------- HU 11: consultar el historial de ventas del día ----------

    private fun ventaGuardada(folio: String, fechaHora: LocalDateTime) =
        ventaRepository.save(Venta(folio = folio, fechaHora = fechaHora, usuario = cajero))

    @Test
    fun `las ventas del dia salen de la mas reciente a la mas antigua y sin las de otros dias`() {
        val hoy = LocalDate.now()
        ventaGuardada("V-MANANA", hoy.atTime(9, 15))
        ventaGuardada("V-TARDE", hoy.atTime(18, 40))
        ventaGuardada("V-AYER", hoy.minusDays(1).atTime(23, 59))
        ventaGuardada("V-INICIO", hoy.atStartOfDay())

        assertEquals(listOf("V-TARDE", "V-MANANA", "V-INICIO"), ventaService.ventasDelDia().map { it.folio })
    }
}
