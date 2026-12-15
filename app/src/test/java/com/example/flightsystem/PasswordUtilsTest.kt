package com.example.flightsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PasswordUtilsTest {

    @Test
    fun hashPassword_returnsSha256() {
        val result = hashPassword("admin123")

        assertEquals(
            "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9",
            result
        )
    }

    @Test
    fun hashPassword_differentPasswords_giveDifferentHashes() {
        assertNotEquals(hashPassword("secret1"), hashPassword("secret2"))
    }
}