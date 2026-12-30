package com.borja.bodegapedidos

import com.borja.bodegapedidos.data.local.room.CatalogoInicial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoInicialTest {

    @Test
    fun catalogoInicial_hasAllEightSheetCategoriesPlusUnclassified() {
        val cats = CatalogoInicial.categorias()
        val ids = cats.map { it.id }.toSet()

        assertEquals(9, cats.size)
        assertEquals(9, ids.size)
        assertTrue(ids.contains("fruto-aroma-500"))
        assertTrue(ids.contains("colorantes-25g"))
        assertTrue(ids.contains("colorantes-caja"))
        assertTrue(ids.contains("delisabor-70"))
        assertTrue(ids.contains("delisabor-520"))
        assertTrue(ids.contains("saborama-130"))
        assertTrue(ids.contains("saborama-500"))
        assertTrue(ids.contains("multigel"))
        assertTrue(ids.contains(CatalogoInicial.CATEGORIA_SIN_CLASIFICAR))
    }

    @Test
    fun catalogoInicial_hasUniqueProductIdsAndValidCategoryLinks() {
        val catIds = CatalogoInicial.categorias().map { it.id }.toSet()
        val productos = CatalogoInicial.productos()
        val prodIds = productos.map { it.id }.toSet()

        assertEquals(106, productos.size)
        assertEquals(productos.size, prodIds.size)
        productos.forEach { prod ->
            assertTrue("Categoría inválida en ${prod.id}", prod.categoriaId in catIds)
            assertTrue("Nombre vacío en ${prod.id}", prod.nombre.isNotBlank())
        }
    }
}
