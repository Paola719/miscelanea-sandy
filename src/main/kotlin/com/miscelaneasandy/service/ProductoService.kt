package com.miscelaneasandy.service

import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.model.Producto
import com.miscelaneasandy.repository.CategoriaRepository
import com.miscelaneasandy.repository.ProductoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProductoService(
    private val productoRepository: ProductoRepository,
    private val categoriaRepository: CategoriaRepository
) {
    // Catálogo: solo productos activos, con filtro opcional por nombre y por categoría
    @Transactional(readOnly = true)
    fun listar(filtro: String?, idCategoria: Long? = null): List<Producto> {
        val productos = if (filtro.isNullOrBlank()) productoRepository.findByActivoTrueOrderByNombreAsc()
        else productoRepository.findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc(filtro.trim())
        return if (idCategoria == null) productos else productos.filter { it.categoria?.id == idCategoria }
    }

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): Producto =
        productoRepository.findById(id).orElseThrow { IllegalArgumentException("Producto no encontrado: $id") }

    @Transactional(readOnly = true)
    fun categorias(): List<Categoria> = categoriaRepository.findAllByOrderByNombreAsc()

    @Transactional
    fun guardar(producto: Producto): Producto = productoRepository.save(producto)

    // Baja lógica: no se borra el registro para no romper el historial de ventas
    @Transactional
    fun darDeBaja(id: Long) {
        val producto = buscarPorId(id)
        producto.activo = false
        productoRepository.save(producto)
    }

    @Transactional(readOnly = true)
    fun porAgotarse(): List<Producto> =
        productoRepository.findByActivoTrueOrderByNombreAsc().filter { it.estaPorAgotarse() }
}
