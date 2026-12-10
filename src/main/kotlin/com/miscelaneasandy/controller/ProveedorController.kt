package com.miscelaneasandy.controller

import com.miscelaneasandy.model.Proveedor
import com.miscelaneasandy.service.ProveedorService
import jakarta.validation.Valid
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes

// HU 13: administrar proveedores
@Controller
@RequestMapping("/proveedores")
class ProveedorController(private val proveedorService: ProveedorService) {

    // Igual que en productos: los campos se vinculan sobre este objeto
    @ModelAttribute("proveedor")
    fun proveedorDelFormulario() = Proveedor()

    @GetMapping
    fun listar(model: Model): String {
        model.addAttribute("proveedores", proveedorService.listar())
        return "proveedores/lista"
    }

    @GetMapping("/nuevo")
    fun nuevo(): String = "proveedores/formulario"

    @GetMapping("/{id}/editar")
    fun editar(@PathVariable id: Long, model: Model): String {
        model.addAttribute("proveedor", proveedorService.buscarPorId(id))
        return "proveedores/formulario"
    }

    @PostMapping("/guardar")
    fun guardar(
        @Valid @ModelAttribute("proveedor") proveedor: Proveedor,
        resultado: BindingResult,
        redirect: RedirectAttributes
    ): String {
        if (resultado.hasErrors()) return "proveedores/formulario"
        proveedorService.guardar(proveedor)
        redirect.addFlashAttribute("exito", "Proveedor guardado correctamente")
        return "redirect:/proveedores"
    }

    @ExceptionHandler(NoSuchElementException::class)
    fun proveedorNoEncontrado(redirect: RedirectAttributes): String {
        redirect.addFlashAttribute("error", "Proveedor no encontrado")
        return "redirect:/proveedores"
    }
}
