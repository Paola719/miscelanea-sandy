# Material para actualizar el Capítulo 4

Código y textos del sistema al cierre del Sprint 2 (tag `v0.2-sprint2`), comparados con `Propuesta_proyecto_tienda_tia_Cap1a4_corregido.pdf`.

## 1. Resumen de cambios

| Clase | HU | En qué cambió |
|---|---|---|
| `Producto` | HU 3 (también HU 4) | Validaciones nuevas: `@Size` en nombre, descripción y unidad de medida, `@Digits(8,2)` en los dos precios y `@NotBlank` en unidad de medida; campos y métodos sin cambios (`StockInsuficienteException`, en el mismo archivo, no aparece en el listado del PDF). |
| `ProductoService` | HU 4 y HU 8 | `buscarPorId` ya solo encuentra productos activos y lanza `NoSuchElementException`; `guardar` conserva proveedor y estado al editar y limpia la descripción (HU 4); método nuevo `disponiblesParaVenta` (HU 8). |
| `ProductoController` | HU 3, 4, 6 y 7 | Objeto `@ModelAttribute("producto")` para validar números (HU 3), manejo de "Producto no encontrado" (HU 4), conservación de la búsqueda (HU 6) y de la categoría, con el mensaje de categoría vacía (HU 7). |
| `ProductoRepository` | HU 9 | Método nuevo `buscarParaVender` con bloqueo de fila (`PESSIMISTIC_WRITE`, `SELECT ... FOR UPDATE`); las tres consultas anteriores no cambian. |
| `Venta` | HU 8 | Sin cambios: coincide con el código del PDF (el total se suma con `BigDecimal` en `calcularTotal`). |
| `DetalleVenta` | HU 8 | Sin cambios: coincide con el código del PDF (el subtotal es precio × cantidad con `BigDecimal`). |
| `VentaService` | HU 8 y HU 9 | Recibe `UsuarioRepository` y tiene `buscarCajero` (HU 8); `registrarVenta` bloquea los productos en orden de id antes de descontar, para que dos cajas no vendan las mismas piezas (HU 9). |
| `VentaController` | HU 8 y HU 9 | Ya no usa `UsuarioRepository`, ofrece solo productos disponibles, rechaza cantidades 0 en lugar de descartarlas y avisa si no son números (HU 8); conserva la venta tras un error de stock (HU 9). |
| `SecurityConfig` | HU 11 (y rediseño visual) | `/ventas/hoy` queda solo para `ADMIN` (HU 11) y se permite `/webjars/**` para servir Bootstrap desde la propia aplicación (rediseño visual, sin HU). |
| `DatosIniciales` | Sin HU propia (apoya las HU 1, 3 y 7) | Clase que no aparece en el PDF: al arrancar crea las categorías básicas y los usuarios iniciales, con contraseñas tomadas de variables de entorno y cifradas con BCrypt. |

## 2. Código final

### Producto

`src/main/kotlin/com/miscelaneasandy/model/Producto.kt`

**HU 3 (también HU 4).** Validaciones nuevas: `@Size` en nombre, descripción y unidad de medida, `@Digits(8,2)` en los dos precios y `@NotBlank` en unidad de medida; campos y métodos sin cambios (`StockInsuficienteException`, en el mismo archivo, no aparece en el listado del PDF).

