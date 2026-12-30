package com.borja.bodegapedidos.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.borja.bodegapedidos.data.local.datastore.AppPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    val isDarkTheme: StateFlow<Boolean> = preferencesRepository.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val isAutoSyncEnabled: StateFlow<Boolean> = preferencesRepository.isAutoSyncEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val areNotificationsEnabled: StateFlow<Boolean> = preferencesRepository.areNotificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val supabaseUrl: StateFlow<String> = preferencesRepository.supabaseUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val supabaseAnonKey: StateFlow<String> = preferencesRepository.supabaseAnonKey
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val siigoWarehouseFilter: StateFlow<String> = preferencesRepository.siigoWarehouseFilter
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkTheme(enabled) }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSyncEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    class Factory(
        private val repository: AppPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ThemeViewModel::class.java)) {
                return ThemeViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
