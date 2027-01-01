package com.borja.bodegapedidos.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.data.local.room.CatalogoInicial
import com.borja.bodegapedidos.data.local.room.ProductoEntity
import com.borja.bodegapedidos.ui.theme.LocalBodegaColors
import com.borja.bodegapedidos.viewmodels.BodegaViewModel

@Composable
fun CatalogoScreen(viewModel: BodegaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bodegaColors = LocalBodegaColors.current

    var searchQuery by remember { mutableStateOf("") }
    var productToMove by remember { mutableStateOf<ProductoEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val catsById = remember(state.categorias) { state.categorias.associateBy { it.id } }
    val filteredProducts = remember(state.productos, searchQuery, catsById) {
        val q = com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(searchQuery)
        state.productos
            .filter { prod ->
                q.isEmpty() ||
                    com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(prod.nombre).contains(q) ||
                    com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(prod.codigoSiigo).contains(q) ||
                    com.borja.bodegapedidos.domain.PedidoRules.normalizeForSearch(catsById[prod.categoriaId]?.nombre.orEmpty()).contains(q)
            }
            .sortedWith(
                compareBy<ProductoEntity> { if (it.categoriaId == CatalogoInicial.CATEGORIA_SIN_CLASIFICAR) 0 else 1 }
                    .thenBy { catsById[it.categoriaId]?.orden ?: 99 }
                    .thenBy { it.ordenEnCategoria }
                    .thenBy { it.nombre }
            )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.catalogo_fab_add_cd)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.catalogo_screen_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.catalogo_subtitle, state.productos.size, state.totalSinClasificar),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.catalogo_search_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.bodega_search_clear_cd))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (filteredProducts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.catalogo_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredProducts, key = { it.id }) { prod ->
                        val catName = catsById[prod.categoriaId]?.nombre
                            ?: stringResource(R.string.category_unclassified_name)
                        val isUnclassified = prod.categoriaId == CatalogoInicial.CATEGORIA_SIN_CLASIFICAR
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { productToMove = prod }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prod.nombre,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val codeLabel = prod.codigoSiigo.ifBlank { stringResource(R.string.catalogo_code_empty) }
                                Text(
                                    text = "$catName · $codeLabel · ${prod.unidad}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUnclassified) bodegaColors.correctionBadgeBg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = stringResource(R.string.catalogo_stock_label, FormatUtils.formatStock(prod.stockSiigo)),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { productToMove = prod }) {
                                Icon(
                                    imageVector = Icons.Default.DriveFileMove,
                                    contentDescription = stringResource(R.string.catalogo_reassign_cd)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    productToMove?.let { prod ->
        var selectedCatId by remember(prod) { mutableStateOf(prod.categoriaId) }
        AlertDialog(
            onDismissRequest = { productToMove = null },
            title = { Text(stringResource(R.string.catalogo_category_dialog_title)) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(state.categorias, key = { it.id }) { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCatId = cat.id }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id }
                            )
                            Text(
                                text = cat.nombre,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.moverProductoACategoria(prod.id, selectedCatId)
                    productToMove = null
                }) {
                    Text(stringResource(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { productToMove = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("UND") }
        var catId by remember {
            mutableStateOf(
                state.categoriaSeleccionadaId.ifBlank {
                    state.categorias.firstOrNull()?.id ?: CatalogoInicial.CATEGORIA_SIN_CLASIFICAR
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.catalogo_add_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.catalogo_field_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(stringResource(R.string.catalogo_field_code)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(stringResource(R.string.catalogo_field_unit)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(R.string.catalogo_field_category),
                        style = MaterialTheme.typography.labelMedium
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                    ) {
                        items(state.categorias, key = { it.id }) { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { catId = cat.id }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = catId == cat.id,
                                    onClick = { catId = cat.id }
                                )
                                Text(text = cat.nombre, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.agregarProductoManual(name, code, unit, catId)
                        showAddDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text(stringResource(R.string.btn_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}
