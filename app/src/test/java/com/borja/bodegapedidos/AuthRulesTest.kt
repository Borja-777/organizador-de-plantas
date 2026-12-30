package com.borja.bodegapedidos

import com.borja.bodegapedidos.domain.AuthRules
import com.borja.bodegapedidos.domain.AuthValidationError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRulesTest {

    @Test
    fun hashContrasena_usesUniqueRandomSaltEachTime() {
        val hash1 = AuthRules.hashContrasena("ClaveSegura123", iterations = 1_000)
        val hash2 = AuthRules.hashContrasena("ClaveSegura123", iterations = 1_000)

        assertTrue(hash1.startsWith("pbkdf2_sha256\$1000\$"))
        assertNotEquals(hash1, hash2)
        assertTrue(AuthRules.verificarContrasena("ClaveSegura123", hash1))
        assertTrue(AuthRules.verificarContrasena("ClaveSegura123", hash2))
    }

    @Test
    fun verificarContrasena_rejectsWrongPasswordAndLegacyHashes() {
        val hash = AuthRules.hashContrasena("MiClave2026", iterations = 1_000)

        assertFalse(AuthRules.verificarContrasena("OtraClave2026", hash))
        assertFalse(AuthRules.verificarContrasena("MiClave2026", "deadbeef"))
        assertFalse(AuthRules.verificarContrasena("MiClave2026", "pbkdf2_sha256\$0\$aa\$bb"))
        assertFalse(AuthRules.verificarContrasena("MiClave2026", "pbkdf2_sha256\$1000\$zz\$bb"))
    }

    @Test
    fun validationHelpers_returnExpectedTypedErrors() {
        assertEquals(AuthValidationError.NOMBRE_CORTO, AuthRules.validarNombre("A"))
        assertNull(AuthRules.validarNombre("Yenci"))

        assertEquals(AuthValidationError.CORREO_VACIO, AuthRules.validarCorreo("   "))
        assertEquals(AuthValidationError.CORREO_INVALIDO, AuthRules.validarCorreo("no-es-correo"))
        assertNull(AuthRules.validarCorreo("bodega@ejemplo.com"))

        assertEquals(AuthValidationError.CONTRASENA_CORTA, AuthRules.validarContrasena("12345"))
        assertNull(AuthRules.validarContrasena("123456"))
    }
}
