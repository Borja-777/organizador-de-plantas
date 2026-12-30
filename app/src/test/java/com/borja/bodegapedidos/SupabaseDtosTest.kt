package com.borja.bodegapedidos

import com.borja.bodegapedidos.data.local.room.PedidoItemEntity
import com.borja.bodegapedidos.data.local.room.ProductoEntity
import com.borja.bodegapedidos.data.remote.SupabaseApiClient
import com.borja.bodegapedidos.data.remote.dto.PedidoItemDto
import com.borja.bodegapedidos.data.remote.dto.ProductoDto
import com.borja.bodegapedidos.data.remote.dto.SiigoSyncResponseDto
import com.borja.bodegapedidos.data.remote.dto.toDto
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseDtosTest {
    private val json = SupabaseApiClient.defaultJson

    @Test
    fun productoDto_roundTripsSnakeCaseFields() {
        val original = ProductoEntity(
            id = "fruto-aroma-500_arequipe",
            siigoId = "siigo-abc-123",
            codigoSiigo = "FA-500-ARQ",
            nombre = "Arequipe",
            categoriaId = "fruto-aroma-500",
            stockSiigo = 12.5,
            bodegaSiigo = "Principal",
            unidad = "FRASCO",
            activo = true,
            ordenEnCategoria = 1,
            siigoSyncedAt = 1_767_120_000_000L,
            updatedAt = 1_767_120_000_000L
        )
        val encoded = json.encodeToString(original.toDto())
        assertTrue(encoded.contains("\"siigo_id\":\"siigo-abc-123\""))
        assertTrue(encoded.contains("\"stock_siigo\":12.5"))

        val decoded = json.decodeFromString<ProductoDto>(encoded).toEntity()
        assertEquals(original, decoded)
    }

    @Test
    fun pedidoItemDto_roundTripsCorrectionAndSyncFields() {
        val original = PedidoItemEntity(
            id = "j1_p1",
            jornadaId = "j1",
            productoId = "p1",
            inventarioFisico = 2,
            cantidadPedida = 10,
            cantidadCorregida = 1,
            verificado = true,
            nota = "Revisar lote",
            actualizadoPor = "Emmanuel",
            updatedAt = 1_767_120_500_000L,
            syncStatus = "SYNCED"
        )
        val encoded = json.encodeToString(original.toDto())
        assertTrue(encoded.contains("\"cantidad_corregida\":1"))
        val decoded = json.decodeFromString<PedidoItemDto>(encoded).toEntity()
        assertEquals(original, decoded)
    }

    @Test
    fun siigoSyncResponseDto_deserializesIgnoringUnknownKeys() {
        val raw = """
            {
              "ok": true,
              "processed_count": 142,
              "created_count": 36,
              "updated_count": 106,
              "synced_at": "2026-12-30T19:00:00Z",
              "extra_field": "ignored"
            }
        """.trimIndent()

        val dto = json.decodeFromString<SiigoSyncResponseDto>(raw)
        assertTrue(dto.ok)
        assertEquals(142, dto.processedCount)
        assertEquals(36, dto.createdCount)
        assertEquals(106, dto.updatedCount)
    }
}
