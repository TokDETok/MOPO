package com.sentatsentut.mopo

import com.sentatsentut.mopo.data.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun generatedSaltAndHashHaveExpectedLengthsAndUniqueness() {
        val first = PasswordHasher.hashPassword("rahasiaku123")
        val second = PasswordHasher.hashPassword("rahasiaku123")

        assertEquals(32, first.saltHex.length)
        assertEquals(64, first.hashHex.length)
        assertNotEquals("Each hash must generate a fresh random salt", first.saltHex, second.saltHex)
        assertNotEquals("Different salts must yield different hashes", first.hashHex, second.hashHex)
    }

    @Test
    fun verifyPasswordMatchesCorrectAndRejectsWrongOrBlankInputs() {
        val hashed = PasswordHasher.hashPassword("MopoJogja#2026")

        assertTrue(PasswordHasher.verifyPassword("MopoJogja#2026", hashed.hashHex, hashed.saltHex))
        assertFalse(PasswordHasher.verifyPassword("MopoJogja#2025", hashed.hashHex, hashed.saltHex))
        assertFalse(PasswordHasher.verifyPassword("", hashed.hashHex, hashed.saltHex))
        assertFalse(PasswordHasher.verifyPassword("MopoJogja#2026", "", hashed.saltHex))
        assertFalse(PasswordHasher.verifyPassword("MopoJogja#2026", hashed.hashHex, ""))
        assertFalse(PasswordHasher.verifyPassword("MopoJogja#2026", hashed.hashHex, "not-valid-hex"))
    }

    @Test
    fun hashMatchesPythonBackendPbkdf2TestVector() {
        val fixedSalt = "00112233445566778899aabbccddeeff"
        val expectedFromPythonStdlib = "010a04d302fa674a96e69429938277e17ebe8043d3fc051c93573a896c9571fa"

        val computed = PasswordHasher.hashPassword("rahasiaku123", fixedSalt)

        assertEquals(expectedFromPythonStdlib, computed.hashHex)
        assertTrue(PasswordHasher.verifyPassword("rahasiaku123", expectedFromPythonStdlib, fixedSalt))
    }
}