```kotlin
package com.miscelaneasandy.model

import jakarta.persistence.*
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal

class StockInsuficienteException(nombreProducto: String) :
    RuntimeException("Stock insuficiente para $nombreProducto")

@Entity
@Table(name = "productos")
class Producto(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    var id: Long? = null,

    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 120, message = "El nombre admite hasta 120 caracteres")
    @Column(nullable = false, length = 120)
    var nombre: String = "",

    @field:Size(max = 200, message = "La descripción admite hasta 200 caracteres")
    @Column(length = 200)
    var descripcion: String? = null,

    @field:NotNull(message = "La categoría es obligatoria")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_categoria", nullable = false)
    var categoria: Categoria? = null,

    @ManyToOne
    @JoinColumn(name = "id_proveedor")
    var proveedor: Proveedor? = null,

    @field:NotNull(message = "El precio de compra es obligatorio")
    @field:DecimalMin(value = "0.00", message = "El precio de compra no puede ser negativo")
    @field:Digits(integer = 8, fraction = 2, message = "El precio de compra admite hasta 8 enteros y 2 decimales")
    @Column(name = "precio_compra", nullable = false, precision = 10, scale = 2)
    var precioCompra: BigDecimal? = null,

    @field:NotNull(message = "El precio de venta es obligatorio")
    @field:DecimalMin(value = "0.00", message = "El precio de venta no puede ser negativo")
    @field:Digits(integer = 8, fraction = 2, message = "El precio de venta admite hasta 8 enteros y 2 decimales")
    @Column(name = "precio_venta", nullable = false, precision = 10, scale = 2)
    var precioVenta: BigDecimal? = null,

    @field:Min(value = 0, message = "La existencia no puede ser negativa")
    @Column(name = "stock_actual", nullable = false)
    var stockActual: Int = 0,

    @field:Min(value = 0, message = "El stock mínimo no puede ser negativo")
    @Column(name = "stock_minimo", nullable = false)
    var stockMinimo: Int = 5,

    @field:NotBlank(message = "La unidad de medida es obligatoria")
    @field:Size(max = 20, message = "La unidad de medida admite hasta 20 caracteres")
    @Column(name = "unidad_medida", nullable = false, length = 20)
    var unidadMedida: String = "pieza",

    // Baja lógica: el producto deja de mostrarse, pero se conserva su historial de ventas
    @Column(nullable = false)
    var activo: Boolean = true
) {
    fun estaPorAgotarse(): Boolean = stockActual <= stockMinimo

    fun descontarStock(cantidad: Int) {
        require(cantidad > 0) { "La cantidad debe ser mayor a cero" }
        if (cantidad > stockActual) throw StockInsuficienteException(nombre)
        stockActual -= cantidad
    }

    fun agregarStock(cantidad: Int) {
        require(cantidad > 0) { "La cantidad debe ser mayor a cero" }
        stockActual += cantidad
    }
}
```

### ProductoService

`src/main/kotlin/com/miscelaneasandy/service/ProductoService.kt`

**HU 4 y HU 8.** `buscarPorId` ya solo encuentra productos activos y lanza `NoSuchElementException`; `guardar` conserva proveedor y estado al editar y limpia la descripción (HU 4); método nuevo `disponiblesParaVenta` (HU 8).

```kotlin
package com.miscelaneasandy.service

import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductoService(
    private val productoRepository: ProductoRepository,
    private val categoriaRepository: CategoriaRepository
) {
    // Catálogo: solo productos activos, con filtro opcional por nombre y por categoría
    @Transactional(readOnly = true)
    fun listar(filtro: String?, idCategoria: Long? = null): List<Producto> {
        val productos = if (filtro.isNullOrBlank()) productoRepository.findByActivoTrueOrderByNombreAsc()
        else productoRepository.findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(filtro.trim())
        return if (idCategoria == null) productos else productos.filter { it.categoria?.id == idCategoria }
    }

    // Punto de venta: solo se ofrecen productos activos y con existencia
    @Transactional(readOnly = true)
    fun disponiblesParaVenta(): List<Producto> =
        productoRepository.findByActivoTrueOrderByNombreAsc().filter { it.stockActual > 0 }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): Producto =
        productoRepository.findById(id).filter { it.activo }
            .orElseThrow { NoSuchElementException("Producto no encontrado: $id") }

    @Transactional(readOnly = true)
    fun categorias(): List<Categoria> = categoriaRepository.findAllByOrderByNombreAsc()

    // Alta o edición. Al editar solo se copian los campos del formulario: el proveedor y el
    // estado (activo) del producto guardado se conservan.
    @Transactional
    fun guardar(producto: Producto): Producto {
        producto.descripcion = producto.descripcion?.trim()?.ifEmpty { null }
        val id = producto.id ?: return productoRepository.save(producto)
        val existente = buscarPorId(id)
        existente.nombre = producto.nombre
        existente.descripcion = producto.descripcion
        existente.categoria = producto.categoria
        existente.precioCompra = producto.precioCompra
        existente.precioVenta = producto.precioVenta
        existente.stockActual = producto.stockActual
        existente.stockMinimo = producto.stockMinimo
        existente.unidadMedida = producto.unidadMedida
        return productoRepository.save(existente)
    }

    // Baja lógica: no se borra el registro para no romper el historial de ventas
    @Transactional
    fun darDeBaja(id: Long) {
        val producto = buscarPorId(id)
        producto.activo = false
        productoRepository.save(producto)
    }

    @Transactional(readOnly = true)
    fun porAgotarse(): List<Producto> =
        productoRepository.findByActivoTrueOrderByNombreAsc().filter { it.estaPorAgotarse() }
}
```

