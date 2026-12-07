package com.miscelaneasandy.repository

import com.miscelaneasandy.model.Categoria
import com.miscelaneasandy.model.Producto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class ProductoRepositoryTest {

    @Autowired
    private lateinit var productoRepository: ProductoRepository

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    private lateinit var bebidas: Categoria
    private lateinit var limpieza: Categoria

    @BeforeEach
    fun prepararCatalogo() {
        bebidas = categoriaRepository.save(Categoria(nombre = "Bebidas"))
        limpieza = categoriaRepository.save(Categoria(nombre = "Limpieza"))
        crear("Refresco COCA light", bebidas)
        crear("Coca-Cola 600 ml", bebidas)
        crear("Jabón de barra", limpieza)
        crear("Coca de vainilla", bebidas, activo = false)
    }

    private fun crear(nombre: String, categoria: Categoria, activo: Boolean = true) {
        productoRepository.save(
            Producto(
                nombre = nombre,
                categoria = categoria,
                precioCompra = BigDecimal("10.00"),
                precioVenta = BigDecimal("15.00"),
                activo = activo
            )
        )
    }

    @Test
    fun `el listado regresa solo los productos activos ordenados por nombre`() {
        val nombres = productoRepository.findByActivoTrueOrderByNombreAsc().map { it.nombre }

        assertEquals(listOf("Coca-Cola 600 ml", "Jabón de barra", "Refresco COCA light"), nombres)
    }

    @Test
    fun `la busqueda por nombre no distingue mayusculas ni regresa productos dados de baja`() {
        val nombres = productoRepository.findByActivoTrueAndNombreContainingIgnoreCaseOrderByNombreAsc("cOcA")
            .map { it.nombre }

        assertEquals(listOf("Coca-Cola 600 ml", "Refresco COCA light"), nombres)
    }

    @Test
    fun `la consulta por categoria regresa solo sus productos activos`() {
        val deBebidas = productoRepository.findByActivoTrueAndCategoriaIdOrderByNombreAsc(bebidas.id!!)
        val deLimpieza = productoRepository.findByActivoTrueAndCategoriaIdOrderByNombreAsc(limpieza.id!!)

        assertEquals(listOf("Coca-Cola 600 ml", "Refresco COCA light"), deBebidas.map { it.nombre })
        assertEquals(listOf("Jabón de barra"), deLimpieza.map { it.nombre })
    }
}
