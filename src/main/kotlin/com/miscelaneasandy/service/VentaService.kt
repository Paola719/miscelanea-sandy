package com.miscelaneasandy.service

import com.miscelaneasandy.dto.CorteCaja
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
import java.math.BigDecimal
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
        ventaRepository.findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraDesc(
            fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay()
        )

    // HU 15: totales de un día separados por método de pago
    @Transactional(readOnly = true)
    fun corteDeCaja(fecha: LocalDate = LocalDate.now()): CorteCaja {
        val ventas = ventasDelDia(fecha)
        fun totalDe(metodo: MetodoPago) =
            ventas.filter { it.metodoPago == metodo }.fold(BigDecimal.ZERO) { suma, venta -> suma + venta.total }
        return CorteCaja(fecha, ventas.size, totalDe(MetodoPago.EFECTIVO), totalDe(MetodoPago.TARJETA))
    }

    // HU 14: venta completa para la nota; null si no existe
    @Transactional(readOnly = true)
    fun buscarParaNota(id: Long): Venta? = ventaRepository.buscarConDetalle(id)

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