### ProductoController

`src/main/kotlin/com/miscelaneasandy/controller/ProductoController.kt`

**HU 3, 4, 6 y 7.** Objeto `@ModelAttribute("producto")` para validar números (HU 3), manejo de "Producto no encontrado" (HU 4), conservación de la búsqueda (HU 6) y de la categoría, con el mensaje de categoría vacía (HU 7).

```kotlin
package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.service.ProductoService
import jakarta.validation.Valid
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import org.springframework.web.util.UriComponentsBuilder

@Controller
@RequestMapping("/productos")
class ProductoController(private val productoService: ProductoService) {

    // Los campos se vinculan sobre este objeto. Sin él, Spring usaría el constructor de Kotlin y un
    // número vacío o mal escrito dejaría el formulario sin producto que mostrar.
    @ModelAttribute("producto")
    fun productoDelFormulario() = Producto()

    @GetMapping
    fun listar(
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) categoria: Long?,
        model: Model
    ): String {
        val productos = productoService.listar(q, categoria)
        model.addAttribute("productos", productos)
        model.addAttribute("categorias", productoService.categorias())
        model.addAttribute("q", q)
        model.addAttribute("idCategoria", categoria)
        conservarFiltros(q, categoria, model)
        if (productos.isEmpty() && !q.isNullOrBlank()) {
            model.addAttribute("mensaje", "No se encontraron productos que coincidan con \"$q\"")
        } else if (productos.isEmpty() && categoria != null) {
            model.addAttribute("mensaje", "No hay productos en esta categoría")
        }
        return "productos/lista"
    }

    @GetMapping("/nuevo")
    fun nuevo(model: Model): String {
        model.addAttribute("producto", Producto())
        model.addAttribute("categorias", productoService.categorias())
        return "productos/formulario"
    }

    @GetMapping("/{id}/editar")
    fun editar(
        @PathVariable id: Long,
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) filtroCategoria: Long?,
        model: Model
    ): String {
        conservarFiltros(q, filtroCategoria, model)
        model.addAttribute("producto", productoService.buscarPorId(id))
        model.addAttribute("categorias", productoService.categorias())
        return "productos/formulario"
    }

    @PostMapping("/guardar")
    fun guardar(
        @Valid @ModelAttribute producto: Producto,
        resultado: BindingResult,
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) filtroCategoria: Long?,
        model: Model,
        redirect: RedirectAttributes
    ): String {
        if (resultado.hasErrors()) {
            // Regresa al formulario señalando los campos obligatorios que faltan
            conservarFiltros(q, filtroCategoria, model)
            model.addAttribute("categorias", productoService.categorias())
            return "productos/formulario"
        }
        // Al editar se regresa a los filtros; un producto nuevo se muestra en el catálogo completo
        if (producto.id != null) conservarFiltros(q, filtroCategoria, redirect)
        productoService.guardar(producto)
        redirect.addFlashAttribute("exito", "Producto guardado correctamente")
        return "redirect:/productos"
    }

    // Id inexistente o producto dado de baja
    @ExceptionHandler(NoSuchElementException::class)
    fun productoNoEncontrado(redirect: RedirectAttributes): String {
        redirect.addFlashAttribute("error", "Producto no encontrado")
        return "redirect:/productos"
    }

    @PostMapping("/{id}/baja")
    fun darDeBaja(
        @PathVariable id: Long,
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) filtroCategoria: Long?,
        redirect: RedirectAttributes
    ): String {
        productoService.darDeBaja(id)
        conservarFiltros(q, filtroCategoria, redirect)
        redirect.addFlashAttribute("exito", "Producto dado de baja")
        return "redirect:/productos"
    }

    // Enlaces para no perder la búsqueda ni la categoría. En editar, guardar y baja la categoría del
    // filtro viaja como "filtroCategoria", porque "categoria" es un campo del producto.
    private fun conservarFiltros(q: String?, idCategoria: Long?, model: Model) {
        model.addAttribute("filtros", consulta(q, "filtroCategoria", idCategoria))
        model.addAttribute("volver", consulta(q, "categoria", idCategoria))
    }

    private fun conservarFiltros(q: String?, idCategoria: Long?, redirect: RedirectAttributes) {
        if (!q.isNullOrBlank()) redirect.addAttribute("q", q)
        if (idCategoria != null) redirect.addAttribute("categoria", idCategoria)
    }

    private fun consulta(q: String?, nombreCategoria: String, idCategoria: Long?): String {
        val uri = UriComponentsBuilder.newInstance()
        if (!q.isNullOrBlank()) uri.queryParam("q", "{q}")
        if (idCategoria != null) uri.queryParam(nombreCategoria, idCategoria)
        return uri.encode().buildAndExpand(mapOf("q" to q.orEmpty())).toUriString()
    }
}
```

