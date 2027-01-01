package com.borja.bodegapedidos.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.data.local.datastore.AppPreferencesRepository
import com.borja.bodegapedidos.data.local.room.CatalogoInicial
import com.borja.bodegapedidos.data.local.room.JornadaPedidoEntity
import com.borja.bodegapedidos.data.remote.SupabaseConfig
import com.borja.bodegapedidos.data.repository.BodegaRepository
import com.borja.bodegapedidos.domain.FiltroBodega
import com.borja.bodegapedidos.viewmodels.state.BodegaUiState
import com.borja.bodegapedidos.viewmodels.state.FilaBodegaUi
import com.borja.bodegapedidos.viewmodels.state.UiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BodegaViewModel(
    private val repository: BodegaRepository,
    private val preferences: AppPreferencesRepository
) : ViewModel() {

    private val _categoriaSeleccionadaId = MutableStateFlow("")
    private val _filtro = MutableStateFlow(FiltroBodega.TODOS)
    private val _searchQuery = MutableStateFlow("")
    private val _isSyncing = MutableStateFlow(false)

    private val _mensajes = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val mensajes: SharedFlow<UiMessage> = _mensajes.asSharedFlow()

    private val _jornadaIdFlow = preferences.activeJornadaId
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    private val _itemsFlow = _jornadaIdFlow.flatMapLatest { rawId ->
        val id = rawId.ifBlank { CatalogoInicial.JORNADA_INICIAL_ID }
        repository.observarItemsPorJornada(id)
    }

    private val _syncMetaFlow = combine(
        preferences.supabaseUrl,
        preferences.supabaseAnonKey,
        preferences.lastSiigoSyncMs,
        preferences.lastTeamSyncMs,
        _isSyncing
    ) { url, anon, lastSiigo, lastTeam, syncing ->
        SyncMeta(
            isConfigured = url.isNotBlank() && anon.isNotBlank(),
            lastSiigoSyncMs = lastSiigo,
            lastTeamSyncMs = lastTeam,
            isSyncing = syncing
        )
    }

    private val _filterFlow = combine(
        _categoriaSeleccionadaId,
        _filtro,
        _searchQuery
    ) { catId, filtro, query ->
        FilterMeta(catId, filtro, query)
    }

    val uiState: StateFlow<BodegaUiState> = combine(
        repository.categorias,
        repository.productos,
        repository.jornadas,
        _itemsFlow,
        combine(repository.pendingSyncCount, _syncMetaFlow, _filterFlow) { pending, syncMeta, filterMeta ->
            Triple(pending, syncMeta, filterMeta)
        }
    ) { categorias, productos, jornadas, items, extra ->
        val (pendingCount, syncMeta, filterMeta) = extra
        val catsById = categorias.associateBy { it.id }
        val itemsByProdId = items.associateBy { it.productoId }

        val activeId = _jornadaIdFlow.value.ifBlank { CatalogoInicial.JORNADA_INICIAL_ID }
        val jornadaActiva = jornadas.firstOrNull { it.id == activeId } ?: jornadas.firstOrNull()

        val selectedCatId = when {
            filterMeta.categoriaId.isNotBlank() && catsById.containsKey(filterMeta.categoriaId) -> filterMeta.categoriaId
            else -> categorias.firstOrNull()?.id.orEmpty()
        }

        val todasLasFilas = productos.map { prod ->
            val cat = catsById[prod.categoriaId]
            FilaBodegaUi(
                producto = prod,
                item = itemsByProdId[prod.id],
                categoriaNombre = cat?.nombre.orEmpty(),
                proveedor = cat?.proveedor.orEmpty()
            )
        }

        val queryClean = com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(filterMeta.query)
        val filasFiltradas = todasLasFilas.filter { fila ->
            val matchQuery = if (queryClean.isEmpty()) {
                selectedCatId.isEmpty() || fila.producto.categoriaId == selectedCatId
            } else {
                com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(fila.producto.nombre).contains(queryClean) ||
                    com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(fila.producto.codigoSiigo).contains(queryClean) ||
                    com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(fila.categoriaNombre).contains(queryClean)
            }
            val matchFiltro = when (filterMeta.filtro) {
                FiltroBodega.TODOS -> true
                FiltroBodega.CON_PEDIDO -> fila.tienePedido
                FiltroBodega.PENDIENTES_CHECK -> fila.tienePedido && !fila.verificado
                FiltroBodega.SIN_STOCK -> fila.producto.stockSiigo <= 0.0
            }
            matchQuery && matchFiltro
        }

        val conPedido = todasLasFilas.filter { it.tienePedido }
        val totalUnidades = conPedido.sumOf { it.cantidadVigente }
        val totalVerificadas = conPedido.count { it.verificado }
        val totalSinClasificar = productos.count { it.categoriaId == CatalogoInicial.CATEGORIA_SIN_CLASIFICAR }

        BodegaUiState(
            categorias = categorias,
            productos = productos,
            jornadas = jornadas,
            jornadaActiva = jornadaActiva,
            categoriaSeleccionadaId = selectedCatId,
            filtro = filterMeta.filtro,
            searchQuery = filterMeta.query,
            filasBodega = filasFiltradas,
            todasLasFilas = todasLasFilas,
            totalRefsConPedido = conPedido.size,
            totalUnidadesPedido = totalUnidades,
            totalVerificadas = totalVerificadas,
            totalSinClasificar = totalSinClasificar,
            pendingSyncCount = pendingCount,
            isSyncing = syncMeta.isSyncing,
            isSupabaseConfigured = syncMeta.isConfigured,
            lastSiigoSyncMs = syncMeta.lastSiigoSyncMs,
            lastTeamSyncMs = syncMeta.lastTeamSyncMs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodegaUiState())

    fun inicializar(tituloJornadaInicial: String) {
        viewModelScope.launch {
            val operador = preferences.operatorName.first()
            val inicialId = repository.asegurarDatosIniciales(tituloJornadaInicial, operador)
            val savedId = preferences.activeJornadaId.first()
            if (savedId.isBlank()) {
                preferences.setActiveJornadaId(inicialId)
            }
        }
    }

    fun seleccionarCategoria(categoriaId: String) {
        _categoriaSeleccionadaId.value = categoriaId
    }

    fun seleccionarFiltro(filtro: FiltroBodega) {
        _filtro.value = filtro
    }

    fun actualizarBusqueda(query: String) {
        _searchQuery.value = query
    }

    fun guardarInventarioFisico(productoId: String, inventarioFisico: Int?) {
        viewModelScope.launch {
            val jornadaId = currentJornadaId()
            val operador = preferences.operatorName.first()
            repository.actualizarInventarioFisico(jornadaId, productoId, inventarioFisico, operador)
        }
    }

    fun guardarPedido(
        productoId: String,
        cantidadPedida: Int,
        cantidadCorregida: Int?,
        nota: String
    ) {
        viewModelScope.launch {
            val jornadaId = currentJornadaId()
            val operador = preferences.operatorName.first()
            repository.actualizarPedido(
                jornadaId = jornadaId,
                productoId = productoId,
                cantidadPedida = cantidadPedida,
                cantidadCorregida = cantidadCorregida,
                nota = nota,
                operador = operador
            )
        }
    }

    fun toggleVerificado(productoId: String) {
        viewModelScope.launch {
            val jornadaId = currentJornadaId()
            val operador = preferences.operatorName.first()
            repository.toggleVerificado(jornadaId, productoId, operador)
        }
    }

    fun marcarJornadaEnviada() {
        viewModelScope.launch {
            val jornadaId = currentJornadaId()
            repository.cambiarEstadoJornada(jornadaId, JornadaPedidoEntity.ESTADO_ENVIADO)
            emitirMensaje(R.string.pedido_marked_sent_msg)
        }
    }

    fun crearNuevaJornada(titulo: String) {
        if (titulo.isBlank()) return
        viewModelScope.launch {
            val operador = preferences.operatorName.first()
            val jornada = repository.crearNuevaJornada(titulo, operador)
            preferences.setActiveJornadaId(jornada.id)
        }
    }

    fun agregarProductoManual(
        nombre: String,
        codigoSiigo: String,
        unidad: String,
        categoriaId: String
    ) {
        if (nombre.isBlank()) {
            emitirMensaje(R.string.catalogo_error_name_empty)
            return
        }
        viewModelScope.launch {
            repository.agregarProductoManual(nombre, codigoSiigo, unidad, categoriaId)
            emitirMensaje(R.string.catalogo_product_added)
        }
    }

    fun moverProductoACategoria(productoId: String, categoriaId: String) {
        viewModelScope.launch {
            repository.moverProductoACategoria(productoId, categoriaId)
            emitirMensaje(R.string.catalogo_product_moved)
        }
    }

    fun guardarConexionSupabase(url: String, anonKey: String, warehouseId: String) {
        viewModelScope.launch {
            preferences.guardarConexionSupabase(url, anonKey, warehouseId)
            emitirMensaje(R.string.ajustes_connection_saved)
        }
    }

    fun sincronizarConEquipo() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            val config = currentSupabaseConfig()
            if (!config.isConfigured) {
                emitirMensaje(R.string.sync_not_configured)
                return@launch
            }
            _isSyncing.value = true
            try {
                val result = repository.sincronizarConEquipo(config)
                preferences.setLastTeamSyncMs(result.syncedAtMs)
                emitirMensaje(R.string.sync_team_ok, listOf(result.pushedCount, result.pulledCount))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("BodegaViewModel", "Team sync failed", e)
                emitirMensaje(R.string.sync_error_generic, listOf(e.message ?: e.javaClass.simpleName))
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun sincronizarCatalogoSiigo() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            val config = currentSupabaseConfig()
            if (!config.isConfigured) {
                emitirMensaje(R.string.sync_not_configured)
                return@launch
            }
            _isSyncing.value = true
            try {
                val result = repository.sincronizarCatalogoSiigo(
                    config = config,
                    warehouseId = config.warehouseId.ifBlank { null }
                )
                preferences.setLastSiigoSyncMs(result.syncedAtMs)
                emitirMensaje(R.string.sync_siigo_ok, listOf(result.processedCount))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("BodegaViewModel", "Siigo sync failed", e)
                emitirMensaje(R.string.sync_error_generic, listOf(e.message ?: e.javaClass.simpleName))
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun notificarMensaje(resId: Int) {
        emitirMensaje(resId)
    }

    private fun emitirMensaje(resId: Int, args: List<Any> = emptyList()) {
        _mensajes.tryEmit(UiMessage(resId = resId, formatArgs = args))
    }

    private suspend fun currentJornadaId(): String =
        preferences.activeJornadaId.first().ifBlank { CatalogoInicial.JORNADA_INICIAL_ID }

    private suspend fun currentSupabaseConfig(): SupabaseConfig = SupabaseConfig(
        url = preferences.supabaseUrl.first(),
        anonKey = preferences.supabaseAnonKey.first(),
        accessToken = preferences.supabaseAccessToken.first(),
        warehouseId = preferences.siigoWarehouseFilter.first()
    )

    private data class SyncMeta(
        val isConfigured: Boolean,
        val lastSiigoSyncMs: Long,
        val lastTeamSyncMs: Long,
        val isSyncing: Boolean
    )

    private data class FilterMeta(
        val categoriaId: String,
        val filtro: FiltroBodega,
        val query: String
    )

    class Factory(
        private val repository: BodegaRepository,
        private val preferences: AppPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BodegaViewModel::class.java)) {
                return BodegaViewModel(repository, preferences) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
