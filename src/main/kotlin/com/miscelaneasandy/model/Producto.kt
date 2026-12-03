package com.miscelaneasandy.model

import jakarta.persistence.*
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal

class StockInsuficienteException(nombreProducto: String) :
    RuntimeException("Stock insuficiente para $nombreProducto")

@Entity
@Table(name = "productos")
class Producto(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    var id: Long? = null,

    @field:NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false, length = 120)
    var nombre: String = "",

    @Column(length = 200)
    var descripcion: String? = null,

    @field:NotNull(message = "La categoría es obligatoria")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_categoria", nullable = false)
    var categoria: Categoria? = null,

    @ManyToOne
    @JoinColumn(name = "id_proveedor")
    var proveedor: Proveedor? = null,

    @field:NotNull(message = "El precio de compra es obligatorio")
    @field:DecimalMin(value = "0.00", message = "El precio de compra no puede ser negativo")
    @Column(name = "precio_compra", nullable = false, precision = 10, scale = 2)
    var precioCompra: BigDecimal? = null,

    @field:NotNull(message = "El precio de venta es obligatorio")
    @field:DecimalMin(value = "0.00", message = "El precio de venta no puede ser negativo")
    @Column(name = "precio_venta", nullable = false, precision = 10, scale = 2)
    var precioVenta: BigDecimal? = null,

    @field:Min(value = 0, message = "La existencia no puede ser negativa")
    @Column(name = "stock_actual", nullable = false)
    var stockActual: Int = 0,

    @field:Min(value = 0, message = "El stock mínimo no puede ser negativo")
    @Column(name = "stock_minimo", nullable = false)
    var stockMinimo: Int = 5,

    @Column(name = "unidad_medida", nullable = false, length = 20)
    var unidadMedida: String = "pieza",

    // Baja lógica: el producto deja de mostrarse, pero se conserva su historial de ventas
    @Column(nullable = false)
    var activo: Boolean = true
) {
    fun estaPorAgotarse(): Boolean = stockActual <= stockMinimo

    fun descontarStock(cantidad: Int) {
        require(cantidad > 0) { "La cantidad debe ser mayor a cero" }
        if (cantidad > stockActual) throw StockInsuficienteException(nombre)
        stockActual -= cantidad
    }

    fun agregarStock(cantidad: Int) {
        require(cantidad > 0) { "La cantidad debe ser mayor a cero" }
        stockActual += cantidad
    }
}