### ProductoRepository

`src/main/kotlin/com/miscelaneasandy/repository/Repositorios.kt`

**HU 9.** Método nuevo `buscarParaVender` con bloqueo de fila (`PESSIMISTIC_WRITE`, `SELECT ... FOR UPDATE`); las tres consultas anteriores no cambian.

```kotlin
package com.miscelaneasandy.repository

import com.miscelaneasandy.model.Producto
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ProductoRepository : JpaRepository<Producto, Long> {
    fun findByActivoTrueOrderByNombreAsc(): List<Producto>
    fun findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(texto: String): List<Producto>
    fun findByActivoTrueAndCategoriaIdOrderByNombreAsc(idCategoria: Long): List<Producto>

    // Aparta el renglón (SELECT ... FOR UPDATE) hasta que termine la transacción de la venta
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    fun buscarParaVender(@Param("id") id: Long): Producto?
}
```

### Venta

`src/main/kotlin/com/miscelaneasandy/model/Venta.kt`

**HU 8.** Sin cambios: coincide con el código del PDF (el total se suma con `BigDecimal` en `calcularTotal`).

```kotlin
package com.miscelaneasandy.model

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

enum class MetodoPago { EFECTIVO, TARJETA }

@Entity
@Table(name = "ventas")
class Venta(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta")
    var id: Long? = null,

    @Column(nullable = false, unique = true, length = 20)
    var folio: String = "",

    @Column(name = "fecha_hora", nullable = false)
    var fechaHora: LocalDateTime = LocalDateTime.now(),

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    var usuario: Usuario? = null,

    @Column(nullable = false, precision = 10, scale = 2)
    var total: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    var metodoPago: MetodoPago = MetodoPago.EFECTIVO,

    @OneToMany(mappedBy = "venta", cascade = [CascadeType.ALL], orphanRemoval = true)
    var detalles: MutableList<DetalleVenta> = mutableListOf()
) {
    // Liga el detalle con esta venta en ambos lados de la relación
    fun agregarDetalle(detalle: DetalleVenta) {
        detalle.venta = this
        detalles.add(detalle)
    }

    fun calcularTotal(): BigDecimal =
        detalles.fold(BigDecimal.ZERO) { acumulado, detalle -> acumulado + detalle.subtotal }
}
```

### DetalleVenta

`src/main/kotlin/com/miscelaneasandy/model/DetalleVenta.kt`

**HU 8.** Sin cambios: coincide con el código del PDF (el subtotal es precio × cantidad con `BigDecimal`).

```kotlin
package com.miscelaneasandy.model

import jakarta.persistence.*
import java.math.BigDecimal

@Entity
@Table(name = "detalle_venta")
class DetalleVenta(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    var id: Long? = null,

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_venta", nullable = false)
    var venta: Venta? = null,

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_producto", nullable = false)
    var producto: Producto? = null,

    @Column(nullable = false)
    var cantidad: Int = 0,

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    var precioUnitario: BigDecimal = BigDecimal.ZERO,

    @Column(nullable = false, precision = 10, scale = 2)
    var subtotal: BigDecimal = BigDecimal.ZERO
) {
    companion object {
        // Crea la línea de venta tomando el precio vigente del producto
        fun de(producto: Producto, cantidad: Int): DetalleVenta {
            val precio = producto.precioVenta ?: BigDecimal.ZERO
            return DetalleVenta(
                producto = producto,
                cantidad = cantidad,
                precioUnitario = precio,
                subtotal = precio.multiply(BigDecimal(cantidad))
            )
        }
    }
}
```

