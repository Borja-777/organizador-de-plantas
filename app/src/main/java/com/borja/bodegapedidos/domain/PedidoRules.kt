package com.borja.bodegapedidos.domain

import com.borja.bodegapedidos.data.local.room.PedidoItemEntity
import java.text.Normalizer

enum class FiltroBodega {
    TODOS,
    CON_PEDIDO,
    PENDIENTES_CHECK,
    SIN_STOCK
}

data class ItemPedidoResumen(
    val productoNombre: String,
    val codigoSiigo: String,
    val cantidadPedida: Int,
    val cantidadCorregida: Int?,
    val verificado: Boolean,
    val nota: String
)

data class GrupoPedidoResumen(
    val categoriaId: String,
    val categoriaNombre: String,
    val proveedor: String,
    val items: List<ItemPedidoResumen>
)

data class EtiquetasWhatsApp(
    val headerTitle: (String) -> String,
    val headerDate: (String) -> String,
    val correctedSuffix: (Int) -> String,
    val footerTotal: (Int, Int) -> String,
    val emptyOrder: String
)

object PedidoRules {
    private val DEFAULT_STEPS = listOf(1, 6, 12, 24)
    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalizeForSearch(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
    }

    fun cantidadVigente(cantidadPedida: Int, cantidadCorregida: Int?): Int =
        (cantidadCorregida ?: cantidadPedida).coerceAtLeast(0)

    fun tienePedido(cantidadPedida: Int, cantidadCorregida: Int?): Boolean =
        cantidadVigente(cantidadPedida, cantidadCorregida) > 0

    fun parsePasosRapidos(csv: String): List<Int> {
        val parsed = csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it > 0 }
            .distinct()
        return parsed.ifEmpty { DEFAULT_STEPS }
    }

    /**
     * Resolución de conflictos Last-Write-Wins (LWW) entre copia local y remota.
     * En empate de marca de tiempo se preserva la versión local para no perder cambios del operador.
     */
    fun resolverConflictoLww(
        local: PedidoItemEntity?,
        remoto: PedidoItemEntity
    ): PedidoItemEntity {
        if (local == null) return remoto
        return if (remoto.updatedAt > local.updatedAt) remoto else local
    }

    fun formatearMensajeWhatsApp(
        tituloJornada: String,
        fechaTexto: String,
        grupos: List<GrupoPedidoResumen>,
        etiquetas: EtiquetasWhatsApp
    ): String {
        val gruposFiltrados = grupos.mapNotNull { grupo ->
            val itemsConPedido = grupo.items.filter { tienePedido(it.cantidadPedida, it.cantidadCorregida) }
            if (itemsConPedido.isEmpty()) null else grupo.copy(items = itemsConPedido)
        }

        if (gruposFiltrados.isEmpty()) {
            return etiquetas.emptyOrder
        }

        val sb = StringBuilder()
        sb.appendLine("*${etiquetas.headerTitle(tituloJornada)}*")
        if (fechaTexto.isNotBlank()) {
            sb.appendLine(etiquetas.headerDate(fechaTexto))
        }
        sb.appendLine()

        var totalRefs = 0
        var totalUnits = 0

        gruposFiltrados.forEachIndexed { index, grupo ->
            if (index > 0) sb.appendLine()
            sb.appendLine("*${grupo.categoriaNombre}*")
            grupo.items.forEach { item ->
                val vigente = cantidadVigente(item.cantidadPedida, item.cantidadCorregida)
                totalRefs += 1
                totalUnits += vigente
                val correccion = if (
                    item.cantidadCorregida != null &&
                    item.cantidadCorregida != item.cantidadPedida
                ) {
                    etiquetas.correctedSuffix(item.cantidadPedida)
                } else {
                    ""
                }
                val nota = if (item.nota.isNotBlank()) " - ${item.nota.trim()}" else ""
                sb.appendLine("- ${item.productoNombre}: $vigente$correccion$nota")
            }
        }

        sb.appendLine()
        sb.append(etiquetas.footerTotal(totalRefs, totalUnits))
        return sb.toString()
    }
}
