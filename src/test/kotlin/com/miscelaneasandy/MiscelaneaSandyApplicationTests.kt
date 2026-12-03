package com.miscelaneasandy

import com.miscelaneasandy.repository.CategoriaRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

@SpringBootTest
@ActiveProfiles("test")
class MiscelaneaSandyApplicationTests {

    @Autowired
    private lateinit var categoriaRepository: CategoriaRepository

    @Test
    fun `el contexto levanta y quedan las categorias basicas`() {
        assertEquals(
            setOf("Bebidas", "Abarrotes", "Limpieza", "Botanas", "Lácteos"),
            categoriaRepository.findAll().map { it.nombre }.toSet()
        )
    }
}
