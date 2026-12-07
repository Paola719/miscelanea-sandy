package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.service.ProductoService
import jakarta.validation.Valid
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes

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
        if (productos.isEmpty() && !q.isNullOrBlank()) {
            model.addAttribute("mensaje", "No se encontraron productos que coincidan con \"$q\"")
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
    fun editar(@PathVariable id: Long, model: Model): String {
        model.addAttribute("producto", productoService.buscarPorId(id))
        model.addAttribute("categorias", productoService.categorias())
        return "productos/formulario"
    }

    @PostMapping("/guardar")
    fun guardar(
        @Valid @ModelAttribute producto: Producto,
        resultado: BindingResult,
        model: Model,
        redirect: RedirectAttributes
    ): String {
        if (resultado.hasErrors()) {
            // Regresa al formulario señalando los campos obligatorios que faltan
            model.addAttribute("categorias", productoService.categorias())
            return "productos/formulario"
        }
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
    fun darDeBaja(@PathVariable id: Long, redirect: RedirectAttributes): String {
        productoService.darDeBaja(id)
        redirect.addFlashAttribute("exito", "Producto dado de baja")
        return "redirect:/productos"
    }
}
