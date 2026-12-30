package com.borja.bodegapedidos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.ui.theme.LocalBodegaColors
import com.borja.bodegapedidos.viewmodels.AuthViewModel
import com.borja.bodegapedidos.viewmodels.BodegaViewModel
import com.borja.bodegapedidos.viewmodels.ThemeViewModel

@Composable
fun AjustesScreen(
    bodegaViewModel: BodegaViewModel,
    themeViewModel: ThemeViewModel,
    authViewModel: AuthViewModel
) {
    val context = LocalContext.current
    val bodegaColors = LocalBodegaColors.current
    val state by bodegaViewModel.uiState.collectAsStateWithLifecycle()

    val darkTheme by themeViewModel.isDarkTheme.collectAsStateWithLifecycle()
    val autoSync by themeViewModel.isAutoSyncEnabled.collectAsStateWithLifecycle()
    val notifications by themeViewModel.areNotificationsEnabled.collectAsStateWithLifecycle()
    val savedUrl by themeViewModel.supabaseUrl.collectAsStateWithLifecycle()
    val savedAnon by themeViewModel.supabaseAnonKey.collectAsStateWithLifecycle()
    val savedWarehouse by themeViewModel.siigoWarehouseFilter.collectAsStateWithLifecycle()

    val operatorName by authViewModel.operatorName.collectAsStateWithLifecycle()
    val userEmail by authViewModel.userEmail.collectAsStateWithLifecycle()

    var urlInput by remember(savedUrl) { mutableStateOf(savedUrl) }
    var anonInput by remember(savedAnon) { mutableStateOf(savedAnon) }
    var warehouseInput by remember(savedWarehouse) { mutableStateOf(savedWarehouse) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val operadores = listOf(
        stringResource(R.string.operator_yenci),
        stringResource(R.string.operator_emmanuel),
        stringResource(R.string.operator_negocio)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.ajustes_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Operador actual
        Text(
            text = stringResource(R.string.ajustes_section_operator),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            operadores.forEach { op ->
                FilterChip(
                    selected = operatorName.equals(op, ignoreCase = true),
                    onClick = { authViewModel.cambiarOperador(op) },
                    label = { Text(op) }
                )
            }
        }

        HorizontalDivider()

        // Preferencias
        Text(
            text = stringResource(R.string.ajustes_section_preferences),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        PreferenceSwitchRow(
            title = stringResource(R.string.ajustes_dark_theme),
            description = stringResource(R.string.ajustes_dark_theme_desc),
            checked = darkTheme,
            onCheckedChange = { themeViewModel.setDarkTheme(it) }
        )
        PreferenceSwitchRow(
            title = stringResource(R.string.ajustes_auto_sync),
            description = stringResource(R.string.ajustes_auto_sync_desc),
            checked = autoSync,
            onCheckedChange = { themeViewModel.setAutoSyncEnabled(it) }
        )
        PreferenceSwitchRow(
            title = stringResource(R.string.ajustes_notifications),
            description = stringResource(R.string.ajustes_notifications_desc),
            checked = notifications,
            onCheckedChange = { themeViewModel.setNotificationsEnabled(it) }
        )

        HorizontalDivider()

        // Conexión Supabase + Siigo
        Text(
            text = stringResource(R.string.ajustes_section_supabase),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Surface(
            color = bodegaColors.warningBannerBg,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = bodegaColors.warningBannerOnBg
                )
                Text(
                    text = stringResource(R.string.ajustes_siigo_security_banner),
                    style = MaterialTheme.typography.bodySmall,
                    color = bodegaColors.warningBannerOnBg
                )
            }
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text(stringResource(R.string.ajustes_supabase_url_label)) },
            placeholder = { Text(stringResource(R.string.ajustes_supabase_url_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = anonInput,
            onValueChange = { anonInput = it },
            label = { Text(stringResource(R.string.ajustes_supabase_anon_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = warehouseInput,
            onValueChange = { warehouseInput = it },
            label = { Text(stringResource(R.string.ajustes_warehouse_label)) },
            placeholder = { Text(stringResource(R.string.ajustes_warehouse_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { bodegaViewModel.guardarConexionSupabase(urlInput, anonInput, warehouseInput) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.ajustes_btn_save_connection))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.ajustes_last_team_sync,
                        FormatUtils.formatSyncTime(context, state.lastTeamSyncMs)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(
                        R.string.ajustes_last_siigo_sync,
                        FormatUtils.formatSyncTime(context, state.lastSiigoSyncMs)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.ajustes_pending_items, state.pendingSyncCount),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { bodegaViewModel.sincronizarConEquipo() },
                        enabled = !state.isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ajustes_sync_team_btn))
                    }
                    OutlinedButton(
                        onClick = { bodegaViewModel.sincronizarCatalogoSiigo() },
                        enabled = !state.isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ajustes_sync_siigo_btn))
                    }
                }
            }
        }

        HorizontalDivider()

        // Sesión local
        Text(
            text = stringResource(R.string.ajustes_section_session),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(R.string.ajustes_logged_as, userEmail),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { authViewModel.cerrarSesion() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.ajustes_btn_logout))
            }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.ajustes_btn_delete_account))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.ajustes_delete_dialog_title)) },
            text = { Text(stringResource(R.string.ajustes_delete_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        authViewModel.borrarCuenta()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.btn_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