### VentaService

`src/main/kotlin/com/miscelaneasandy/service/VentaService.kt`

**HU 8 y HU 9.** Recibe `UsuarioRepository` y tiene `buscarCajero` (HU 8); `registrarVenta` bloquea los productos en orden de id antes de descontar, para que dos cajas no vendan las mismas piezas (HU 9).

```kotlin
package com.miscelaneasandy.service

import com.miscelaneasandy.dto.PartidaVenta
import com.miscelaneasandy.model.DetalleVenta
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.model.Venta
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.UsuarioRepository
import com.miscelaneasandy.repository.VentaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Service
class VentaService(
    private val ventaRepository: VentaRepository,
    private val productoRepository: ProductoRepository,
    private val usuarioRepository: UsuarioRepository
) {
    private val formatoFolio = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")

    /**
     * Registra la venta completa en una sola transacción: si algún producto
     * no tiene stock suficiente se lanza StockInsuficienteException y no se
     * guarda nada (ni la venta ni los descuentos de inventario).
     */
    @Transactional
    fun registrarVenta(usuario: Usuario, partidas: List<PartidaVenta>, metodoPago: MetodoPago): Venta {
        require(partidas.isNotEmpty()) { "La venta debe incluir al menos un producto" }

        // Se leen de la BD y se bloquean para que otra caja no venda las mismas piezas.
        // Siempre en orden de id, para que dos ventas no se queden esperando una a la otra.
        val productos = partidas.map { it.idProducto }.distinct().sorted()
            .associateWith { productoRepository.buscarParaVender(it) }

        val venta = Venta(folio = generarFolio(), usuario = usuario, metodoPago = metodoPago)

        partidas.forEach { partida ->
            require(partida.cantidad > 0) { "La cantidad debe ser mayor a cero" }
            val producto = requireNotNull(productos[partida.idProducto]) {
                "Producto no encontrado: ${partida.idProducto}"
            }
            require(producto.activo) { "El producto ${producto.nombre} está dado de baja" }

            producto.descontarStock(partida.cantidad)
            venta.agregarDetalle(DetalleVenta.de(producto, partida.cantidad))
        }

        venta.total = venta.calcularTotal()
        return ventaRepository.save(venta)
    }

    // Usuario con sesión iniciada que queda registrado en la venta
    @Transactional(readOnly = true)
    fun buscarCajero(nombreUsuario: String): Usuario? =
        usuarioRepository.findByUsuarioAndActivoTrue(nombreUsuario)

    @Transactional(readOnly = true)
    fun ventasDelDia(fecha: LocalDate = LocalDate.now()): List<Venta> =
        ventaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(
            fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay()
        )

    // Folio legible con fecha y hora, p. ej. V-20261020101500123
    private fun generarFolio(): String {
        var folio = "V-" + LocalDateTime.now().format(formatoFolio)
        while (ventaRepository.existsByFolio(folio)) {
            Thread.sleep(1)
            folio = "V-" + LocalDateTime.now().format(formatoFolio)
        }
        return folio
    }
}
```

### VentaController

`src/main/kotlin/com/miscelaneasandy/controller/VentaController.kt`

**HU 8 y HU 9.** Ya no usa `UsuarioRepository`, ofrece solo productos disponibles, rechaza cantidades 0 en lugar de descartarlas y avisa si no son números (HU 8); conserva la venta tras un error de stock (HU 9).

