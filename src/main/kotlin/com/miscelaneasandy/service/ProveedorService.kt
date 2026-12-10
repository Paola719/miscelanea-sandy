package com.miscelaneasandy.service

import com.miscelaneasandy.model.Proveedor
import com.miscelaneasandy.repository.ProveedorRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ProveedorService(private val proveedorRepository: ProveedorRepository) {

    @Transactional(readOnly = true)
    fun listar(): List<Proveedor> = proveedorRepository.findAllByOrderByNombreAsc()

    @Transactional(readOnly = true)
    fun buscarPorId(id: Long): Proveedor =
        proveedorRepository.findById(id).orElseThrow { NoSuchElementException("Proveedor no encontrado: $id") }

    // Alta o edición. Los campos opcionales que llegan en blanco se guardan como nulos
    @Transactional
    fun guardar(proveedor: Proveedor): Proveedor {
        proveedor.nombre = proveedor.nombre.trim()
        proveedor.telefono = proveedor.telefono?.trim()?.ifEmpty { null }
        proveedor.direccion = proveedor.direccion?.trim()?.ifEmpty { null }
        // Al editar se exige que el proveedor exista
        proveedor.id?.let { buscarPorId(it) }
        return proveedorRepository.save(proveedor)
    }
}
