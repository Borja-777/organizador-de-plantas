package com.borja.bodegapedidos.data.local.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.borja.bodegapedidos.BuildConfig
import com.borja.bodegapedidos.data.local.security.KeystoreSecretCipher
import com.borja.bodegapedidos.data.local.security.SecretCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.bodegaDataStore: DataStore<Preferences> by preferencesDataStore(name = "bodega_preferences")

class AppPreferencesRepository(
    private val store: DataStore<Preferences>,
    private val secretCipher: SecretCipher = KeystoreSecretCipher(),
    private val defaultSupabaseUrl: String = BuildConfig.DEFAULT_SUPABASE_URL,
    private val defaultSupabaseAnonKey: String = BuildConfig.DEFAULT_SUPABASE_ANON_KEY
) {
    constructor(context: Context) : this(context.applicationContext.bodegaDataStore)

    private val preferences = store.data.catch { e ->
        if (e is IOException) {
            Log.e("AppPreferences", "Error reading DataStore", e)
            emit(emptyPreferences())
        } else {
            throw e
        }
    }

    companion object {
        val DARK_THEME_KEY = booleanPreferencesKey("dark_theme_enabled")
        val AUTO_SYNC_KEY = booleanPreferencesKey("auto_sync_enabled")
        val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
        val IS_LOGGED_IN_KEY = booleanPreferencesKey("is_logged_in")
        val OPERATOR_NAME_KEY = stringPreferencesKey("operator_name")
        val USER_EMAIL_KEY = stringPreferencesKey("user_email")
        val USER_PASSWORD_HASH_KEY = stringPreferencesKey("user_password_hash_enc")
        val SUPABASE_URL_KEY = stringPreferencesKey("supabase_url_enc")
        val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key_enc")
        val SUPABASE_ACCESS_TOKEN_KEY = stringPreferencesKey("supabase_access_token_enc")
        val ACTIVE_JORNADA_ID_KEY = stringPreferencesKey("active_jornada_id")
        val SIIGO_WAREHOUSE_FILTER_KEY = stringPreferencesKey("siigo_warehouse_filter")
        val LAST_SIIGO_SYNC_MS_KEY = longPreferencesKey("last_siigo_sync_ms")
        val LAST_TEAM_SYNC_MS_KEY = longPreferencesKey("last_team_sync_ms")
    }

    val isDarkTheme: Flow<Boolean> = preferences.map { it[DARK_THEME_KEY] ?: false }
    val isAutoSyncEnabled: Flow<Boolean> = preferences.map { it[AUTO_SYNC_KEY] ?: true }
    val areNotificationsEnabled: Flow<Boolean> = preferences.map { it[NOTIFICATIONS_ENABLED_KEY] ?: true }
    val isLoggedIn: Flow<Boolean> = preferences.map { it[IS_LOGGED_IN_KEY] ?: false }
    val operatorName: Flow<String> = preferences.map { it[OPERATOR_NAME_KEY] ?: "" }
    val userEmail: Flow<String> = preferences.map { it[USER_EMAIL_KEY] ?: "" }
    val activeJornadaId: Flow<String> = preferences.map { it[ACTIVE_JORNADA_ID_KEY] ?: "" }
    val siigoWarehouseFilter: Flow<String> = preferences.map { it[SIIGO_WAREHOUSE_FILTER_KEY] ?: "" }
    val lastSiigoSyncMs: Flow<Long> = preferences.map { it[LAST_SIIGO_SYNC_MS_KEY] ?: 0L }
    val lastTeamSyncMs: Flow<Long> = preferences.map { it[LAST_TEAM_SYNC_MS_KEY] ?: 0L }

    val userPasswordHash: Flow<String> = preferences.map { prefs ->
        val raw = prefs[USER_PASSWORD_HASH_KEY] ?: ""
        if (raw.isEmpty()) "" else secretCipher.decrypt(raw)
    }

    val supabaseUrl: Flow<String> = preferences.map { prefs ->
        val raw = prefs[SUPABASE_URL_KEY] ?: ""
        val decoded = if (raw.isEmpty()) "" else secretCipher.decrypt(raw)
        decoded.ifBlank { defaultSupabaseUrl }
    }

    val supabaseAnonKey: Flow<String> = preferences.map { prefs ->
        val raw = prefs[SUPABASE_ANON_KEY] ?: ""
        val decoded = if (raw.isEmpty()) "" else secretCipher.decrypt(raw)
        decoded.ifBlank { defaultSupabaseAnonKey }
    }

    val supabaseAccessToken: Flow<String> = preferences.map { prefs ->
        val raw = prefs[SUPABASE_ACCESS_TOKEN_KEY] ?: ""
        if (raw.isEmpty()) "" else secretCipher.decrypt(raw)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        store.edit { it[DARK_THEME_KEY] = enabled }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        store.edit { it[AUTO_SYNC_KEY] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        store.edit { it[NOTIFICATIONS_ENABLED_KEY] = enabled }
    }

    suspend fun setOperatorName(name: String) {
        store.edit { it[OPERATOR_NAME_KEY] = name.trim() }
    }

    suspend fun setActiveJornadaId(jornadaId: String) {
        store.edit { it[ACTIVE_JORNADA_ID_KEY] = jornadaId }
    }

    suspend fun setLastSiigoSyncMs(epochMs: Long) {
        store.edit { it[LAST_SIIGO_SYNC_MS_KEY] = epochMs }
    }

    suspend fun setLastTeamSyncMs(epochMs: Long) {
        store.edit { it[LAST_TEAM_SYNC_MS_KEY] = epochMs }
    }

    suspend fun guardarConexionSupabase(url: String, anonKey: String, warehouseId: String) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanAnon = anonKey.trim()
        store.edit { prefs ->
            if (cleanUrl.isEmpty()) {
                prefs.remove(SUPABASE_URL_KEY)
            } else {
                prefs[SUPABASE_URL_KEY] = secretCipher.encrypt(cleanUrl)
            }
            if (cleanAnon.isEmpty()) {
                prefs.remove(SUPABASE_ANON_KEY)
            } else {
                prefs[SUPABASE_ANON_KEY] = secretCipher.encrypt(cleanAnon)
            }
            prefs[SIIGO_WAREHOUSE_FILTER_KEY] = warehouseId.trim()
        }
    }

    suspend fun guardarAccessToken(token: String) {
        store.edit { prefs ->
            if (token.isBlank()) {
                prefs.remove(SUPABASE_ACCESS_TOKEN_KEY)
            } else {
                prefs[SUPABASE_ACCESS_TOKEN_KEY] = secretCipher.encrypt(token)
            }
        }
    }

    suspend fun registrarCuenta(nombre: String, correo: String, passwordHash: String) {
        store.edit { prefs ->
            prefs[OPERATOR_NAME_KEY] = nombre.trim()
            prefs[USER_EMAIL_KEY] = correo.trim().lowercase()
            prefs[USER_PASSWORD_HASH_KEY] = secretCipher.encrypt(passwordHash)
            prefs[IS_LOGGED_IN_KEY] = true
        }
    }

    suspend fun establecerSesionIniciada(iniciada: Boolean) {
        store.edit { it[IS_LOGGED_IN_KEY] = iniciada }
    }

    suspend fun borrarCuenta() {
        store.edit { prefs ->
            prefs.remove(USER_EMAIL_KEY)
            prefs.remove(USER_PASSWORD_HASH_KEY)
            prefs.remove(SUPABASE_ACCESS_TOKEN_KEY)
            prefs[IS_LOGGED_IN_KEY] = false
        }
    }
}
