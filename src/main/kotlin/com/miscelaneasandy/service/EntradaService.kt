package com.miscelaneasandy.service

import com.miscelaneasandy.dto.EntradaFormulario
import com.miscelaneasandy.model.EntradaMercancia
import com.miscelaneasandy.model.Proveedor
import com.miscelaneasandy.model.Usuario
import com.miscelaneasandy.repository.EntradaMercanciaRepository
import com.miscelaneasandy.repository.ProductoRepository
import com.miscelaneasandy.repository.ProveedorRepository
import com.miscelaneasandy.repository.UsuarioRepository
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class EntradaService(
    private val entradaRepository: EntradaMercanciaRepository,
    private val productoRepository: ProductoRepository,
    private val proveedorRepository: ProveedorRepository,
    private val usuarioRepository: UsuarioRepository
) {
    /**
     * Suma la cantidad a la existencia y guarda la entrada en una sola transacción.
     * El producto se bloquea igual que al vender, para no perder piezas si hay una venta a la vez.
     */
    @Transactional
    fun registrar(usuario: Usuario, formulario: EntradaFormulario): EntradaMercancia {
        val cantidad = requireNotNull(formulario.cantidad) { "La cantidad es obligatoria" }
        val producto = requireNotNull(formulario.idProducto?.let { productoRepository.buscarParaVender(it) }) {
            "Producto no encontrado"
        }
        require(producto.activo) { "El producto ${producto.nombre} está dado de baja" }
        val proveedor = formulario.idProveedor?.let {
            requireNotNull(proveedorRepository.findById(it).orElse(null)) { "Proveedor no encontrado" }
        }

        producto.agregarStock(cantidad)
        return entradaRepository.save(
            EntradaMercancia(
                producto = producto,
                proveedor = proveedor,
                usuario = usuario,
                cantidad = cantidad,
                costoUnitario = formulario.costoUnitario ?: requireNotNull(producto.precioCompra)
            )
        )
    }

    // Usuario con sesión iniciada que queda registrado en la entrada
    @Transactional(readOnly = true)
    fun buscarUsuario(nombreUsuario: String): Usuario? =
        usuarioRepository.findByUsuarioAndActivoTrue(nombreUsuario)

    @Transactional(readOnly = true)
    fun proveedores(): List<Proveedor> = proveedorRepository.findAll(Sort.by("nombre"))
}
