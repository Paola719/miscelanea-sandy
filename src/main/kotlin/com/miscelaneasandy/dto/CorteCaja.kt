package com.miscelaneasandy.dto

import java.math.BigDecimal
import java.time.LocalDate

// Resumen de las ventas de un día (HU 15)
class CorteCaja(
    val fecha: LocalDate,
    val numeroVentas: Int,
    val totalEfectivo: BigDecimal,
    val totalTarjeta: BigDecimal
) {
    val totalGeneral: BigDecimal get() = totalEfectivo + totalTarjeta
}
