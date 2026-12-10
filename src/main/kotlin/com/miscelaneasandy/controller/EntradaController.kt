package com.miscelaneasandy.controller

import com.miscelaneasandy.dto.EntradaFormulario
import com.miscelaneasandy.service.EntradaService
import com.miscelaneasandy.service.ProductoService
import jakarta.validation.Valid
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes

// HU 12: registrar entrada de mercancía
@Controller
@RequestMapping("/entradas")
class EntradaController(
    private val entradaService: EntradaService,
    private val productoService: ProductoService
) {

    // Igual que en productos: los campos se vinculan sobre este objeto
    @ModelAttribute("entrada")
    fun entradaDelFormulario() = EntradaFormulario()

    @GetMapping("/nueva")
    fun nueva(model: Model): String = formulario(model)

    @PostMapping("/guardar")
    fun guardar(
        @Valid @ModelAttribute("entrada") entrada: EntradaFormulario,
        resultado: BindingResult,
        authentication: Authentication,
        model: Model,
        redirect: RedirectAttributes
    ): String {
        val usuario = entradaService.buscarUsuario(authentication.name)
            ?: return "redirect:/login"
        if (resultado.hasErrors()) return formulario(model)

        return try {
            val guardada = entradaService.registrar(usuario, entrada)
            val producto = guardada.producto!!
            redirect.addFlashAttribute(
                "exito",
                "Entrada registrada: +${guardada.cantidad} de ${producto.nombre}. " +
                    "Existencia actual: ${producto.stockActual}"
            )
            "redirect:/entradas/nueva"
        } catch (e: IllegalArgumentException) {
            model.addAttribute("error", e.message)
            formulario(model)
        }
    }

    private fun formulario(model: Model): String {
        model.addAttribute("productos", productoService.listar(null))
        model.addAttribute("proveedores", entradaService.proveedores())
        return "entradas/nueva"
    }
}
