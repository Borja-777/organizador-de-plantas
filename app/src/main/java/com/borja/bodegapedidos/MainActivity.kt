package com.borja.bodegapedidos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.borja.bodegapedidos.data.local.datastore.AppPreferencesRepository
import com.borja.bodegapedidos.ui.navigation.MainScreen
import com.borja.bodegapedidos.ui.theme.BodegaPedidosTheme
import com.borja.bodegapedidos.viewmodels.ThemeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences = remember { AppPreferencesRepository(applicationContext) }
            val themeViewModel: ThemeViewModel = viewModel(
                factory = ThemeViewModel.Factory(preferences)
            )
            val isDarkTheme by themeViewModel.isDarkTheme.collectAsStateWithLifecycle()

            BodegaPedidosTheme(darkTheme = isDarkTheme) {
                MainScreen(
                    preferencesRepository = preferences,
                    themeViewModel = themeViewModel
                )
            }
        }
    }
}
