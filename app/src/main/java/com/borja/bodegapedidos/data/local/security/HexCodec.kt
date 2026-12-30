package com.borja.bodegapedidos.data.local.security

/**
 * Codificador hexadecimal en Kotlin puro compatible con JVM y Android API 24+
 * sin depender de java.util.Base64 ni android.util.Base64.
 */
object HexCodec {
    private const val HEX_CHARS = "0123456789abcdef"

    fun encode(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    fun decode(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "Longitud hexadecimal inválida" }
        val out = ByteArray(hex.length / 2)
        var i = 0
        while (i < hex.length) {
            val high = Character.digit(hex[i], 16)
            val low = Character.digit(hex[i + 1], 16)
            require(high >= 0 && low >= 0) { "Carácter hexadecimal inválido" }
            out[i / 2] = ((high shl 4) + low).toByte()
            i += 2
        }
        return out
    }
}