```kotlin
package com.miscelaneasandy.controller

import com.miscelaneasandy.dto.VentaFormulario
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.StockInsuficienteException
import com.miscelaneasandy.service.ProductoService
import com.miscelaneasandy.service.VentaService
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import java.math.BigDecimal

@Controller
@RequestMapping("/ventas")
class VentaController(
    private val ventaService: VentaService,
    private val productoService: ProductoService
) {

    @GetMapping("/nueva")
    fun nueva(model: Model): String {
        model.addAttribute("productos", productoService.disponiblesParaVenta())
        model.addAttribute("metodosPago", MetodoPago.entries)
        // Tras un error de stock llega la venta capturada, para corregirla sin empezar de nuevo
        if (!model.containsAttribute("formulario")) model.addAttribute("formulario", VentaFormulario())
        return "ventas/nueva"
    }

    @PostMapping("/registrar")
    fun registrar(
        @ModelAttribute formulario: VentaFormulario,
        errores: BindingResult,
        authentication: Authentication,
        redirect: RedirectAttributes
    ): String {
        val usuario = ventaService.buscarCajero(authentication.name)
            ?: return "redirect:/login"

        if (errores.hasErrors()) {
            redirect.addFlashAttribute("error", "Revisa la venta: las cantidades deben ser números enteros")
            return "redirect:/ventas/nueva"
        }

        return try {
            val venta = ventaService.registrarVenta(usuario, formulario.partidas, formulario.metodoPago)
            redirect.addFlashAttribute("exito", "Venta ${venta.folio} registrada. Total: $${venta.total}")
            "redirect:/ventas/nueva"
        } catch (e: StockInsuficienteException) {
            redirect.addFlashAttribute("error", e.message)
            redirect.addFlashAttribute("formulario", formulario)
            "redirect:/ventas/nueva"
        } catch (e: IllegalArgumentException) {
            redirect.addFlashAttribute("error", e.message)
            "redirect:/ventas/nueva"
        }
    }

    // HU 11: historial de ventas del día
    @GetMapping("/hoy")
    fun ventasDelDia(model: Model): String {
        val ventas = ventaService.ventasDelDia()
        model.addAttribute("ventas", ventas)
        model.addAttribute("totalDelDia", ventas.fold(BigDecimal.ZERO) { acc, v -> acc + v.total })
        return "ventas/hoy"
    }
}
```

### SecurityConfig

`src/main/kotlin/com/miscelaneasandy/config/SecurityConfig.kt`

**HU 11 (y rediseño visual).** `/ventas/hoy` queda solo para `ADMIN` (HU 11) y se permite `/webjars/**` para servir Bootstrap desde la propia aplicación (rediseño visual, sin HU).

```kotlin
package com.miscelaneasandy.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .authorizeHttpRequests {
                it.requestMatchers("/login", "/css/**", "/js/**", "/webjars/**").permitAll()
                // Operador: solo consulta el catálogo y registra ventas
                it.requestMatchers(HttpMethod.GET, "/productos").hasAnyRole("ADMIN", "OPERADOR")
                // Las ventas del día y su total son solo para la administradora (va antes de /ventas/**)
                it.requestMatchers("/ventas/hoy").hasRole("ADMIN")
                it.requestMatchers("/ventas/**").hasAnyRole("ADMIN", "OPERADOR")
                // Administradora: alta, edición y baja de productos, más los módulos de gestión
                it.requestMatchers("/productos/**", "/proveedores/**", "/entradas/**",
                    "/reportes/**", "/usuarios/**").hasRole("ADMIN")
                it.anyRequest().authenticated()
            }
            .formLogin {
                it.loginPage("/login")
                    .defaultSuccessUrl("/productos", true)
                    .failureUrl("/login?error")
                    .permitAll()
            }
            .logout { it.logoutSuccessUrl("/login?logout").permitAll() }
        return http.build()
    }
}
```

### DatosIniciales

`src/main/kotlin/com/miscelaneasandy/config/DatosIniciales.kt`

**Sin HU propia (apoya las HU 1, 3 y 7).** Clase que no aparece en el PDF: al arrancar crea las categorías básicas y los usuarios iniciales, con contraseñas tomadas de variables de entorno y cifradas con BCrypt.

