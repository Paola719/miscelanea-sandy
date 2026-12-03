package com.miscelaneasandy.model

import jakarta.persistence.*

@Entity
@Table(name = "proveedores")
class Proveedor(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_proveedor")
    var id: Long? = null,

    @Column(nullable = false, length = 100)
    var nombre: String = "",

    @Column(length = 15)
    var telefono: String? = null,

    @Column(length = 150)
    var direccion: String? = null
)
