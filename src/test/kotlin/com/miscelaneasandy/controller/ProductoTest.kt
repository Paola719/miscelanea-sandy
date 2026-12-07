package com.miscelaneasandy.controller

import com.miscelaneasandy.dto.PartidaVenta
import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.model.Proveedor
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.ProveedorRepository
import com.miscelaneasandy.repository.UsuarioRepository
import com.miscelaneasandy.repository.VentaRepository
import com.miscelaneasandy.service.VentaService
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasProperty
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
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

    @Autowired
    private lateinit var proveedorRepository: ProveedorRepository

    @Autowired
    private lateinit var usuarioRepository: UsuarioRepository

    @Autowired
    private lateinit var ventaRepository: VentaRepository

    @Autowired
    private lateinit var ventaService: VentaService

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

    private fun productoExistente(activo: Boolean = true): Producto =
        productoRepository.save(
            Producto(
                nombre = "Jabón de barra",
                categoria = categoria,
                proveedor = proveedorRepository.save(Proveedor(nombre = "Distribuidora Centro")),
                precioCompra = BigDecimal("8.00"),
                precioVenta = BigDecimal("11.00"),
                stockActual = 10,
                activo = activo
            )
        )

    private fun cambiosDe(producto: Producto, vararg cambios: Pair<String, String>) =
        datos("id" to producto.id.toString(), "nombre" to "Jabón de barra 200 g", *cambios)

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

    // ---------- HU 4: editar un producto ----------

    @Test
    fun `los cambios se guardan y se reflejan en el catalogo`() {
        val producto = productoExistente()
        mockMvc.get("/productos/${producto.id}/editar") { with(administradora) }.andExpect {
            status { isOk() }
            content { string(containsString("Editar producto")) }
            content { string(containsString("value=\"Jab&oacute;n de barra\"")) }
        }

        guardar(cambiosDe(producto, "precioVenta" to "13.50", "stockMinimo" to "3", "stockActual" to "7"))
            .andExpect { redirectedUrl("/productos") }

        val guardado = productoRepository.findAll().single()
        assertEquals("Jabón de barra 200 g", guardado.nombre)
        assertEquals(BigDecimal("13.50"), guardado.precioVenta)
        assertEquals(3, guardado.stockMinimo)
        assertEquals(7, guardado.stockActual)
        catalogo().andExpect {
            content { string(containsString("Jabón de barra 200 g")) }
            content { string(containsString("$13.50")) }
        }
    }

    @Test
    fun `al editar se conservan el proveedor y el estado aunque se envien otros`() {
        val producto = productoExistente()

        guardar(cambiosDe(producto, "activo" to "false")).andExpect { redirectedUrl("/productos") }

        val guardado = productoRepository.findById(producto.id!!).get()
        assertEquals("Distribuidora Centro", guardado.proveedor?.nombre)
        assertTrue(guardado.activo)
    }

    @Test
    fun `con un campo obligatorio vacio no se guarda y se senala el campo`() {
        val producto = productoExistente()

        guardar(cambiosDe(producto, "precioVenta" to "")).andExpect {
            view { name("productos/formulario") }
            model { attributeHasFieldErrors("producto", "precioVenta") }
            content { string(containsString("El precio de venta es obligatorio")) }
            content { string(containsString("Editar producto")) }
        }

        val sinCambios = productoRepository.findById(producto.id!!).get()
        assertEquals("Jabón de barra", sinCambios.nombre)
        assertEquals(BigDecimal("11.00"), sinCambios.precioVenta)
    }

    @Test
    fun `un producto dado de baja no se puede editar ni reactivar`() {
        val producto = productoExistente(activo = false)
        mockMvc.get("/productos/${producto.id}/editar") { with(administradora) }.andExpect {
            redirectedUrl("/productos")
            flash { attribute("error", "Producto no encontrado") }
        }

        guardar(cambiosDe(producto)).andExpect {
            redirectedUrl("/productos")
            flash { attribute("error", "Producto no encontrado") }
        }

        val sinCambios = productoRepository.findById(producto.id!!).get()
        assertEquals("Jabón de barra", sinCambios.nombre)
        assertFalse(sinCambios.activo)
    }

    @Test
    fun `el operador no ve el boton Editar ni puede editar`() {
        val producto = productoExistente()
        val enlace = "href=\"/productos/${producto.id}/editar\""
        catalogo().andExpect { content { string(containsString(enlace)) } }
        catalogo(operador).andExpect { content { string(not(containsString(enlace))) } }

        mockMvc.get("/productos/${producto.id}/editar") { with(operador) }.andExpect { status { isForbidden() } }
        guardar(cambiosDe(producto), operador).andExpect { status { isForbidden() } }

        assertEquals("Jabón de barra", productoRepository.findById(producto.id!!).get().nombre)
    }

    // ---------- HU 5: dar de baja un producto (baja lógica) ----------

    private fun darDeBaja(producto: Producto, quien: RequestPostProcessor = administradora): ResultActionsDsl =
        mockMvc.post("/productos/${producto.id}/baja") {
            with(quien)
            with(csrf())
        }

    private fun vender(producto: Producto) =
        ventaService.registrarVenta(
            usuarioRepository.save(
                // El hash no importa: esta prueba no inicia sesión
                Usuario(nombre = "Cajera", usuario = "cajera.prueba", contrasenaHash = "sin-uso")
            ),
            listOf(PartidaVenta(producto.id!!, 2)),
            MetodoPago.EFECTIVO
        )

    @Test
    fun `la baja es logica y el producto deja de aparecer en el catalogo`() {
        val producto = productoExistente()
        catalogo().andExpect { content { string(containsString("Jabón de barra")) } }

        darDeBaja(producto).andExpect {
            redirectedUrl("/productos")
            flash { attribute("exito", "Producto dado de baja") }
        }

        assertEquals(1, productoRepository.count())
        assertFalse(productoRepository.findById(producto.id!!).get().activo)
        catalogo().andExpect { content { string(not(containsString("Jabón de barra"))) } }
        catalogo(operador).andExpect { content { string(not(containsString("Jabón de barra"))) } }
    }

    @Test
    fun `las ventas anteriores se conservan y el producto ya no se puede vender`() {
        val producto = productoExistente()
        val venta = vender(producto)

        darDeBaja(producto)

        val detalle = ventaRepository.findById(venta.id!!).get().detalles.single()
        assertEquals(producto.id, detalle.producto?.id)
        assertEquals(BigDecimal("22.00"), detalle.subtotal)
        assertThrows(IllegalArgumentException::class.java) {
            ventaService.registrarVenta(venta.usuario!!, listOf(PartidaVenta(producto.id!!, 1)), MetodoPago.EFECTIVO)
        }
    }

    @Test
    fun `el catalogo pide confirmacion antes de dar de baja`() {
        val producto = productoExistente()

        catalogo().andExpect {
            // El botón de la fila solo abre la confirmación; el envío está dentro de ella
            content { string(containsString("data-bs-target=\"#baja-${producto.id}\"")) }
            content { string(containsString("id=\"baja-${producto.id}\"")) }
            content { string(containsString("¿Quieres dar de baja")) }
            content { string(containsString("action=\"/productos/${producto.id}/baja\"")) }
        }
    }

    @Test
    fun `dar de baja un producto que no existe avisa sin fallar`() {
        mockMvc.post("/productos/999999/baja") {
            with(administradora)
            with(csrf())
        }.andExpect {
            redirectedUrl("/productos")
            flash { attribute("error", "Producto no encontrado") }
        }
    }

    @Test
    fun `el operador no ve el boton Dar de baja ni puede darlo de baja`() {
        val producto = productoExistente()
        catalogo(operador).andExpect {
            content { string(containsString("Jabón de barra")) }
            content { string(not(containsString("Dar de baja"))) }
            content { string(not(containsString("/baja"))) }
        }

        darDeBaja(producto, operador).andExpect { status { isForbidden() } }

        assertTrue(productoRepository.findById(producto.id!!).get().activo)
    }

    // ---------- HU 6: consultar el catálogo con buscador ----------

    private fun crearProductos(vararg nombres: String): List<Producto> =
        nombres.map {
            productoRepository.save(
                Producto(
                    nombre = it,
                    categoria = categoria,
                    precioCompra = BigDecimal("10.00"),
                    precioVenta = BigDecimal("15.00")
                )
            )
        }

    private fun buscar(texto: String, quien: RequestPostProcessor = administradora): ResultActionsDsl =
        mockMvc.get("/productos") {
            with(quien)
            param("q", texto)
        }

    private fun ResultActionsDsl.muestra(vararg nombres: String) {
        andExpect {
            status { isOk() }
            model { attribute("productos", contains<Any>(*nombres.map { hasProperty<Any>("nombre", equalTo(it)) }.toTypedArray())) }
        }
    }

    // Prueba de aceptación 5
    @Test
    fun `buscar COCA muestra solo los productos que contienen coca sin distinguir mayusculas`() {
        crearProductos("Coca-Cola 600 ml", "Galletas de coco", "Refresco COCA light")

        buscar("COCA").muestra("Coca-Cola 600 ml", "Refresco COCA light")
        buscar("COCA").andExpect { content { string(not(containsString("Galletas de coco"))) } }
        buscar("coca", operador).muestra("Coca-Cola 600 ml", "Refresco COCA light")
    }

    // Prueba de aceptación 6
    @Test
    fun `sin coincidencias no muestra productos y avisa`() {
        crearProductos("Coca-Cola 600 ml")

        buscar("xyz").andExpect {
            model { attribute("productos", emptyList<Producto>()) }
            content { string(containsString("No se encontraron productos que coincidan con &quot;xyz&quot;")) }
            content { string(not(containsString("Coca-Cola"))) }
            content { string(not(containsString("Aún no hay productos"))) }
        }
    }

    @Test
    fun `la busqueda se conserva en los enlaces de editar, cancelar y dar de baja`() {
        val producto = crearProductos("Coca & Cola").single()
        val filtros = "?q=coca%20%26"

        buscar("coca &").andExpect {
            content { string(containsString("href=\"/productos/${producto.id}/editar$filtros\"")) }
            content { string(containsString("action=\"/productos/${producto.id}/baja$filtros\"")) }
        }
        mockMvc.get("/productos/${producto.id}/editar") {
            with(administradora)
            param("q", "coca &")
        }.andExpect {
            content { string(containsString("action=\"/productos/guardar$filtros\"")) }
            content { string(containsString("href=\"/productos$filtros\"")) }
        }
    }

    @Test
    fun `despues de editar o dar de baja se regresa a la misma busqueda`() {
        val producto = crearProductos("Coca-Cola 600 ml").single()

        guardar(datos("id" to producto.id.toString(), "q" to "coca"))
            .andExpect { redirectedUrl("/productos?q=coca") }
        guardar(datos("nombre" to "Agua 1 L", "q" to "coca"))
            .andExpect { redirectedUrl("/productos") }
        mockMvc.post("/productos/${producto.id}/baja") {
            with(administradora)
            with(csrf())
            param("q", "coca")
        }.andExpect { redirectedUrl("/productos?q=coca") }
    }

    // ---------- HU 7: clasificar productos por categoría ----------

    private fun categoriaLlamada(nombre: String): Categoria =
        categoriaRepository.findAllByOrderByNombreAsc().first { it.nombre == nombre }

    private fun crearEn(nombreCategoria: String, nombre: String): Producto =
        productoRepository.save(
            Producto(
                nombre = nombre,
                categoria = categoriaLlamada(nombreCategoria),
                precioCompra = BigDecimal("10.00"),
                precioVenta = BigDecimal("15.00")
            )
        )

    private fun filtrar(nombreCategoria: String, texto: String = "", quien: RequestPostProcessor = administradora) =
        mockMvc.get("/productos") {
            with(quien)
            param("q", texto)
            param("categoria", categoriaLlamada(nombreCategoria).id.toString())
        }

    @Test
    fun `al elegir una categoria el catalogo muestra solo sus productos`() {
        crearEn("Bebidas", "Agua 1 L")
        crearEn("Limpieza", "Cloro 1 L")

        filtrar("Limpieza").muestra("Cloro 1 L")
        filtrar("Bebidas", quien = operador).muestra("Agua 1 L")
        filtrar("Limpieza").andExpect {
            content { string(containsString("value=\"${categoriaLlamada("Limpieza").id}\" selected=\"selected\"")) }
        }
        mockMvc.get("/productos") {
            with(administradora)
            param("categoria", "")
        }.andExpect { model { attribute("productos", hasSize<Any>(2)) } }
    }

    @Test
    fun `la categoria se combina con el buscador`() {
        crearEn("Bebidas", "Agua mineral")
        crearEn("Bebidas", "Jugo de mango")
        crearEn("Limpieza", "Agua de colonia")

        filtrar("Bebidas", "agua").muestra("Agua mineral")
    }

    @Test
    fun `una categoria sin productos lo avisa`() {
        crearEn("Bebidas", "Agua 1 L")

        filtrar("Botanas").andExpect {
            model { attribute("productos", emptyList<Producto>()) }
            content { string(containsString("No hay productos en esta categoría")) }
        }
    }

    @Test
    fun `la categoria elegida se conserva al editar, cancelar y dar de baja`() {
        val producto = crearEn("Limpieza", "Cloro 1 L")
        val limpieza = categoriaLlamada("Limpieza").id
        val filtros = "?q=cloro&amp;filtroCategoria=$limpieza"

        filtrar("Limpieza", "cloro").andExpect {
            content { string(containsString("href=\"/productos/${producto.id}/editar$filtros\"")) }
            content { string(containsString("action=\"/productos/${producto.id}/baja$filtros\"")) }
        }
        mockMvc.get("/productos/${producto.id}/editar") {
            with(administradora)
            param("q", "cloro")
            param("filtroCategoria", limpieza.toString())
        }.andExpect {
            content { string(containsString("action=\"/productos/guardar$filtros\"")) }
            content { string(containsString("href=\"/productos?q=cloro&amp;categoria=$limpieza\"")) }
        }
    }

    @Test
    fun `al guardar o dar de baja se regresa al filtro sin cambiar la categoria del producto`() {
        val producto = crearEn("Limpieza", "Cloro 1 L")
        val limpieza = categoriaLlamada("Limpieza").id
        val destino = "/productos?categoria=$limpieza"

        // El formulario manda Bebidas como categoría del producto y Limpieza como filtro
        guardar(datos("id" to producto.id.toString(), "filtroCategoria" to limpieza.toString()))
            .andExpect { redirectedUrl(destino) }
        assertEquals(categoria.id, productoRepository.findById(producto.id!!).get().categoria?.id)

        mockMvc.post("/productos/${producto.id}/baja") {
            with(administradora)
            with(csrf())
            param("filtroCategoria", limpieza.toString())
        }.andExpect { redirectedUrl(destino) }
    }

    // ---------- HU 10: visualizar alerta de stock bajo ----------

    private fun conExistencia(nombre: String, existencia: Int, minimo: Int) =
        productoRepository.save(
            Producto(
                nombre = nombre,
                categoria = categoria,
                precioCompra = BigDecimal("10.00"),
                precioVenta = BigDecimal("15.00"),
                stockActual = existencia,
                stockMinimo = minimo
            )
        )

    // Renglón del catálogo que corresponde a un producto
    private fun renglon(nombre: String, quien: RequestPostProcessor = administradora): String =
        catalogo(quien).andReturn().response.contentAsString
            .substringAfter("<tbody>")
            .split("<tr")
            .single { it.contains("<strong>$nombre</strong>") }

    private val etiqueta = "<span class=\"etiqueta-stock-bajo\">¡Bajo!</span>"

    // Prueba de aceptación 10
    @Test
    fun `con existencia igual o menor al minimo el producto se marca como Bajo`() {
        conExistencia("Agua 1 L", existencia = 5, minimo = 5)
        conExistencia("Cloro 1 L", existencia = 2, minimo = 5)
        conExistencia("Jugo de mango", existencia = 0, minimo = 0)

        listOf("Agua 1 L", "Cloro 1 L", "Jugo de mango").forEach {
            assertTrue(renglon(it).contains(etiqueta), it)
            assertTrue(renglon(it, operador).contains(etiqueta), it)
        }
    }

    @Test
    fun `con existencia mayor al minimo no se marca`() {
        conExistencia("Agua 1 L", existencia = 6, minimo = 5)

        assertFalse(renglon("Agua 1 L").contains("¡Bajo!"))
    }
}
