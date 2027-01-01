package com.borja.bodegapedidos.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BodegaDao {

    @Query("SELECT * FROM categorias WHERE activa = 1 ORDER BY orden ASC, nombre ASC")
    fun observarCategorias(): Flow<List<CategoriaEntity>>

    @Query("SELECT COUNT(*) FROM categorias")
    suspend fun contarCategorias(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategorias(categorias: List<CategoriaEntity>)

    @Query("SELECT * FROM productos WHERE activo = 1 ORDER BY ordenEnCategoria ASC, nombre ASC")
    fun observarProductos(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos")
    suspend fun obtenerTodosLosProductos(): List<ProductoEntity>

    @Query("SELECT * FROM productos WHERE id = :productoId LIMIT 1")
    suspend fun obtenerProductoPorId(productoId: String): ProductoEntity?

    @Query("SELECT * FROM productos WHERE siigoId = :siigoId LIMIT 1")
    suspend fun obtenerProductoPorSiigoId(siigoId: String): ProductoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducto(producto: ProductoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProductos(productos: List<ProductoEntity>)

    @Query("DELETE FROM productos WHERE id IN (:ids)")
    suspend fun deleteProductosByIds(ids: List<String>)

    @Query("SELECT * FROM jornadas_pedido ORDER BY createdAt DESC")
    fun observarJornadas(): Flow<List<JornadaPedidoEntity>>

    @Query("SELECT COUNT(*) FROM jornadas_pedido")
    suspend fun contarJornadas(): Int

    @Query("SELECT * FROM jornadas_pedido WHERE id = :id LIMIT 1")
    suspend fun obtenerJornadaPorId(id: String): JornadaPedidoEntity?

    @Query("SELECT * FROM jornadas_pedido WHERE syncStatus = :pendingStatus")
    suspend fun obtenerJornadasPendientes(
        pendingStatus: String = JornadaPedidoEntity.SYNC_PENDING_PUSH
    ): List<JornadaPedidoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJornada(jornada: JornadaPedidoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJornadas(jornadas: List<JornadaPedidoEntity>)

    @Query("UPDATE jornadas_pedido SET syncStatus = :syncedStatus WHERE id IN (:ids)")
    suspend fun marcarJornadasSincronizadas(
        ids: List<String>,
        syncedStatus: String = JornadaPedidoEntity.SYNC_SYNCED
    )

    @Query("SELECT * FROM pedido_items WHERE jornadaId = :jornadaId")
    fun observarItemsPorJornada(jornadaId: String): Flow<List<PedidoItemEntity>>

    @Query("SELECT * FROM pedido_items WHERE jornadaId = :jornadaId")
    suspend fun obtenerItemsPorJornada(jornadaId: String): List<PedidoItemEntity>

    @Query("SELECT * FROM pedido_items WHERE id = :itemId LIMIT 1")
    suspend fun obtenerItemPorId(itemId: String): PedidoItemEntity?

    @Query("SELECT * FROM pedido_items WHERE syncStatus = :pendingStatus")
    suspend fun obtenerItemsPendientes(
        pendingStatus: String = JornadaPedidoEntity.SYNC_PENDING_PUSH
    ): List<PedidoItemEntity>

    @Query("SELECT COUNT(*) FROM pedido_items WHERE syncStatus = :pendingStatus")
    fun observarCantidadItemsPendientes(
        pendingStatus: String = JornadaPedidoEntity.SYNC_PENDING_PUSH
    ): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: PedidoItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<PedidoItemEntity>)

    @Query("UPDATE pedido_items SET syncStatus = :syncedStatus WHERE id IN (:ids) AND updatedAt <= :maxUpdatedAt")
    suspend fun marcarItemsSincronizados(
        ids: List<String>,
        maxUpdatedAt: Long,
        syncedStatus: String = JornadaPedidoEntity.SYNC_SYNCED
    )
}
