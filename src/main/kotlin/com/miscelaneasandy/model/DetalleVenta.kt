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
