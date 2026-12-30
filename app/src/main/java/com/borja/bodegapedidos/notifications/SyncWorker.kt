package com.borja.bodegapedidos.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.borja.bodegapedidos.data.local.datastore.AppPreferencesRepository
import com.borja.bodegapedidos.data.local.room.AppDatabase
import com.borja.bodegapedidos.data.local.room.CatalogoInicial
import com.borja.bodegapedidos.data.remote.SupabaseConfig
import com.borja.bodegapedidos.data.repository.BodegaRepository
import kotlinx.coroutines.flow.first

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = AppPreferencesRepository(applicationContext)
        val dao = AppDatabase.getDatabase(applicationContext).bodegaDao()
        val repository = BodegaRepository(dao)

        val autoSync = prefs.isAutoSyncEnabled.first()
        val notificationsEnabled = prefs.areNotificationsEnabled.first()
        val jornadaId = prefs.activeJornadaId.first().ifBlank { CatalogoInicial.JORNADA_INICIAL_ID }

        if (autoSync) {
            val config = SupabaseConfig(
                url = prefs.supabaseUrl.first(),
                anonKey = prefs.supabaseAnonKey.first(),
                accessToken = prefs.supabaseAccessToken.first(),
                warehouseId = prefs.siigoWarehouseFilter.first()
            )
            if (config.isConfigured) {
                try {
                    val result = repository.sincronizarConEquipo(config)
                    prefs.setLastTeamSyncMs(result.syncedAtMs)
                } catch (e: Exception) {
                    Log.w("SyncWorker", "Sync failed; will retry", e)
                    return Result.retry()
                }
            }
        }

        if (notificationsEnabled) {
            val pendientes = repository.obtenerItemsPendientesSinCheck(jornadaId)
            if (pendientes.isNotEmpty()) {
                SyncNotificationHelper.mostrarPendientesCheck(
                    context = applicationContext,
                    nombresPendientes = pendientes.map { it.first.nombre }
                )
            }
        }

        return Result.success()
    }
}
