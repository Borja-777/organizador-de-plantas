package com.borja.bodegapedidos.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.domain.EtiquetasWhatsApp
import com.borja.bodegapedidos.domain.GrupoPedidoResumen
import com.borja.bodegapedidos.domain.ItemPedidoResumen
import com.borja.bodegapedidos.domain.PedidoRules
import com.borja.bodegapedidos.ui.theme.LocalBodegaColors
import com.borja.bodegapedidos.viewmodels.BodegaViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResumenPedidoScreen(viewModel: BodegaViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bodegaColors = LocalBodegaColors.current

    var modeIndex by remember { mutableIntStateOf(0) } // 0 = WhatsApp, 1 = Modo llamada
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var showNewJornadaDialog by remember { mutableStateOf(false) }

    val gruposPedido = remember(state.categorias, state.todasLasFilas, selectedCategoryFilter) {
        val filasConPedido = state.todasLasFilas.filter { fila ->
            fila.tienePedido && (selectedCategoryFilter == null || fila.producto.categoriaId == selectedCategoryFilter)
        }
        val byCat = filasConPedido.groupBy { it.producto.categoriaId }
        state.categorias.mapNotNull { cat ->
            val filas = byCat[cat.id].orEmpty()
            if (filas.isEmpty()) return@mapNotNull null
            GrupoPedidoResumen(
                categoriaId = cat.id,
                categoriaNombre = cat.nombre,
                proveedor = cat.proveedor,
                items = filas.map { f ->
                    ItemPedidoResumen(
                        productoNombre = f.producto.nombre,
                        codigoSiigo = f.producto.codigoSiigo,
                        cantidadPedida = f.cantidadPedida,
                        cantidadCorregida = f.cantidadCorregida,
                        verificado = f.verificado,
                        nota = f.nota
                    )
                }
            )
        }
    }

    val totalRefs = gruposPedido.sumOf { it.items.size }
    val totalUnits = gruposPedido.sumOf { g ->
        g.items.sumOf { PedidoRules.cantidadVigente(it.cantidadPedida, it.cantidadCorregida) }
    }
    val totalChecks = gruposPedido.sumOf { g -> g.items.count { it.verificado } }

    val etiquetas = remember(context) {
        EtiquetasWhatsApp(
            headerTitle = { titulo -> context.getString(R.string.wa_header_title, titulo) },
            headerDate = { fecha -> context.getString(R.string.wa_header_date, fecha) },
            correctedSuffix = { orig -> context.getString(R.string.wa_item_corrected_suffix, orig) },
            footerTotal = { refs, units -> context.getString(R.string.wa_footer_total, refs, units) },
            emptyOrder = context.getString(R.string.wa_empty_order)
        )
    }

    val tituloJornada = state.jornadaActiva?.titulo
        ?: stringResource(R.string.bodega_default_jornada_title, FormatUtils.formatDate(System.currentTimeMillis()))
    val fechaTexto = FormatUtils.formatDate(state.jornadaActiva?.createdAt ?: System.currentTimeMillis())

    val mensajeWhatsApp = remember(tituloJornada, fechaTexto, gruposPedido, etiquetas) {
        PedidoRules.formatearMensajeWhatsApp(tituloJornada, fechaTexto, gruposPedido, etiquetas)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.pedido_screen_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.pedido_total_card_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.pedido_total_card_stats, totalRefs, totalUnits, totalChecks),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Filtro por línea
        val categoriasConPedido = remember(state.categorias, state.todasLasFilas) {
            val activeCats = state.todasLasFilas.filter { it.tienePedido }.map { it.producto.categoriaId }.toSet()
            state.categorias.filter { it.id in activeCats }
        }
        if (categoriasConPedido.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text(stringResource(R.string.pedido_filter_all_categories)) }
                    )
                }
                items(categoriasConPedido, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryFilter == cat.id,
                        onClick = { selectedCategoryFilter = cat.id },
                        label = { Text(cat.nombre) }
                    )
                }
            }
        }

        // Selector WhatsApp vs Modo llamada
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = modeIndex == 0,
                onClick = { modeIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text(stringResource(R.string.pedido_mode_whatsapp))
            }
            SegmentedButton(
                selected = modeIndex == 1,
                onClick = { modeIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text(stringResource(R.string.pedido_mode_llamada))
            }
        }

        if (gruposPedido.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.pedido_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.pedido_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (modeIndex == 0) {
            // Vista previa WhatsApp
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                LazyColumn(contentPadding = PaddingValues(14.dp)) {
                    item {
                        Text(
                            text = mensajeWhatsApp,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                }
            }
        } else {
            // Modo llamada: tipografía grande y check rápido por ítem
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gruposPedido.forEach { grupo ->
                    item(key = "header_${grupo.categoriaId}") {
                        Surface(
                            color = bodegaColors.categoryYellowBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = grupo.categoriaNombre,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = bodegaColors.categoryYellowOnBg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    val filasGrupo = state.todasLasFilas.filter {
                        it.tienePedido && it.producto.categoriaId == grupo.categoriaId
                    }
                    items(filasGrupo, key = { "call_${it.producto.id}" }) { fila ->
                        val rowBg = if (fila.verificado) bodegaColors.checkedRowBg else MaterialTheme.colorScheme.surfaceVariant
                        Surface(
                            color = rowBg,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fila.producto.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (fila.verificado) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    val sub = buildString {
                                        if (fila.tieneCorreccion) {
                                            append(context.getString(R.string.pedido_call_original_hint, fila.cantidadPedida))
                                        }
                                        if (fila.producto.codigoSiigo.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(context.getString(R.string.pedido_call_code_hint, fila.producto.codigoSiigo))
                                        }
                                        if (fila.nota.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(fila.nota)
                                        }
                                    }
                                    if (sub.isNotEmpty()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (fila.tieneCorreccion) bodegaColors.correctionBadgeBg
                                            else MaterialTheme.colorScheme.primary
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = fila.cantidadVigente.toString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (fila.tieneCorreccion) bodegaColors.correctionBadgeOnBg
                                        else MaterialTheme.colorScheme.onPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(
                                    onClick = { viewModel.toggleVerificado(fila.producto.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (fila.verificado) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.surface
                                            )
                                            .border(
                                                width = 2.dp,
                                                color = if (fila.verificado) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (fila.verificado) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = stringResource(R.string.cd_toggle_check, fila.producto.nombre),
                                                tint = MaterialTheme.colorScheme.onTertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // Acciones principales
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { shareToWhatsApp(context, mensajeWhatsApp) { viewModel.notificarMensaje(it) } },
                enabled = gruposPedido.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = bodegaColors.whatsappGreen)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pedido_btn_send_whatsapp))
            }

            OutlinedButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("pedido", mensajeWhatsApp))
                    viewModel.notificarMensaje(R.string.pedido_copied_msg)
                },
                enabled = gruposPedido.isNotEmpty()
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pedido_btn_copy))
            }

            OutlinedButton(
                onClick = { viewModel.marcarJornadaEnviada() },
                enabled = gruposPedido.isNotEmpty()
            ) {
                Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pedido_btn_mark_sent))
            }

            OutlinedButton(onClick = { showNewJornadaDialog = true }) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pedido_btn_new_jornada))
            }
        }
    }

    if (showNewJornadaDialog) {
        val suggestedTitle = stringResource(
            R.string.bodega_default_jornada_title,
            FormatUtils.formatDate(System.currentTimeMillis())
        )
        var titleInput by remember { mutableStateOf(suggestedTitle) }
        AlertDialog(
            onDismissRequest = { showNewJornadaDialog = false },
            title = { Text(stringResource(R.string.pedido_new_jornada_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.pedido_new_jornada_dialog_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(stringResource(R.string.pedido_new_jornada_dialog_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.crearNuevaJornada(titleInput)
                        showNewJornadaDialog = false
                    },
                    enabled = titleInput.isNotBlank()
                ) {
                    Text(stringResource(R.string.btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewJornadaDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

private fun shareToWhatsApp(
    context: Context,
    text: String,
    onFallbackMessage: (Int) -> Unit
) {
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(whatsappIntent)
    } catch (_: ActivityNotFoundException) {
        val whatsappBusinessIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp.w4b")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(whatsappBusinessIntent)
        } catch (_: ActivityNotFoundException) {
            onFallbackMessage(R.string.pedido_whatsapp_missing_fallback)
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                context.getString(R.string.pedido_share_chooser_title)
            )
            context.startActivity(chooser)
        }
    }
}
