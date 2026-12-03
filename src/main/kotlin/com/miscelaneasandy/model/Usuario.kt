package com.miscelaneasandy.model

import jakarta.persistence.*

enum class Rol { ADMIN, OPERADOR }

@Entity
@Table(name = "usuarios")
class Usuario(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    var id: Long? = null,

    @Column(nullable = false, length = 100)
    var nombre: String = "",

    @Column(nullable = false, unique = true, length = 50)
    var usuario: String = "",

    @Column(name = "contrasena_hash", nullable = false, length = 255)
    var contrasenaHash: String = "",

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var rol: Rol = Rol.OPERADOR,

    @Column(nullable = false)
    var activo: Boolean = true
)
