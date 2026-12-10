package com.miscelaneasandy.controller

import com.miscelaneasandy.dto.VentaFormulario
import com.miscelaneasandy.model.MetodoPago
import com.miscelaneasandy.model.StockInsuficienteException
import com.miscelaneasandy.service.ProductoService
import com.miscelaneasandy.service.VentaService
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException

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
            redirect.addFlashAttribute("idNota", venta.id)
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

    // HU 15: corte de caja. Sin fecha se muestra el día actual
    @GetMapping("/corte")
    fun corte(@RequestParam(required = false) fecha: String?, model: Model): String {
        val dia = if (fecha.isNullOrBlank()) LocalDate.now() else try {
            LocalDate.parse(fecha)
        } catch (e: DateTimeParseException) {
            model.addAttribute("error", "La fecha no es válida; se muestra el día de hoy")
            LocalDate.now()
        }
        model.addAttribute("corte", ventaService.corteDeCaja(dia))
        return "ventas/corte"
    }

    // HU 14: nota de venta
    @GetMapping("/{id}/nota")
    fun nota(@PathVariable id: Long, model: Model, response: HttpServletResponse): String {
        val venta = ventaService.buscarParaNota(id)
        if (venta == null) {
            response.status = HttpStatus.NOT_FOUND.value()
            return "ventas/nota-no-encontrada"
        }
        model.addAttribute("venta", venta)
        return "ventas/nota"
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
