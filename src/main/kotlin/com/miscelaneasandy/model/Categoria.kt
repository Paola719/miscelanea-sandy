package com.miscelaneasandy.model

import jakarta.persistence.*

@Entity
@Table(name = "categorias")
class Categoria(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    var id: Long? = null,

    @Column(nullable = false, length = 60)
    var nombre: String = "",

    @Column(length = 150)
    var descripcion: String? = null
)
