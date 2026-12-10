package com.miscelaneasandy.dto

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal

// Datos que envía el formulario de entrada de mercancía (HU 12)
class EntradaFormulario(
    @field:NotNull(message = "Elige un producto")
    var idProducto: Long? = null,

    @field:NotNull(message = "La cantidad es obligatoria")
    @field:Min(value = 1, message = "La cantidad debe ser mayor a cero")
    @field:Max(value = 100_000, message = "La cantidad no puede pasar de 100,000")
    var cantidad: Int? = null,

    // Opcional: si se deja vacío se usa el precio de compra del producto
    @field:DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
    @field:Digits(integer = 8, fraction = 2, message = "El costo admite hasta 8 enteros y 2 decimales")
    var costoUnitario: BigDecimal? = null,

    var idProveedor: Long? = null
)
