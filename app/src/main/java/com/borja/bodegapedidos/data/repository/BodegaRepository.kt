package com.borja.bodegapedidos.data.repository

import com.borja.bodegapedidos.data.local.room.BodegaDao
import com.borja.bodegapedidos.data.local.room.CatalogoInicial
import com.borja.bodegapedidos.data.local.room.CategoriaEntity
import com.borja.bodegapedidos.data.local.room.JornadaPedidoEntity
import com.borja.bodegapedidos.data.local.room.PedidoItemEntity
import com.borja.bodegapedidos.data.local.room.ProductoEntity
import com.borja.bodegapedidos.data.remote.SupabaseApiClient
import com.borja.bodegapedidos.data.remote.SupabaseConfig
import com.borja.bodegapedidos.data.remote.dto.toDto
import com.borja.bodegapedidos.domain.PedidoRules
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class TeamSyncResult(
    val pushedCount: Int,
    val pulledCount: Int,
    val syncedAtMs: Long
)

data class SiigoSyncResult(
    val processedCount: Int,
    val createdCount: Int,
    val updatedCount: Int,
    val syncedAtMs: Long
)

class BodegaRepository(
    private val dao: BodegaDao,
    private val apiClient: SupabaseApiClient = SupabaseApiClient(),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    val categorias: Flow<List<CategoriaEntity>> = dao.observarCategorias()
    val productos: Flow<List<ProductoEntity>> = dao.observarProductos()
    val jornadas: Flow<List<JornadaPedidoEntity>> = dao.observarJornadas()
    val pendingSyncCount: Flow<Int> = dao.observarCantidadItemsPendientes()

    fun observarItemsPorJornada(jornadaId: String): Flow<List<PedidoItemEntity>> =
        dao.observarItemsPorJornada(jornadaId)

    suspend fun asegurarDatosIniciales(tituloJornadaInicial: String, operador: String): String {
        val now = clockMs()
        if (dao.contarCategorias() == 0) {
            dao.upsertCategorias(CatalogoInicial.categorias(now))
        }
        if (dao.obtenerTodosLosProductos().isEmpty()) {
            dao.upsertProductos(CatalogoInicial.productos(now))
        }
        if (dao.contarJornadas() == 0) {
            dao.upsertJornada(
                JornadaPedidoEntity(
                    id = CatalogoInicial.JORNADA_INICIAL_ID,
                    titulo = tituloJornadaInicial,
                    estado = JornadaPedidoEntity.ESTADO_BORRADOR,
                    creadoPor = operador,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = JornadaPedidoEntity.SYNC_PENDING_PUSH
                )
            )
            return CatalogoInicial.JORNADA_INICIAL_ID
        }
        return CatalogoInicial.JORNADA_INICIAL_ID
    }

    suspend fun crearNuevaJornada(titulo: String, operador: String): JornadaPedidoEntity {
        val now = clockMs()
        val jornada = JornadaPedidoEntity(
            id = "jornada-${UUID.randomUUID()}",
            titulo = titulo.trim(),
            estado = JornadaPedidoEntity.ESTADO_BORRADOR,
            creadoPor = operador,
            createdAt = now,
            updatedAt = now,
            syncStatus = JornadaPedidoEntity.SYNC_PENDING_PUSH
        )
        dao.upsertJornada(jornada)
        return jornada
    }

    suspend fun cambiarEstadoJornada(jornadaId: String, nuevoEstado: String) {
        val actual = dao.obtenerJornadaPorId(jornadaId) ?: return
        dao.upsertJornada(
            actual.copy(
                estado = nuevoEstado,
                updatedAt = clockMs(),
                syncStatus = JornadaPedidoEntity.SYNC_PENDING_PUSH
            )
        )
    }

    suspend fun actualizarInventarioFisico(
        jornadaId: String,
        productoId: String,
        inventarioFisico: Int?,
        operador: String
    ) {
        val itemId = PedidoItemEntity.buildId(jornadaId, productoId)
        val existing = dao.obtenerItemPorId(itemId)
        val now = clockMs()
        val updated = (existing ?: PedidoItemEntity(
            id = itemId,
            jornadaId = jornadaId,
            productoId = productoId,
            updatedAt = now
        )).copy(
            inventarioFisico = inventarioFisico?.coerceAtLeast(0),
            actualizadoPor = operador,
            updatedAt = now,
            syncStatus = JornadaPedidoEntity.SYNC_PENDING_PUSH
        )
        dao.upsertItem(updated)
    }

    suspend fun actualizarPedido(
        jornadaId: String,
        productoId: String,
        cantidadPedida: Int,
        cantidadCorregida: Int?,
        nota: String,
        operador: String
    ) {
        val itemId = PedidoItemEntity.buildId(jornadaId, productoId)
        val existing = dao.obtenerItemPorId(itemId)
        val now = clockMs()
        val updated = (existing ?: PedidoItemEntity(
            id = itemId,
            jornadaId = jornadaId,
            productoId = productoId,
            updatedAt = now
        )).copy(
            cantidadPedida = cantidadPedida.coerceAtLeast(0),
            cantidadCorregida = cantidadCorregida?.coerceAtLeast(0),
            nota = nota.trim(),
            actualizadoPor = operador,
            updatedAt = now,
            syncStatus = JornadaPedidoEntity.SYNC_PENDING_PUSH
        )
        dao.upsertItem(updated)
    }

    suspend fun toggleVerificado(
        jornadaId: String,
        productoId: String,
        operador: String
    ) {
        val itemId = PedidoItemEntity.buildId(jornadaId, productoId)
        val existing = dao.obtenerItemPorId(itemId)
        val now = clockMs()
        val updated = (existing ?: PedidoItemEntity(
            id = itemId,
            jornadaId = jornadaId,
            productoId = productoId,
            updatedAt = now
        )).copy(
            verificado = !(existing?.verificado ?: false),
            actualizadoPor = operador,
            updatedAt = now,
            syncStatus = JornadaPedidoEntity.SYNC_PENDING_PUSH
        )
        dao.upsertItem(updated)
    }

    suspend fun agregarProductoManual(
        nombre: String,
        codigoSiigo: String,
        unidad: String,
        categoriaId: String
    ): ProductoEntity {
        val now = clockMs()
        val producto = ProductoEntity(
            id = "manual-${UUID.randomUUID()}",
            siigoId = null,
            codigoSiigo = codigoSiigo.trim(),
            nombre = nombre.trim(),
            categoriaId = categoriaId,
            stockSiigo = 0.0,
            bodegaSiigo = null,
            unidad = unidad.trim().ifEmpty { "UND" }.uppercase(),
            activo = true,
            ordenEnCategoria = 500,
            siigoSyncedAt = null,
            updatedAt = now
        )
        dao.upsertProducto(producto)
        return producto
    }

    suspend fun moverProductoACategoria(productoId: String, nuevaCategoriaId: String) {
        val actual = dao.obtenerProductoPorId(productoId) ?: return
        dao.upsertProducto(
            actual.copy(
                categoriaId = nuevaCategoriaId,
                updatedAt = clockMs()
            )
        )
    }

    suspend fun obtenerItemsPendientesSinCheck(jornadaId: String): List<Pair<ProductoEntity, PedidoItemEntity>> {
        val items = dao.obtenerItemsPorJornada(jornadaId)
            .filter { PedidoRules.tienePedido(it.cantidadPedida, it.cantidadCorregida) && !it.verificado }
        if (items.isEmpty()) return emptyList()
        val productosById = dao.obtenerTodosLosProductos().associateBy { it.id }
        return items.mapNotNull { item ->
            val prod = productosById[item.productoId] ?: return@mapNotNull null
            prod to item
        }
    }

    suspend fun sincronizarConEquipo(config: SupabaseConfig): TeamSyncResult {
        val now = clockMs()

        // 1. Descargar catálogo remoto primero para asegurar llaves extranjeras
        val remoteCats = apiClient.fetchCategorias(config).map { it.toEntity() }
        if (remoteCats.isNotEmpty()) dao.upsertCategorias(remoteCats)

        val remoteProds = apiClient.fetchProductos(config).map { it.toEntity() }
        val remoteProdIds = remoteProds.map { it.id }.toSet()

        // 2. Subir jornadas, productos locales referenciados e ítems pendientes
        val pendingJornadas = dao.obtenerJornadasPendientes()
        val pendingItems = dao.obtenerItemsPendientes()
        if (pendingJornadas.isNotEmpty()) {
            apiClient.upsertJornadas(config, pendingJornadas.map { it.toDto() })
            dao.marcarJornadasSincronizadas(pendingJornadas.map { it.id })
        }
        if (pendingItems.isNotEmpty()) {
            val localProdsById = dao.obtenerTodosLosProductos().associateBy { it.id }
            val missingRemoteProds = pendingItems
                .map { it.productoId }
                .distinct()
                .filter { it !in remoteProdIds }
                .mapNotNull { localProdsById[it] }
            if (missingRemoteProds.isNotEmpty()) {
                apiClient.upsertProductos(config, missingRemoteProds.map { it.toDto() })
            }
            apiClient.upsertPedidoItems(config, pendingItems.map { it.toDto() })
            val maxTs = pendingItems.maxOf { it.updatedAt }
            dao.marcarItemsSincronizados(pendingItems.map { it.id }, maxTs)
        }

        // 3. Mezclar productos, jornadas e ítems remotos con copia local
        if (remoteProds.isNotEmpty()) {
            val localById = dao.obtenerTodosLosProductos().associateBy { it.id }
            val merged = remoteProds.map { remote ->
                val local = localById[remote.id]
                if (local != null && local.updatedAt > remote.updatedAt) {
                    local.copy(
                        stockSiigo = remote.stockSiigo,
                        bodegaSiigo = remote.bodegaSiigo,
                        siigoSyncedAt = remote.siigoSyncedAt
                    )
                } else {
                    remote
                }
            }
            dao.upsertProductos(merged)
        }

        val remoteJornadas = apiClient.fetchJornadas(config).map { it.toEntity() }
        if (remoteJornadas.isNotEmpty()) {
            dao.upsertJornadas(remoteJornadas)
        }

        val remoteItems = apiClient.fetchPedidoItems(config).map { it.toEntity() }
        val mergedItems = remoteItems.map { remote ->
            val local = dao.obtenerItemPorId(remote.id)
            PedidoRules.resolverConflictoLww(local, remote)
        }
        if (mergedItems.isNotEmpty()) {
            dao.upsertItems(mergedItems)
        }

        return TeamSyncResult(
            pushedCount = pendingJornadas.size + pendingItems.size,
            pulledCount = remoteCats.size + remoteProds.size + remoteJornadas.size + remoteItems.size,
            syncedAtMs = now
        )
    }

    suspend fun sincronizarCatalogoSiigo(
        config: SupabaseConfig,
        warehouseId: String? = null
    ): SiigoSyncResult {
        val response = apiClient.triggerSiigoSync(config, warehouseId)
        val remoteProds = apiClient.fetchProductos(config).map { it.toEntity() }
        if (remoteProds.isNotEmpty()) {
            val localBySiigoId = dao.obtenerTodosLosProductos()
                .filter { !it.siigoId.isNullOrBlank() }
                .associateBy { it.siigoId!! }
            val localById = dao.obtenerTodosLosProductos().associateBy { it.id }

            val merged = remoteProds.map { remote ->
                val mappedLocal = remote.siigoId?.let { localBySiigoId[it] } ?: localById[remote.id]
                if (mappedLocal != null && mappedLocal.categoriaId != CatalogoInicial.CATEGORIA_SIN_CLASIFICAR &&
                    remote.categoriaId == CatalogoInicial.CATEGORIA_SIN_CLASIFICAR
                ) {
                    remote.copy(categoriaId = mappedLocal.categoriaId)
                } else {
                    remote
                }
            }
            dao.upsertProductos(merged)
            val remoteIds = remoteProds.map { it.id }.toSet()
            val staleLocalIds = dao.obtenerTodosLosProductos()
                .map { it.id }
                .filter { it.startsWith("siigo-") && it !in remoteIds }
            staleLocalIds.chunked(200).forEach { chunk ->
                dao.deleteProductosByIds(chunk)
            }
        }
        return SiigoSyncResult(
            processedCount = response.processedCount,
            createdCount = response.createdCount,
            updatedCount = response.updatedCount,
            syncedAtMs = clockMs()
        )
    }
}
