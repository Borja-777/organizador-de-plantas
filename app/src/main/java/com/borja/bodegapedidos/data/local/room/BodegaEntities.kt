package com.borja.bodegapedidos.data.local.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categorias")
data class CategoriaEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val proveedor: String,
    val orden: Int,
    val pasosRapidos: String,
    val activa: Boolean = true,
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "productos",
    indices = [
        Index(value = ["categoriaId"]),
        Index(value = ["siigoId"], unique = true)
    ]
)
data class ProductoEntity(
    @PrimaryKey val id: String,
    val siigoId: String? = null,
    val codigoSiigo: String = "",
    val nombre: String,
    val categoriaId: String,
    val stockSiigo: Double = 0.0,
    val bodegaSiigo: String? = null,
    val unidad: String = "UND",
    val activo: Boolean = true,
    val ordenEnCategoria: Int = 0,
    val siigoSyncedAt: Long? = null,
    val updatedAt: Long = 0L
)

@Entity(tableName = "jornadas_pedido")
data class JornadaPedidoEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val estado: String = ESTADO_BORRADOR,
    val creadoPor: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = SYNC_PENDING_PUSH
) {
    companion object {
        const val ESTADO_BORRADOR = "BORRADOR"
        const val ESTADO_ENVIADO = "ENVIADO"
        const val ESTADO_CERRADO = "CERRADO"
        const val SYNC_SYNCED = "SYNCED"
        const val SYNC_PENDING_PUSH = "PENDING_PUSH"
    }
}

@Entity(
    tableName = "pedido_items",
    indices = [
        Index(value = ["jornadaId"]),
        Index(value = ["productoId"]),
        Index(value = ["syncStatus"])
    ]
)
data class PedidoItemEntity(
    @PrimaryKey val id: String,
    val jornadaId: String,
    val productoId: String,
    val inventarioFisico: Int? = null,
    val cantidadPedida: Int = 0,
    val cantidadCorregida: Int? = null,
    val verificado: Boolean = false,
    val nota: String = "",
    val actualizadoPor: String = "",
    val updatedAt: Long,
    val syncStatus: String = JornadaPedidoEntity.SYNC_PENDING_PUSH
) {
    companion object {
        fun buildId(jornadaId: String, productoId: String): String = "${jornadaId}_${productoId}"
    }
}
