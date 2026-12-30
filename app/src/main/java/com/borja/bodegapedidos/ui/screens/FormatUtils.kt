package com.borja.bodegapedidos.ui.screens

import android.content.Context
import com.borja.bodegapedidos.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {
    private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("es", "CO"))
    private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale("es", "CO"))

    fun formatStock(stock: Double): String {
        val rounded = stock.toLong()
        return if (stock == rounded.toDouble()) {
            rounded.toString()
        } else {
            String.format(Locale.US, "%.1f", stock)
        }
    }

    fun formatDate(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .format(DATE_FORMAT)
    }

    fun formatSyncTime(context: Context, epochMs: Long): String {
        if (epochMs <= 0L) return context.getString(R.string.bodega_never_synced)
        return Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .format(DATE_TIME_FORMAT)
    }
}
