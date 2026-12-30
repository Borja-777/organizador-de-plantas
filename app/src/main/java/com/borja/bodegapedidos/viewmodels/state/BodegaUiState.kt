package com.borja.bodegapedidos.viewmodels.state

import androidx.annotation.StringRes
import com.borja.bodegapedidos.data.local.room.CategoriaEntity
import com.borja.bodegapedidos.data.local.room.JornadaPedidoEntity
import com.borja.bodegapedidos.data.local.room.PedidoItemEntity
import com.borja.bodegapedidos.data.local.room.ProductoEntity
import com.borja.bodegapedidos.domain.FiltroBodega
import com.borja.bodegapedidos.domain.PedidoRules

data class UiMessage(
    @StringRes val resId: Int,
    val formatArgs: List<Any> = emptyList()
)

data class FilaBodegaUi(
    val producto: ProductoEntity,
    val item: PedidoItemEntity?,
    val categoriaNombre: String,
    val proveedor: String
) {
    val inventarioFisico: Int? get() = item?.inventarioFisico
    val cantidadPedida: Int get() = item?.cantidadPedida ?: 0
    val cantidadCorregida: Int? get() = item?.cantidadCorregida
    val cantidadVigente: Int get() = PedidoRules.cantidadVigente(cantidadPedida, cantidadCorregida)
    val tieneCorreccion: Boolean get() = cantidadCorregida != null && cantidadCorregida != cantidadPedida
    val tienePedido: Boolean get() = cantidadVigente > 0
    val verificado: Boolean get() = item?.verificado ?: false
    val nota: String get() = item?.nota.orEmpty()
    val pendingPush: Boolean get() = item?.syncStatus == JornadaPedidoEntity.SYNC_PENDING_PUSH
}

data class BodegaUiState(
    val categorias: List<CategoriaEntity> = emptyList(),
    val productos: List<ProductoEntity> = emptyList(),
    val jornadas: List<JornadaPedidoEntity> = emptyList(),
    val jornadaActiva: JornadaPedidoEntity? = null,
    val categoriaSeleccionadaId: String = "",
    val filtro: FiltroBodega = FiltroBodega.TODOS,
    val searchQuery: String = "",
    val filasBodega: List<FilaBodegaUi> = emptyList(),
    val todasLasFilas: List<FilaBodegaUi> = emptyList(),
    val totalRefsConPedido: Int = 0,
    val totalUnidadesPedido: Int = 0,
    val totalVerificadas: Int = 0,
    val totalSinClasificar: Int = 0,
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val lastSiigoSyncMs: Long = 0L,
    val lastTeamSyncMs: Long = 0L
)
