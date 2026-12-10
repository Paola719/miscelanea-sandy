package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.model.Proveedor
import com.miscelaneasandy.model.Rol
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.EntradaMercanciaRepository
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.ProveedorRepository
import com.miscelaneasandy.repository.UsuarioRepository
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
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
import java.time.LocalDateTime

// HU 12: registrar entrada de mercancía
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EntradaTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var entradaRepository: EntradaMercanciaRepository

    @Autowired
    private lateinit var productoRepository: ProductoRepository

    @Autowired
    private lateinit var proveedorRepository: ProveedorRepository

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    private val administradora = user("admin.entradas").roles("ADMIN")
    private val operador = user("operador.entradas").roles("OPERADOR")

    private lateinit var usuario: Usuario
    private lateinit var refresco: Producto

    @BeforeEach
    fun preparar() {
        usuario = usuarioRepository.save(
            Usuario(nombre = "Admin de prueba", usuario = "admin.entradas", contrasenaHash = "sin-acceso", rol = Rol.ADMIN)
        )
        refresco = productoRepository.save(
            Producto(
                nombre = "Coca Cola 600 ml",
                categoria = categoriaRepository.findAllByOrderByNombreAsc().first(),
                precioCompra = BigDecimal("12.50"),
                precioVenta = BigDecimal("18.00"),
                stockActual = 8
            )
        )
    }

    @AfterEach
    fun limpiar() {
        entradaRepository.deleteAll()
        productoRepository.deleteAll()
        proveedorRepository.deleteAll()
        usuarioRepository.delete(usuario)
    }

    private fun registrar(cantidad: String, costo: String = "", proveedor: String = "") =
        mockMvc.post("/entradas/guardar") {
            with(administradora)
            with(csrf())
            param("idProducto", refresco.id.toString())
            param("cantidad", cantidad)
            param("costoUnitario", costo)
            param("idProveedor", proveedor)
        }

    private fun producto() = productoRepository.findById(refresco.id!!).get()

    @Test
    fun `la existencia sube exactamente lo registrado y queda guardada la entrada`() {
        val proveedor = proveedorRepository.save(Proveedor(nombre = "Distribuidora del Centro"))
        val antes = LocalDateTime.now().minusSeconds(1)

        registrar("24", costo = "11.75", proveedor = proveedor.id.toString()).andExpect {
            redirectedUrl("/entradas/nueva")
            flash { attribute("exito", "Entrada registrada: +24 de Coca Cola 600 ml. Existencia actual: 32") }
        }

        assertEquals(32, producto().stockActual)
        val entrada = entradaRepository.findAll().single()
        assertEquals(24, entrada.cantidad)
        assertEquals(BigDecimal("11.75"), entrada.costoUnitario)
        assertEquals(refresco.id, entrada.producto?.id)
        assertEquals(proveedor.id, entrada.proveedor?.id)
        assertEquals(usuario.id, entrada.usuario?.id)
        assert(entrada.fechaHora.isAfter(antes))
        // Un costo distinto no cambia el precio de compra del producto
        assertEquals(BigDecimal("12.50"), producto().precioCompra)
    }

    @Test
    fun `sin costo ni proveedor se usa el precio de compra del producto`() {
        registrar("5").andExpect { redirectedUrl("/entradas/nueva") }

        val entrada = entradaRepository.findAll().single()
        assertEquals(BigDecimal("12.50"), entrada.costoUnitario)
        assertNull(entrada.proveedor)
        assertEquals(13, producto().stockActual)
    }

    @Test
    fun `una cantidad invalida se rechaza con mensaje y no cambia nada`() {
        mapOf(
            "" to "La cantidad es obligatoria",
            "0" to "La cantidad debe ser mayor a cero",
            "-3" to "La cantidad debe ser mayor a cero",
            "2.5" to "La cantidad debe ser un número entero",
            "muchas" to "La cantidad debe ser un número entero",
            "100001" to "La cantidad no puede pasar de 100,000"
        ).forEach { (cantidad, mensaje) ->
            registrar(cantidad).andExpect {
                status { isOk() }
                view { name("entradas/nueva") }
                content { string(containsString(mensaje)) }
            }
        }

        assertEquals(0, entradaRepository.count())
        assertEquals(8, producto().stockActual)
    }

    @Test
    fun `un costo negativo se rechaza`() {
        registrar("5", costo = "-1").andExpect { content { string(containsString("El costo no puede ser negativo")) } }

        assertEquals(0, entradaRepository.count())
    }

    @Test
    fun `un producto dado de baja no recibe mercancia`() {
        productoRepository.save(producto().apply { activo = false })

        registrar("5").andExpect {
            model { attribute("error", "El producto Coca Cola 600 ml está dado de baja") }
        }

        assertEquals(0, entradaRepository.count())
        assertEquals(8, producto().stockActual)
    }

    @Test
    fun `el operador recibe 403 y no ve el enlace en el menu`() {
        mockMvc.get("/entradas/nueva") { with(operador) }.andExpect { status { isForbidden() } }
        mockMvc.post("/entradas/guardar") {
            with(operador)
            with(csrf())
            param("idProducto", refresco.id.toString())
            param("cantidad", "5")
        }.andExpect { status { isForbidden() } }
        assertEquals(8, producto().stockActual)

        mockMvc.get("/productos") { with(operador) }
            .andExpect { content { string(not(containsString("href=\"/entradas/nueva\""))) } }
        mockMvc.get("/productos") { with(administradora) }
            .andExpect { content { string(containsString("href=\"/entradas/nueva\"")) } }
    }
}
