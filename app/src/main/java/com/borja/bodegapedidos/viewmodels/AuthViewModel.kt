package com.borja.bodegapedidos.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.borja.bodegapedidos.R
import com.borja.bodegapedidos.data.local.datastore.AppPreferencesRepository
import com.borja.bodegapedidos.domain.AuthRules
import com.borja.bodegapedidos.domain.AuthValidationError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthViewModel(
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    val isLoggedIn: StateFlow<Boolean?> = preferencesRepository.isLoggedIn
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val operatorName: StateFlow<String> = preferencesRepository.operatorName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val userEmail: StateFlow<String> = preferencesRepository.userEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _errorResId = MutableStateFlow<Int?>(null)
    val errorResId: StateFlow<Int?> = _errorResId.asStateFlow()

    fun limpiarError() {
        _errorResId.value = null
    }

    fun iniciarSesion(correo: String, contrasena: String) {
        if (_cargando.value) return
        val err = AuthRules.validarCorreo(correo) ?: AuthRules.validarContrasena(contrasena)
        if (err != null) {
            _errorResId.value = err.toStringRes()
            return
        }

        _cargando.value = true
        _errorResId.value = null
        viewModelScope.launch {
            try {
                val correoGuardado = preferencesRepository.userEmail.first()
                val hashGuardado = preferencesRepository.userPasswordHash.first()
                val correoNormalizado = correo.trim().lowercase()

                if (correoGuardado.isBlank() || hashGuardado.isBlank()) {
                    _errorResId.value = R.string.auth_error_no_account
                    return@launch
                }

                val match = withContext(Dispatchers.Default) {
                    correoNormalizado == correoGuardado &&
                        AuthRules.verificarContrasena(contrasena, hashGuardado)
                }
                if (match) {
                    preferencesRepository.establecerSesionIniciada(true)
                } else {
                    _errorResId.value = R.string.auth_error_invalid_credentials
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Login error", e)
                _errorResId.value = R.string.auth_error_generic
            } finally {
                _cargando.value = false
            }
        }
    }

    fun registrarCuenta(nombre: String, correo: String, contrasena: String) {
        if (_cargando.value) return
        val err = AuthRules.validarNombre(nombre)
            ?: AuthRules.validarCorreo(correo)
            ?: AuthRules.validarContrasena(contrasena)
        if (err != null) {
            _errorResId.value = err.toStringRes()
            return
        }

        _cargando.value = true
        _errorResId.value = null
        viewModelScope.launch {
            try {
                val hash = withContext(Dispatchers.Default) {
                    AuthRules.hashContrasena(contrasena)
                }
                preferencesRepository.registrarCuenta(nombre, correo, hash)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Register error", e)
                _errorResId.value = R.string.auth_error_generic
            } finally {
                _cargando.value = false
            }
        }
    }

    fun cambiarOperador(nombre: String) {
        viewModelScope.launch {
            preferencesRepository.setOperatorName(nombre)
        }
    }

    fun cerrarSesion() {
        if (_cargando.value) return
        _cargando.value = true
        viewModelScope.launch {
            try {
                preferencesRepository.establecerSesionIniciada(false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Logout error", e)
                _errorResId.value = R.string.auth_error_generic
            } finally {
                _cargando.value = false
            }
        }
    }

    fun borrarCuenta() {
        if (_cargando.value) return
        _cargando.value = true
        viewModelScope.launch {
            try {
                preferencesRepository.borrarCuenta()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Delete account error", e)
                _errorResId.value = R.string.auth_error_generic
            } finally {
                _cargando.value = false
            }
        }
    }

    private fun AuthValidationError.toStringRes(): Int = when (this) {
        AuthValidationError.NOMBRE_CORTO -> R.string.auth_error_name_short
        AuthValidationError.CORREO_VACIO -> R.string.auth_error_email_empty
        AuthValidationError.CORREO_INVALIDO -> R.string.auth_error_email_invalid
        AuthValidationError.CONTRASENA_CORTA -> R.string.auth_error_password_short
    }

    class Factory(
        private val repository: AppPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                return AuthViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
