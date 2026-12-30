package com.borja.bodegapedidos

import com.borja.bodegapedidos.data.local.room.PedidoItemEntity
import com.borja.bodegapedidos.domain.EtiquetasWhatsApp
import com.borja.bodegapedidos.domain.GrupoPedidoResumen
import com.borja.bodegapedidos.domain.ItemPedidoResumen
import com.borja.bodegapedidos.domain.PedidoRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PedidoRulesTest {

    private val etiquetas = EtiquetasWhatsApp(
        headerTitle = { "PEDIDO - $it" },
        headerDate = { "Fecha: $it" },
        correctedSuffix = { " (antes $it)" },
        footerTotal = { refs, units -> "Total: $refs referencias | $units unidades" },
        emptyOrder = "Sin referencias con cantidad mayor a 0."
    )

    @Test
    fun cantidadVigente_prioritizesCircledCorrection() {
        assertEquals(10, PedidoRules.cantidadVigente(10, null))
        assertEquals(1, PedidoRules.cantidadVigente(10, 1))
        assertEquals(0, PedidoRules.cantidadVigente(6, 0))
        assertEquals(0, PedidoRules.cantidadVigente(-3, null))
        assertTrue(PedidoRules.tienePedido(10, 1))
        assertFalse(PedidoRules.tienePedido(10, 0))
    }

    @Test
    fun parsePasosRapidos_parsesCsvAndFallsBack() {
        assertEquals(listOf(6, 12, 24, 48), PedidoRules.parsePasosRapidos("6, 12, 24, 48"))
        assertEquals(listOf(1, 6, 12, 24), PedidoRules.parsePasosRapidos("invalido, 0, -5"))
        assertEquals(listOf(1, 6, 12, 24), PedidoRules.parsePasosRapidos(""))
    }

    @Test
    fun resolverConflictoLww_keepsNewerTimestampAndPrefersLocalOnTie() {
        val local = PedidoItemEntity(
            id = "j1_p1",
            jornadaId = "j1",
            productoId = "p1",
            cantidadPedida = 6,
            actualizadoPor = "Yenci",
            updatedAt = 2_000L
        )
        val remotoAntiguo = local.copy(cantidadPedida = 12, actualizadoPor = "Emmanuel", updatedAt = 1_500L)
        val remotoEmpate = local.copy(cantidadPedida = 24, actualizadoPor = "Emmanuel", updatedAt = 2_000L)
        val remotoNuevo = local.copy(cantidadPedida = 18, actualizadoPor = "Emmanuel", updatedAt = 2_500L)

        assertEquals(remotoNuevo, PedidoRules.resolverConflictoLww(null, remotoNuevo))
        assertEquals(local, PedidoRules.resolverConflictoLww(local, remotoAntiguo))
        assertEquals(local, PedidoRules.resolverConflictoLww(local, remotoEmpate))
        assertEquals(remotoNuevo, PedidoRules.resolverConflictoLww(local, remotoNuevo))
    }

    @Test
    fun formatearMensajeWhatsApp_filtersZeroesGroupsAndAnnotatesCorrections() {
        val grupos = listOf(
            GrupoPedidoResumen(
                categoriaId = "delisabor-520",
                categoriaNombre = "Delisabor x 520",
                proveedor = "Delisabor",
                items = listOf(
                    ItemPedidoResumen("Coco", "C-01", 10, 1, false, "confirmar"),
                    ItemPedidoResumen("Banana", "C-02", 0, null, false, ""),
                    ItemPedidoResumen("Vainilla Blanca", "C-03", 25, 0, false, "")
                )
            ),
            GrupoPedidoResumen(
                categoriaId = "multigel",
                categoriaNombre = "Multigel",
                proveedor = "Multigel",
                items = listOf(
                    ItemPedidoResumen("Multigel x 500 gr", "M-02", 6, null, true, "")
                )
            )
        )

        val msg = PedidoRules.formatearMensajeWhatsApp("Revisión 30/12/2026", "30/12/2026", grupos, etiquetas)
        assertTrue(msg.contains("*PEDIDO - Revisión 30/12/2026*"))
        assertTrue(msg.contains("*Delisabor x 520*"))
        assertTrue(msg.contains("- Coco: 1 (antes 10) - confirmar"))
        assertFalse(msg.contains("Banana"))
        assertFalse(msg.contains("Vainilla Blanca"))
        assertTrue(msg.contains("*Multigel*"))
        assertTrue(msg.contains("- Multigel x 500 gr: 6"))
        assertTrue(msg.contains("Total: 2 referencias | 7 unidades"))
    }
}
