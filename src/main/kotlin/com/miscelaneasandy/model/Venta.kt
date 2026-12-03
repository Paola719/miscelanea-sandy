package com.miscelaneasandy.model

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

enum class MetodoPago { EFECTIVO, TARJETA }

@Entity
@Table(name = "ventas")
class Venta(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta")
    var id: Long? = null,

    @Column(nullable = false, unique = true, length = 20)
    var folio: String = "",

    @Column(name = "fecha_hora", nullable = false)
    var fechaHora: LocalDateTime = LocalDateTime.now(),

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    var usuario: Usuario? = null,

    @Column(nullable = false, precision = 10, scale = 2)
    var total: BigDecimal = BigDecimal.ZERO,

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    var metodoPago: MetodoPago = MetodoPago.EFECTIVO,

    @OneToMany(mappedBy = "venta", cascade = [CascadeType.ALL], orphanRemoval = true)
    var detalles: MutableList<DetalleVenta> = mutableListOf()
) {
    // Liga el detalle con esta venta en ambos lados de la relación
    fun agregarDetalle(detalle: DetalleVenta) {
        detalle.venta = this
        detalles.add(detalle)
    }

    fun calcularTotal(): BigDecimal =
        detalles.fold(BigDecimal.ZERO) { acumulado, detalle -> acumulado + detalle.subtotal }
}
