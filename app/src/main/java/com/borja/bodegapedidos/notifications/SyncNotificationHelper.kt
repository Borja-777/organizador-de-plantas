package com.borja.bodegapedidos.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.borja.bodegapedidos.MainActivity
import com.borja.bodegapedidos.R

object SyncNotificationHelper {
    const val CHANNEL_ID = "bodega_pedidos_alertas"
    const val NOTIFICATION_ID = 2001
    val SMALL_ICON_RES: Int = R.drawable.ic_stat_bodega

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(canal)
    }

    fun tienePermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * Construye el resumen de nombres para el cuerpo de la notificación.
     * Devuelve null si no hay nombres pendientes.
     */
    fun formatearListaNombres(
        nombresPendientes: List<String>,
        formatExtra: (lista: String, resto: Int) -> String
    ): String? {
        if (nombresPendientes.isEmpty()) return null
        val primeros = nombresPendientes.take(3).joinToString(", ")
        return if (nombresPendientes.size > 3) {
            formatExtra(primeros, nombresPendientes.size - 3)
        } else {
            primeros
        }
    }

    @SuppressLint("MissingPermission")
    fun mostrarPendientesCheck(context: Context, nombresPendientes: List<String>) {
        val lista = formatearListaNombres(nombresPendientes) { primeros, extra ->
            context.getString(R.string.notif_pending_extra, primeros, extra)
        } ?: return

        if (!tienePermiso(context)) return
        crearCanal(context)

        val title = if (nombresPendientes.size == 1) {
            context.getString(R.string.notif_pending_single_title)
        } else {
            context.getString(R.string.notif_pending_multi_title, nombresPendientes.size)
        }
        val body = context.getString(R.string.notif_pending_body, lista)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(SMALL_ICON_RES)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
