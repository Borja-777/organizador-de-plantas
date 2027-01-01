package com.borja.bodegapedidos.data.remote

import com.borja.bodegapedidos.data.remote.dto.CategoriaDto
import com.borja.bodegapedidos.data.remote.dto.JornadaPedidoDto
import com.borja.bodegapedidos.data.remote.dto.PedidoItemDto
import com.borja.bodegapedidos.data.remote.dto.ProductoDto
import com.borja.bodegapedidos.data.remote.dto.SiigoSyncRequestDto
import com.borja.bodegapedidos.data.remote.dto.SiigoSyncResponseDto
import com.borja.bodegapedidos.data.remote.dto.SupabaseAuthRequestDto
import com.borja.bodegapedidos.data.remote.dto.SupabaseAuthResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class SupabaseApiClient(
    private val client: OkHttpClient = defaultClient(),
    private val json: Json = defaultJson
) {
    suspend fun fetchCategorias(config: SupabaseConfig): List<CategoriaDto> =
        getList(config, "/rest/v1/categorias?select=*&order=orden.asc") { body ->
            json.decodeFromString(body)
        }

    suspend fun upsertCategorias(config: SupabaseConfig, items: List<CategoriaDto>) {
        if (items.isEmpty()) return
        postUpsert(config, "/rest/v1/categorias", json.encodeToString(items))
    }

    suspend fun fetchProductos(config: SupabaseConfig): List<ProductoDto> {
        val all = mutableListOf<ProductoDto>()
        var offset = 0
        val pageSize = 1000
        while (true) {
            val page: List<ProductoDto> = getList(
                config,
                "/rest/v1/productos?select=*&order=orden_en_categoria.asc,id.asc&limit=$pageSize&offset=$offset"
            ) { body ->
                json.decodeFromString(body)
            }
            all.addAll(page)
            if (page.size < pageSize) break
            offset += pageSize
        }
        return all
    }

    suspend fun upsertProductos(config: SupabaseConfig, items: List<ProductoDto>) {
        if (items.isEmpty()) return
        postUpsert(config, "/rest/v1/productos", json.encodeToString(items))
    }

    suspend fun fetchJornadas(config: SupabaseConfig): List<JornadaPedidoDto> =
        getList(config, "/rest/v1/jornadas_pedido?select=*&order=created_at.desc") { body ->
            json.decodeFromString(body)
        }

    suspend fun upsertJornadas(config: SupabaseConfig, items: List<JornadaPedidoDto>) {
        if (items.isEmpty()) return
        postUpsert(config, "/rest/v1/jornadas_pedido", json.encodeToString(items))
    }

    suspend fun fetchPedidoItems(config: SupabaseConfig): List<PedidoItemDto> =
        getList(config, "/rest/v1/pedido_items?select=*") { body ->
            json.decodeFromString(body)
        }

    suspend fun upsertPedidoItems(config: SupabaseConfig, items: List<PedidoItemDto>) {
        if (items.isEmpty()) return
        postUpsert(config, "/rest/v1/pedido_items", json.encodeToString(items))
    }

    suspend fun triggerSiigoSync(
        config: SupabaseConfig,
        warehouseId: String? = null
    ): SiigoSyncResponseDto = withContext(Dispatchers.IO) {
        val payload = json.encodeToString(
            SiigoSyncRequestDto(warehouseId = warehouseId?.trim()?.takeIf { it.isNotEmpty() })
        )
        val request = Request.Builder()
            .url("${config.normalizedUrl}/functions/v1/sync-siigo-products")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.bearerToken}")
            .header("Content-Type", JSON_MEDIA_TYPE_VALUE)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${body.take(240)}")
            }
            if (body.isBlank()) {
                SiigoSyncResponseDto(ok = true)
            } else {
                json.decodeFromString<SiigoSyncResponseDto>(body)
            }
        }
    }

    suspend fun signInWithPassword(
        config: SupabaseConfig,
        email: String,
        password: String
    ): SupabaseAuthResponseDto = withContext(Dispatchers.IO) {
        val payload = json.encodeToString(SupabaseAuthRequestDto(email = email, password = password))
        val request = Request.Builder()
            .url("${config.normalizedUrl}/auth/v1/token?grant_type=password")
            .header("apikey", config.anonKey)
            .header("Content-Type", JSON_MEDIA_TYPE_VALUE)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${body.take(240)}")
            }
            json.decodeFromString<SupabaseAuthResponseDto>(body)
        }
    }

    private suspend fun <T> getList(
        config: SupabaseConfig,
        path: String,
        parser: (String) -> List<T>
    ): List<T> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${config.normalizedUrl}$path")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.bearerToken}")
            .header("Accept", JSON_MEDIA_TYPE_VALUE)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${body.take(240)}")
            }
            if (body.isBlank()) emptyList() else parser(body)
        }
    }

    private suspend fun postUpsert(
        config: SupabaseConfig,
        path: String,
        jsonBody: String
    ) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${config.normalizedUrl}$path")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.bearerToken}")
            .header("Content-Type", JSON_MEDIA_TYPE_VALUE)
            .header("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val body = response.body?.string().orEmpty()
                throw IOException("HTTP ${response.code}: ${body.take(240)}")
            }
        }
    }

    companion object {
        private const val JSON_MEDIA_TYPE_VALUE = "application/json"
        private val JSON_MEDIA_TYPE = JSON_MEDIA_TYPE_VALUE.toMediaType()

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = true
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
