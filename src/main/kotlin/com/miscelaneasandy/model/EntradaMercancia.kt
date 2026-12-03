package com.miscelaneasandy.model

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

// Entidad diseñada desde el Sprint 0; su módulo se desarrolla en el Sprint 3 (HU 12)
@Entity
@Table(name = "entradas_mercancia")
class EntradaMercancia(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_entrada")
    var id: Long? = null,

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_producto", nullable = false)
    var producto: Producto? = null,

    @ManyToOne
    @JoinColumn(name = "id_proveedor")
    var proveedor: Proveedor? = null,

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    var usuario: Usuario? = null,

    @Column(nullable = false)
    var cantidad: Int = 0,

    @Column(name = "costo_unitario", nullable = false, precision = 10, scale = 2)
    var costoUnitario: BigDecimal = BigDecimal.ZERO,

    @Column(name = "fecha_hora", nullable = false)
    var fechaHora: LocalDateTime = LocalDateTime.now()
)
