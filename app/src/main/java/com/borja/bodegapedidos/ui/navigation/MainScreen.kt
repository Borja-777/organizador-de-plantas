package com.borja.bodegapedidos.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.data.local.datastore.AppPreferencesRepository
import com.borja.bodegapedidos.data.local.room.AppDatabase
import com.borja.bodegapedidos.data.repository.BodegaRepository
import com.borja.bodegapedidos.notifications.SyncScheduler
import com.borja.bodegapedidos.ui.screens.AjustesScreen
import com.borja.bodegapedidos.ui.screens.BodegaScreen
import com.borja.bodegapedidos.ui.screens.CatalogoScreen
import com.borja.bodegapedidos.ui.screens.FormatUtils
import com.borja.bodegapedidos.ui.screens.LoginScreen
import com.borja.bodegapedidos.ui.screens.ResumenPedidoScreen
import com.borja.bodegapedidos.viewmodels.AuthViewModel
import com.borja.bodegapedidos.viewmodels.BodegaViewModel
import com.borja.bodegapedidos.viewmodels.ThemeViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun MainScreen(
    preferencesRepository: AppPreferencesRepository,
    themeViewModel: ThemeViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(preferencesRepository)
    )
    val isLoggedIn by authViewModel.isLoggedIn.collectAsStateWithLifecycle()

    when (isLoggedIn) {
        null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        false -> {
            LoginScreen(authViewModel = authViewModel)
            return
        }
        true -> Unit
    }

    val bodegaRepository = remember(context) {
        BodegaRepository(AppDatabase.getDatabase(context).bodegaDao())
    }
    val bodegaViewModel: BodegaViewModel = viewModel(
        factory = BodegaViewModel.Factory(bodegaRepository, preferencesRepository)
    )

    val defaultJornadaTitle = stringResource(
        R.string.bodega_default_jornada_title,
        FormatUtils.formatDate(System.currentTimeMillis())
    )
    LaunchedEffect(bodegaViewModel) {
        bodegaViewModel.inicializar(defaultJornadaTitle)
    }

    val autoSync by themeViewModel.isAutoSyncEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by themeViewModel.areNotificationsEnabled.collectAsStateWithLifecycle()
    LaunchedEffect(autoSync, notificationsEnabled) {
        SyncScheduler.sincronizar(context, autoSync || notificationsEnabled)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bodegaViewModel, context) {
        bodegaViewModel.mensajes.collectLatest { message ->
            val text = if (message.formatArgs.isEmpty()) {
                context.getString(message.resId)
            } else {
                context.getString(message.resId, *message.formatArgs.toTypedArray())
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        },
        bottomBar = {
            NavigationBar {
                val items = listOf(
                    Triple(Rutas.Bodega.ruta, R.string.nav_bodega, Icons.Default.Inventory2),
                    Triple(Rutas.Pedido.ruta, R.string.nav_pedido, Icons.Default.ShoppingCartCheckout),
                    Triple(Rutas.Catalogo.ruta, R.string.nav_catalogo, Icons.Default.ListAlt),
                    Triple(Rutas.Ajustes.ruta, R.string.nav_ajustes, Icons.Default.Settings)
                )
                items.forEach { (route, labelRes, icon) ->
                    NavigationBarItem(
                        icon = { Icon(imageVector = icon, contentDescription = null) },
                        label = { Text(stringResource(labelRes)) },
                        selected = currentRoute == route,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Rutas.Bodega.ruta,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Rutas.Bodega.ruta) {
                BodegaScreen(viewModel = bodegaViewModel)
            }
            composable(Rutas.Pedido.ruta) {
                ResumenPedidoScreen(viewModel = bodegaViewModel)
            }
            composable(Rutas.Catalogo.ruta) {
                CatalogoScreen(viewModel = bodegaViewModel)
            }
            composable(Rutas.Ajustes.ruta) {
                AjustesScreen(
                    bodegaViewModel = bodegaViewModel,
                    themeViewModel = themeViewModel,
                    authViewModel = authViewModel
                )
            }
        }
    }
}
