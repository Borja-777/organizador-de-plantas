package com.borja.bodegapedidos.data.remote.dto

import com.borja.bodegapedidos.data.local.room.CategoriaEntity
import com.borja.bodegapedidos.data.local.room.JornadaPedidoEntity
import com.borja.bodegapedidos.data.local.room.PedidoItemEntity
import com.borja.bodegapedidos.data.local.room.ProductoEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.OffsetDateTime

object TimestampCodec {
    fun toIso(epochMs: Long): String = Instant.ofEpochMilli(epochMs.coerceAtLeast(0L)).toString()

    fun fromIso(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return try {
            Instant.parse(iso).toEpochMilli()
        } catch (_: Exception) {
            try {
                OffsetDateTime.parse(iso).toInstant().toEpochMilli()
            } catch (_: Exception) {
                0L
            }
        }
    }
}

@Serializable
data class CategoriaDto(
    val id: String,
    val nombre: String,
    val proveedor: String = "",
    val orden: Int = 0,
    @SerialName("pasos_rapidos") val pasosRapidos: String = "1,6,12,24",
    val activa: Boolean = true,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun toEntity(): CategoriaEntity = CategoriaEntity(
        id = id,
        nombre = nombre,
        proveedor = proveedor,
        orden = orden,
        pasosRapidos = pasosRapidos,
        activa = activa,
        updatedAt = TimestampCodec.fromIso(updatedAt)
    )
}

fun CategoriaEntity.toDto(): CategoriaDto = CategoriaDto(
    id = id,
    nombre = nombre,
    proveedor = proveedor,
    orden = orden,
    pasosRapidos = pasosRapidos,
    activa = activa,
    updatedAt = TimestampCodec.toIso(updatedAt)
)

@Serializable
data class ProductoDto(
    val id: String,
    @SerialName("siigo_id") val siigoId: String? = null,
    @SerialName("codigo_siigo") val codigoSiigo: String = "",
    val nombre: String,
    @SerialName("categoria_id") val categoriaId: String,
    @SerialName("stock_siigo") val stockSiigo: Double = 0.0,
    @SerialName("bodega_siigo") val bodegaSiigo: String? = null,
    val unidad: String = "UND",
    val activo: Boolean = true,
    @SerialName("orden_en_categoria") val ordenEnCategoria: Int = 0,
    @SerialName("siigo_synced_at") val siigoSyncedAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun toEntity(): ProductoEntity = ProductoEntity(
        id = id,
        siigoId = siigoId,
        codigoSiigo = codigoSiigo,
        nombre = nombre,
        categoriaId = categoriaId,
        stockSiigo = stockSiigo,
        bodegaSiigo = bodegaSiigo,
        unidad = unidad,
        activo = activo,
        ordenEnCategoria = ordenEnCategoria,
        siigoSyncedAt = siigoSyncedAt?.let { TimestampCodec.fromIso(it) }?.takeIf { it > 0L },
        updatedAt = TimestampCodec.fromIso(updatedAt)
    )
}

fun ProductoEntity.toDto(): ProductoDto = ProductoDto(
    id = id,
    siigoId = siigoId,
    codigoSiigo = codigoSiigo,
    nombre = nombre,
    categoriaId = categoriaId,
    stockSiigo = stockSiigo,
    bodegaSiigo = bodegaSiigo,
    unidad = unidad,
    activo = activo,
    ordenEnCategoria = ordenEnCategoria,
    siigoSyncedAt = siigoSyncedAt?.let { TimestampCodec.toIso(it) },
    updatedAt = TimestampCodec.toIso(updatedAt)
)

@Serializable
data class JornadaPedidoDto(
    val id: String,
    val titulo: String,
    val estado: String = JornadaPedidoEntity.ESTADO_BORRADOR,
    @SerialName("creado_por") val creadoPor: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun toEntity(syncStatus: String = JornadaPedidoEntity.SYNC_SYNCED): JornadaPedidoEntity =
        JornadaPedidoEntity(
            id = id,
            titulo = titulo,
            estado = estado,
            creadoPor = creadoPor,
            createdAt = TimestampCodec.fromIso(createdAt),
            updatedAt = TimestampCodec.fromIso(updatedAt),
            syncStatus = syncStatus
        )
}

fun JornadaPedidoEntity.toDto(): JornadaPedidoDto = JornadaPedidoDto(
    id = id,
    titulo = titulo,
    estado = estado,
    creadoPor = creadoPor,
    createdAt = TimestampCodec.toIso(createdAt),
    updatedAt = TimestampCodec.toIso(updatedAt)
)

@Serializable
data class PedidoItemDto(
    val id: String,
    @SerialName("jornada_id") val jornadaId: String,
    @SerialName("producto_id") val productoId: String,
    @SerialName("inventario_fisico") val inventarioFisico: Int? = null,
    @SerialName("cantidad_pedida") val cantidadPedida: Int = 0,
    @SerialName("cantidad_corregida") val cantidadCorregida: Int? = null,
    val verificado: Boolean = false,
    val nota: String = "",
    @SerialName("actualizado_por") val actualizadoPor: String = "",
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun toEntity(syncStatus: String = JornadaPedidoEntity.SYNC_SYNCED): PedidoItemEntity =
        PedidoItemEntity(
            id = id,
            jornadaId = jornadaId,
            productoId = productoId,
            inventarioFisico = inventarioFisico,
            cantidadPedida = cantidadPedida,
            cantidadCorregida = cantidadCorregida,
            verificado = verificado,
            nota = nota,
            actualizadoPor = actualizadoPor,
            updatedAt = TimestampCodec.fromIso(updatedAt),
            syncStatus = syncStatus
        )
}

fun PedidoItemEntity.toDto(): PedidoItemDto = PedidoItemDto(
    id = id,
    jornadaId = jornadaId,
    productoId = productoId,
    inventarioFisico = inventarioFisico,
    cantidadPedida = cantidadPedida,
    cantidadCorregida = cantidadCorregida,
    verificado = verificado,
    nota = nota,
    actualizadoPor = actualizadoPor,
    updatedAt = TimestampCodec.toIso(updatedAt)
)

@Serializable
data class SiigoSyncRequestDto(
    @SerialName("warehouse_id") val warehouseId: String? = null
)

@Serializable
data class SiigoSyncResponseDto(
    val ok: Boolean = false,
    @SerialName("processed_count") val processedCount: Int = 0,
    @SerialName("created_count") val createdCount: Int = 0,
    @SerialName("updated_count") val updatedCount: Int = 0,
    @SerialName("synced_at") val syncedAt: String? = null,
    val message: String? = null
)

@Serializable
data class SupabaseAuthRequestDto(
    val email: String,
    val password: String
)

@Serializable
data class SupabaseAuthResponseDto(
    @SerialName("access_token") val accessToken: String = "",
    @SerialName("refresh_token") val refreshToken: String = ""
)
