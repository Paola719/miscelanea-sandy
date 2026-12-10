package com.miscelaneasandy.model

import jakarta.persistence.*
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Entity
@Table(name = "proveedores")
class Proveedor(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_proveedor")
    var id: Long? = null,

    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    @Column(nullable = false, length = 100)
    var nombre: String = "",

    @field:Size(max = 15, message = "El teléfono admite hasta 15 caracteres")
    @Column(length = 15)
    var telefono: String? = null,

    @field:Size(max = 150, message = "La dirección admite hasta 150 caracteres")
    @Column(length = 150)
    var direccion: String? = null
)
