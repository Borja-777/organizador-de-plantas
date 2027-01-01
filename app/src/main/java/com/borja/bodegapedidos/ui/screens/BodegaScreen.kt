package com.borja.bodegapedidos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.data.local.room.JornadaPedidoEntity
import com.borja.bodegapedidos.domain.FiltroBodega
import com.borja.bodegapedidos.domain.PedidoRules
import com.borja.bodegapedidos.ui.theme.LocalBodegaColors
import com.borja.bodegapedidos.viewmodels.BodegaViewModel
import com.borja.bodegapedidos.viewmodels.state.FilaBodegaUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodegaScreen(viewModel: BodegaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bodegaColors = LocalBodegaColors.current

    var editingFisico by remember { mutableStateOf<FilaBodegaUi?>(null) }
    var editingPedido by remember { mutableStateOf<FilaBodegaUi?>(null) }

    val selectedCategory = state.categorias.firstOrNull { it.id == state.categoriaSeleccionadaId }
    val pasosRapidos = remember(selectedCategory?.pasosRapidos) {
        PedidoRules.parsePasosRapidos(selectedCategory?.pasosRapidos.orEmpty())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra superior compacta de jornada y sincronización
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.jornadaActiva?.titulo
                                ?: stringResource(R.string.bodega_default_jornada_title, FormatUtils.formatDate(System.currentTimeMillis())),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val statusIcon = when {
                                !state.isSupabaseConfigured -> Icons.Default.CloudOff
                                state.pendingSyncCount > 0 -> Icons.Default.CloudUpload
                                else -> Icons.Default.CloudDone
                            }
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    !state.isSupabaseConfigured -> stringResource(R.string.bodega_offline_hint)
                                    state.pendingSyncCount > 0 -> stringResource(R.string.bodega_pending_sync_badge, state.pendingSyncCount)
                                    else -> stringResource(R.string.bodega_all_synced_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val estadoLabel = when (state.jornadaActiva?.estado) {
                                JornadaPedidoEntity.ESTADO_ENVIADO -> stringResource(R.string.bodega_status_enviado)
                                JornadaPedidoEntity.ESTADO_CERRADO -> stringResource(R.string.bodega_status_cerrado)
                                else -> stringResource(R.string.bodega_status_borrador)
                            }
                            Text(
                                text = "· $estadoLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { viewModel.sincronizarCatalogoSiigo() },
                            enabled = !state.isSyncing,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = stringResource(R.string.bodega_sync_siigo_cd), modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.bodega_sync_siigo_short), style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = { viewModel.sincronizarConEquipo() },
                            enabled = !state.isSyncing,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = stringResource(R.string.bodega_sync_team_cd), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.bodega_sync_team_short), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.bodega_summary_counts,
                        state.totalRefsConPedido,
                        state.totalUnidadesPedido,
                        state.totalVerificadas,
                        state.totalRefsConPedido
                    ) + " · " + stringResource(
                        R.string.bodega_last_siigo_sync,
                        FormatUtils.formatSyncTime(context, state.lastSiigoSyncMs)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (state.isSyncing) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Buscador global (cuando hay texto busca en todas las categorías)
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.actualizarBusqueda(it) },
            placeholder = { Text(stringResource(R.string.bodega_search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.actualizarBusqueda("") }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.bodega_search_clear_cd))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )

        // Chips amarillos de línea/categoría (imitando las hojas resaltadas en amarillo)
        if (state.categorias.isNotEmpty() && state.searchQuery.isBlank()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                items(state.categorias, key = { it.id }) { cat ->
                    val selected = cat.id == state.categoriaSeleccionadaId
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.seleccionarCategoria(cat.id) },
                        label = {
                            Text(
                                text = cat.nombre,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = bodegaColors.categoryYellowBg,
                            selectedLabelColor = bodegaColors.categoryYellowOnBg
                        )
                    )
                }
            }
        }

        // Filtros rápidos
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val filtros = listOf(
                FiltroBodega.TODOS to R.string.filter_todos,
                FiltroBodega.CON_PEDIDO to R.string.filter_con_pedido,
                FiltroBodega.PENDIENTES_CHECK to R.string.filter_pendientes_check,
                FiltroBodega.SIN_STOCK to R.string.filter_sin_stock
            )
            filtros.forEach { (filtro, labelRes) ->
                FilterChip(
                    selected = state.filtro == filtro,
                    onClick = { viewModel.seleccionarFiltro(filtro) },
                    label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        // Encabezado de tabla tipo hoja: Referencia | Siigo | Físico | Pedido | Check
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.col_referencia),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1.9f)
            )
            Text(
                text = stringResource(R.string.col_siigo),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.65f)
            )
            Text(
                text = stringResource(R.string.col_fisico),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.75f)
            )
            Text(
                text = stringResource(R.string.col_pedido),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.95f)
            )
            Text(
                text = stringResource(R.string.col_check),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(44.dp)
            )
        }
        HorizontalDivider()

        // Filas de la tabla
        if (state.filasBodega.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(
                        if (state.categorias.isEmpty()) R.string.bodega_no_categories else R.string.bodega_empty_filtered
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.filasBodega, key = { it.producto.id }) { fila ->
                    BodegaTableRow(
                        fila = fila,
                        showCategorySubtitle = state.searchQuery.isNotBlank(),
                        onClickFisico = { editingFisico = fila },
                        onClickPedido = { editingPedido = fila },
                        onToggleCheck = { viewModel.toggleVerificado(fila.producto.id) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    // Hoja rápida de Inventario físico (INVEN)
    editingFisico?.let { fila ->
        ModalBottomSheet(
            onDismissRequest = { editingFisico = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            FisicoEditorSheet(
                fila = fila,
                onSave = { value ->
                    viewModel.guardarInventarioFisico(fila.producto.id, value)
                    editingFisico = null
                },
                onCancel = { editingFisico = null }
            )
        }
    }

    // Hoja rápida de Pedido + corrección en círculo
    editingPedido?.let { fila ->
        val rowCat = state.categorias.firstOrNull { it.id == fila.producto.categoriaId }
        val rowSteps = PedidoRules.parsePasosRapidos(rowCat?.pasosRapidos.orEmpty()).ifEmpty { pasosRapidos }
        ModalBottomSheet(
            onDismissRequest = { editingPedido = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            PedidoEditorSheet(
                fila = fila,
                pasosRapidos = rowSteps,
                onSave = { pedida, corregida, nota ->
                    viewModel.guardarPedido(fila.producto.id, pedida, corregida, nota)
                    editingPedido = null
                },
                onCancel = { editingPedido = null }
            )
        }
    }
}

@Composable
private fun BodegaTableRow(
    fila: FilaBodegaUi,
    showCategorySubtitle: Boolean,
    onClickFisico: () -> Unit,
    onClickPedido: () -> Unit,
    onToggleCheck: () -> Unit
) {
    val bodegaColors = LocalBodegaColors.current
    val rowBg = if (fila.verificado) bodegaColors.checkedRowBg else MaterialTheme.colorScheme.surface
    val dash = stringResource(R.string.value_empty_dash)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Referencia
        Column(modifier = Modifier.weight(1.9f).padding(end = 4.dp)) {
            Text(
                text = fila.producto.nombre,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (fila.tienePedido) FontWeight.SemiBold else FontWeight.Normal,
                textDecoration = if (fila.verificado) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildString {
                if (showCategorySubtitle && fila.categoriaNombre.isNotBlank()) {
                    append(fila.categoriaNombre)
                }
                if (fila.producto.codigoSiigo.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(fila.producto.codigoSiigo)
                }
                if (fila.nota.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(fila.nota)
                }
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Stock Siigo
        Text(
            text = FormatUtils.formatStock(fila.producto.stockSiigo),
            style = MaterialTheme.typography.bodyMedium,
            color = if (fila.producto.stockSiigo <= 0.0) bodegaColors.stockZeroRed else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.65f)
        )

        // Inventario Físico (INVEN)
        Box(
            modifier = Modifier
                .weight(0.75f)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = 1.dp,
                    color = if (fila.inventarioFisico != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(8.dp)
                )
                .clickable(onClick = onClickFisico)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fila.inventarioFisico?.toString() ?: dash,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (fila.inventarioFisico != null) FontWeight.Bold else FontWeight.Normal,
                color = if (fila.inventarioFisico != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Pedido + badge circular de corrección
        Box(
            modifier = Modifier
                .weight(0.95f)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (fila.tienePedido) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
                .clickable(onClick = onClickPedido)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (fila.tieneCorreccion && fila.cantidadCorregida != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = fila.cantidadPedida.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        textDecoration = TextDecoration.LineThrough,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(bodegaColors.correctionBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = fila.cantidadCorregida.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = bodegaColors.correctionBadgeOnBg
                        )
                    }
                }
            } else {
                Text(
                    text = if (fila.cantidadVigente > 0) fila.cantidadVigente.toString() else dash,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (fila.cantidadVigente > 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (fila.cantidadVigente > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Check (reemplaza la X en el papel)
        IconButton(
            onClick = onToggleCheck,
            modifier = Modifier.width(44.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (fila.verificado) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.surface
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (fila.verificado) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (fila.verificado) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.cd_toggle_check, fila.producto.nombre),
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FisicoEditorSheet(
    fila: FilaBodegaUi,
    onSave: (Int?) -> Unit,
    onCancel: () -> Unit
) {
    var texto by remember(fila) { mutableStateOf(fila.inventarioFisico?.toString().orEmpty()) }
    val currentVal = texto.toIntOrNull() ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.sheet_fisico_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = fila.producto.nombre,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = stringResource(
                R.string.sheet_fisico_siigo_ref,
                FormatUtils.formatStock(fila.producto.stockSiigo),
                fila.producto.unidad
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = texto,
            onValueChange = { raw -> texto = raw.filter { it.isDigit() } },
            label = { Text(stringResource(R.string.sheet_fisico_input_label)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onSave(texto.toIntOrNull()) }
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { texto = "0" }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.btn_reset_zero))
            }
            OutlinedButton(
                onClick = { texto = (currentVal - 1).coerceAtLeast(0).toString() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_minus_one))
            }
            OutlinedButton(
                onClick = { texto = (currentVal + 1).toString() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_plus_one))
            }
            OutlinedButton(
                onClick = { texto = (currentVal + 5).toString() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_plus_five))
            }
            OutlinedButton(
                onClick = { texto = (currentVal + 10).toString() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_plus_ten))
            }
        }

        TextButton(onClick = { onSave(null) }) {
            Text(stringResource(R.string.sheet_fisico_clear))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.btn_cancel))
            }
            Button(
                onClick = { onSave(texto.toIntOrNull()) },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_save))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PedidoEditorSheet(
    fila: FilaBodegaUi,
    pasosRapidos: List<Int>,
    onSave: (cantidadPedida: Int, cantidadCorregida: Int?, nota: String) -> Unit,
    onCancel: () -> Unit
) {
    val bodegaColors = LocalBodegaColors.current
    var pedidaText by remember(fila) { mutableStateOf(if (fila.cantidadPedida > 0) fila.cantidadPedida.toString() else "0") }
    var corregidaText by remember(fila) { mutableStateOf(fila.cantidadCorregida?.toString().orEmpty()) }
    var notaText by remember(fila) { mutableStateOf(fila.nota) }

    val pedidaVal = pedidaText.toIntOrNull() ?: 0
    val corregidaVal = corregidaText.takeIf { it.isNotBlank() }?.toIntOrNull()
    val vigenteVal = PedidoRules.cantidadVigente(pedidaVal, corregidaVal)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.sheet_pedido_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(text = fila.producto.nombre, style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = pedidaText,
            onValueChange = { raw -> pedidaText = raw.filter { it.isDigit() } },
            label = { Text(stringResource(R.string.sheet_pedido_input_label)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.sheet_pedido_quick_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = { pedidaText = "0" }) {
                Text(stringResource(R.string.btn_reset_zero))
            }
            OutlinedButton(onClick = { pedidaText = (pedidaVal - 1).coerceAtLeast(0).toString() }) {
                Text(stringResource(R.string.btn_minus_one))
            }
            pasosRapidos.forEach { paso ->
                OutlinedButton(onClick = { pedidaText = (pedidaVal + paso).toString() }) {
                    Text(stringResource(R.string.btn_plus_value, paso))
                }
            }
        }

        HorizontalDivider()

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(bodegaColors.correctionBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "!",
                    color = bodegaColors.correctionBadgeOnBg,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.sheet_correction_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = stringResource(R.string.sheet_correction_section_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = corregidaText,
                onValueChange = { raw -> corregidaText = raw.filter { it.isDigit() } },
                label = { Text(stringResource(R.string.sheet_correction_input_label)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (corregidaText.isNotEmpty()) {
                TextButton(onClick = { corregidaText = "" }) {
                    Text(stringResource(R.string.sheet_correction_clear))
                }
            }
        }

        OutlinedTextField(
            value = notaText,
            onValueChange = { notaText = it },
            label = { Text(stringResource(R.string.sheet_note_label)) },
            placeholder = { Text(stringResource(R.string.sheet_note_placeholder)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { onSave(pedidaVal, corregidaVal, notaText) }
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.sheet_effective_total, vigenteVal),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.btn_cancel))
            }
            Button(
                onClick = { onSave(pedidaVal, corregidaVal, notaText) },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_save))
            }
        }
    }
}