```kotlin
package com.miscelaneasandy.config

import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.model.Rol
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.UsuarioRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

// Al arrancar, crea las categorías básicas y los usuarios iniciales que falten
@Component
class DatosIniciales(
    private val categoriaRepository: CategoriaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    @Value("\${app.admin-password:}") private val contrasenaAdmin: String,
    @Value("\${app.operador-password:}") private val contrasenaOperador: String
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(DatosIniciales::class.java)

    @Transactional
    override fun run(args: ApplicationArguments) {
        crearCategorias()
        crearAdministradora()
        crearOperador()
    }

    private fun crearCategorias() {
        listOf("Bebidas", "Abarrotes", "Limpieza", "Botanas", "Lácteos")
            .filterNot { categoriaRepository.existsByNombreIgnoreCase(it) }
            .forEach { categoriaRepository.save(Categoria(nombre = it)) }
    }

    private fun crearAdministradora() {
        if (usuarioRepository.count() > 0) return
        if (contrasenaAdmin.isBlank()) {
            log.warn("No hay usuarios y falta la variable ADMIN_PASSWORD: no se creó sandy.admin")
            return
        }
        crearUsuario("Administradora Sandy", "sandy.admin", contrasenaAdmin, Rol.ADMIN)
    }

    private fun crearOperador() {
        if (contrasenaOperador.isBlank() || usuarioRepository.existsByUsuario("cajero")) return
        // Sin ningún usuario no se crea el cajero: impediría crear sandy.admin en el siguiente arranque
        if (usuarioRepository.count() == 0L) {
            log.warn("No se creó el usuario cajero porque todavía no existe la administradora")
            return
        }
        crearUsuario("Cajero de pruebas", "cajero", contrasenaOperador, Rol.OPERADOR)
    }

    private fun crearUsuario(nombre: String, usuario: String, contrasena: String, rol: Rol) {
        usuarioRepository.save(
            Usuario(
                nombre = nombre,
                usuario = usuario,
                contrasenaHash = passwordEncoder.encode(contrasena),
                rol = rol
            )
        )
        log.info("Usuario inicial creado: {} ({})", usuario, rol)
    }
}
```

## 3. Diferencias entre el sistema y las figuras o maquetas

### Figura 7. Inicio de sesión

| En la figura | En el sistema |
|---|---|
| Casilla "Recordar sesión en este equipo" | No existe: ninguna HU la pide. Quitarla de la figura o agregarla como HU nueva. |
| Sin avisos | Muestra "Usuario o contraseña incorrectos" o "La sesión se cerró correctamente". |
| Sin logotipo | Muestra un ícono de tienda sobre el nombre. |

### Figura 8. Catálogo de productos

| En la figura | En el sistema |
|---|---|
| Botón "Eliminar" | Botón "Dar de baja", con ventana de confirmación (baja lógica, HU 5). |
| Solo el buscador | Buscador, selector de categoría y botones "Buscar" y "Limpiar" (HU 6 y 7). |
| Categoría en una etiqueta redondeada | Categoría como texto. |
| Columna "Precio venta" | Columna "Precio de venta". |
| Existencia como número; el bajo, en texto rojo | Existencia con unidad de medida; "¡Bajo!" en una etiqueta roja (HU 10). |
| Sin descripción | La descripción aparece debajo del nombre, si existe. |
| Categoría "Botana" | La categoría inicial se llama "Botanas". |
| Una sola vista | El operador no ve "Nuevo producto", "Acciones" ni "Reportes". |
| Menú: Productos, Ventas, Reportes, Salir | Además muestra el usuario y su rol. |

### Figura 10. Punto de venta

| En la figura | En el sistema |
|---|---|
| Solo el buscador | Lista de coincidencias con precio y existencia; Enter agrega la primera. |
| Cantidad como texto | Cantidad editable. |
| Sin forma de quitar productos | Botón para quitar cada línea. |
| Sin existencia | "Hay N" debajo de cada producto agregado. |
| Método de pago vacío | Empieza en "Efectivo"; la otra opción es "Tarjeta". |
| Sin mensajes | Muestra avisos de éxito y de error (sección 4). |
| Sin acceso a otras pantallas | La administradora ve el botón "Ventas del día" (HU 11). |

### Pantallas y elementos sin maqueta

- **Ventas del día (`ventas/hoy`, HU 11):** fecha, total del día, tabla con folio, hora, usuario y total, y botón "Ir al punto de venta". Solo para la administradora.
- **Botón "Ventas del día"** en el punto de venta (HU 11).
- **Formulario de producto** para registrar y editar (HU 3 y 4).
- **Ventana de confirmación** al dar de baja (HU 5).
- **Enlace "Reportes":** aparece en las figuras 8 y 10 y en el menú de la administradora, pero la pantalla todavía no existe.
- **Error 403:** al entrar sin permiso se ve la página genérica de Spring.

