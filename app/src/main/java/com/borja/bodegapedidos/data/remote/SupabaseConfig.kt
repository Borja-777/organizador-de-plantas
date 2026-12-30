package com.borja.bodegapedidos.data.remote

data class SupabaseConfig(
    val url: String,
    val anonKey: String,
    val accessToken: String = "",
    val warehouseId: String = ""
) {
    val isConfigured: Boolean
        get() = url.isNotBlank() && anonKey.isNotBlank()

    val normalizedUrl: String
        get() = url.trim().trimEnd('/')

    val bearerToken: String
        get() = accessToken.ifBlank { anonKey }
}
