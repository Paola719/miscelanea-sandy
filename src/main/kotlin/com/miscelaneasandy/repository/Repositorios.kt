package com.miscelaneasandy.repository

import com.miscelaneasandy.model.*
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDateTime

interface UsuarioRepository : JpaRepository<Usuario, Long> {
    fun findByUsuarioAndActivoTrue(usuario: String): Usuario?
    fun existsByUsuario(usuario: String): Boolean
}

interface CategoriaRepository : JpaRepository<Categoria, Long> {
    fun findAllByOrderByNombreAsc(): List<Categoria>
    fun existsByNombreIgnoreCase(nombre: String): Boolean
}

interface ProveedorRepository : JpaRepository<Proveedor, Long> {
    fun findAllByOrderByNombreAsc(): List<Proveedor>
}

interface ProductoRepository : JpaRepository<Producto, Long> {
    fun findByActivoTrueOrderByNombreAsc(): List<Producto>
    fun findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(texto: String): List<Producto>
    fun findByActivoTrueAndCategoriaIdOrderByNombreAsc(idCategoria: Long): List<Producto>

    // Aparta el renglón (SELECT ... FOR UPDATE) hasta que termine la transacción de la venta
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    fun buscarParaVender(@Param("id") id: Long): Producto?
}

interface VentaRepository : JpaRepository<Venta, Long> {
    // "desde" incluido y "hasta" excluido: una venta a las 00:00 cuenta solo en el día que empieza
    fun findByFechaHoraGreaterThanEqualAndFechaHoraLessThanOrderByFechaHoraDesc(
        desde: LocalDateTime,
        hasta: LocalDateTime
    ): List<Venta>
    fun existsByFolio(folio: String): Boolean

    // Trae la venta con sus líneas y productos para mostrar la nota
    @Query(
        "select v from Venta v join fetch v.usuario left join fetch v.detalles d " +
            "left join fetch d.producto where v.id = :id order by d.id"
    )
    fun buscarConDetalle(@Param("id") id: Long): Venta?
}

interface DetalleVentaRepository : JpaRepository<DetalleVenta, Long>

interface EntradaMercanciaRepository : JpaRepository<EntradaMercancia, Long>
