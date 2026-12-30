package com.borja.bodegapedidos.domain

import com.borja.bodegapedidos.data.local.security.HexCodec
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class AuthValidationError {
    NOMBRE_CORTO,
    CORREO_VACIO,
    CORREO_INVALIDO,
    CONTRASENA_CORTA
}

/**
 * Reglas de validación y hashing seguro PBKDF2WithHmacSHA256 con sal aleatoria
 * y comparación en tiempo constante para el acceso local de operadores.
 */
object AuthRules {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val FORMAT_PREFIX = "pbkdf2_sha256"
    const val DEFAULT_ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val secureRandom = SecureRandom()

    fun validarNombre(nombre: String): AuthValidationError? =
        if (nombre.trim().length < 2) AuthValidationError.NOMBRE_CORTO else null

    fun validarCorreo(correo: String): AuthValidationError? {
        val limpio = correo.trim()
        return when {
            limpio.isEmpty() -> AuthValidationError.CORREO_VACIO
            !EMAIL_REGEX.matches(limpio) -> AuthValidationError.CORREO_INVALIDO
            else -> null
        }
    }

    fun validarContrasena(contrasena: String): AuthValidationError? =
        if (contrasena.length < 6) AuthValidationError.CONTRASENA_CORTA else null

    fun generarSalt(): ByteArray = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }

    fun hashContrasena(
        contrasena: String,
        salt: ByteArray = generarSalt(),
        iterations: Int = DEFAULT_ITERATIONS
    ): String {
        val spec = PBEKeySpec(contrasena.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val derived = try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return "$FORMAT_PREFIX$$iterations$${HexCodec.encode(salt)}$${HexCodec.encode(derived)}"
    }

    fun verificarContrasena(contrasena: String, hashGuardado: String): Boolean {
        val parts = hashGuardado.split('$')
        if (parts.size != 4 || parts[0] != FORMAT_PREFIX) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations <= 0) return false
        return try {
            val salt = HexCodec.decode(parts[2])
            val expected = HexCodec.decode(parts[3])
            val spec = PBEKeySpec(contrasena.toCharArray(), salt, iterations, expected.size * 8)
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val actual = try {
                factory.generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
            MessageDigest.isEqual(expected, actual)
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}
