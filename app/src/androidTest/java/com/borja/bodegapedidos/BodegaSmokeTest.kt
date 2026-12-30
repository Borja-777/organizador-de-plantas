package com.borja.bodegapedidos

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.borja.bodegapedidos.data.local.room.AppDatabase
import com.borja.bodegapedidos.data.repository.BodegaRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BodegaSmokeTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun asegurarDatosIniciales_seedsCatalogOnce() = runBlocking {
        val repo = BodegaRepository(db.bodegaDao())
        val jornadaId = repo.asegurarDatosIniciales("Revisión prueba", "Yenci")
        assertEquals(9, repo.categorias.first().size)
        assertEquals(106, repo.productos.first().size)

        repo.actualizarPedido(
            jornadaId = jornadaId,
            productoId = "delisabor-520_coco",
            cantidadPedida = 10,
            cantidadCorregida = 1,
            nota = "ajuste",
            operador = "Emmanuel"
        )
        val items = repo.observarItemsPorJornada(jornadaId).first()
        assertEquals(1, items.size)
        assertEquals(1, items.first().cantidadCorregida)
    }
}
