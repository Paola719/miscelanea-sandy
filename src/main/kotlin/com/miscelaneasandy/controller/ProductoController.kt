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
