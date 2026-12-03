package com.miscelaneasandy.repository

import com.miscelaneasandy.model.*
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDateTime

interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByUsuarioAndActivoTrue(usuario: String): Usuario?
    fun existsByUsuario(usuario: String): Boolean
}

interface CategoriaRepository : JpaRepository<Categoria, Long> {
    fun findAllByOrderByNombreAsc(): List<Categoria>
    fun existsByNombreIgnoreCase(nombre: String): Boolean
}

interface ProveedorRepository : JpaRepository<Proveedor, Long>

interface ProductoRepository : JpaRepository<Producto, Long> {
    fun findByActivoTrueOrderByNombreAsc(): List<Producto>
    fun findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(texto: String): List<Producto>
    fun findByActivoTrueAndCategoriaIdOrderByNombreAsc(idCategoria: Long): List<Producto>
}

interface VentaRepository : JpaRepository<Venta, Long> {
    fun findByFechaHoraBetweenOrderByFechaHoraDesc(desde: LocalDateTime, hasta: LocalDateTime): List<Venta>
    fun existsByFolio(folio: String): Boolean
}

interface DetalleVentaRepository : JpaRepository<DetalleVenta, Long>

interface EntradaMercanciaRepository : JpaRepository<EntradaMercancia, Long>
