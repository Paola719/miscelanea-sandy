package com.miscelaneasandy.dto

import com.miscelaneasandy.model.MetodoPago

// Una línea capturada en la pantalla de punto de venta
class PartidaVenta(
    var idProducto: Long = 0,
    var cantidad: Int = 0
)

// Datos que envía el formulario de punto de venta (partidas[0].idProducto, partidas[0].cantidad, ...)
class VentaFormulario(
    var partidas: MutableList<PartidaVenta> = mutableListOf(),
    var metodoPago: MetodoPago = MetodoPago.EFECTIVO
)