### Diagramas

En las figuras 4 (clases) y 9 (objetos) no encontré diferencias en los atributos y métodos de `Producto`, `Venta` y `DetalleVenta`.

## 4. Mensajes tal como aparecen en pantalla

Lo que va entre `<` y `>` cambia según el caso.

### Catálogo y formulario de producto

| Tipo | Mensaje | Cuándo aparece |
|---|---|---|
| Éxito | Producto guardado correctamente | Al registrar o editar |
| Éxito | Producto dado de baja | Al confirmar la baja |
| Error | Producto no encontrado | Producto inexistente o ya dado de baja |
| Aviso | No se encontraron productos que coincidan con "<texto>" | Búsqueda sin resultados |
| Aviso | No hay productos en esta categoría | Categoría sin productos |
| Título | Sin coincidencias | Encabeza los dos avisos anteriores |
| Aviso | Aún no hay productos — Cuando se registren productos, aparecerán aquí. | Catálogo vacío |
| Confirmación | ¿Quieres dar de baja <producto>? | Al presionar "Dar de baja" |
| Confirmación | Dejará de aparecer en el catálogo. Sus ventas anteriores se conservan. | En la misma ventana |
| Alerta | ¡Bajo! | Existencia igual o menor al stock mínimo |
| Indicación | Los campos con * son obligatorios. | Formulario de producto |

**Validaciones del formulario** (junto a cada campo):

| Campo | Mensajes |
|---|---|
| Nombre | El nombre es obligatorio · El nombre admite hasta 120 caracteres |
| Categoría | La categoría es obligatoria |
| Descripción | La descripción admite hasta 200 caracteres |
| Precio de compra | El precio de compra es obligatorio · Escribe el precio de compra con números · El precio de compra no puede ser negativo · El precio de compra admite hasta 8 enteros y 2 decimales |
| Precio de venta | El precio de venta es obligatorio · Escribe el precio de venta con números · El precio de venta no puede ser negativo · El precio de venta admite hasta 8 enteros y 2 decimales |
| Existencia | La existencia es obligatoria y debe ser un número entero · La existencia no puede ser negativa |
| Stock mínimo | El stock mínimo es obligatorio y debe ser un número entero · El stock mínimo no puede ser negativo |
| Unidad de medida | La unidad de medida es obligatoria · La unidad de medida admite hasta 20 caracteres |

### Punto de venta

| Tipo | Mensaje | Cuándo aparece |
|---|---|---|
| Éxito | Venta <folio> registrada. Total: $<total> | Al registrar. El folio es `V-` y 17 dígitos |
| Error | Stock insuficiente para <producto> | La cantidad supera la existencia |
| Error | La venta debe incluir al menos un producto | Registrar sin productos |
| Error | La cantidad debe ser mayor a cero | Cantidad 0 o negativa que llega al servidor |
| Error | Revisa la venta: las cantidades deben ser números enteros | Cantidad no numérica que llega al servidor |
| Error | El producto <producto> está dado de baja | Se dio de baja mientras se capturaba la venta |
| Error | Producto no encontrado: <id> | El producto enviado no existe |
| Aviso | Se quitó de la venta un producto que ya no tiene existencia. Revísala antes de registrar. | Al recuperar una venta rechazada |
| Aviso | No hay productos disponibles con ese nombre. | Búsqueda sin resultados |
| Aviso | Todavía no hay productos en la venta. | Tabla vacía |
| Aviso | No hay productos para vender — Se necesitan productos activos y con existencia. | No hay nada disponible |
| Indicación | Escribe parte del nombre y presiona Enter para agregar el primero. | Debajo del buscador |
| Estado | Registrando… | Texto del botón mientras se envía |

En el uso normal, una cantidad vacía, 0 o con decimales la detiene el navegador antes de enviarla, con un mensaje propio cuyo texto depende del navegador y su idioma.

El total del mensaje de éxito no lleva separador de miles (`$1200.50`), a diferencia de las demás pantallas (`$1,200.50`).

### Ventas del día

| Tipo | Mensaje |
|---|---|
| Aviso | Aún no hay ventas hoy — Cuando se registren ventas, aparecerán aquí. |
| Etiqueta | Total del día |
