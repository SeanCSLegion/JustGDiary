package com.cov.justdiary.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UpdateSourceFallbackTest {
    @Test
    fun `tries sources in order until one succeeds`() = runBlocking {
        val tried = mutableListOf<String>()

        val result = firstSuccessfulSource(listOf("mirror", "github")) { source ->
            tried += source
            if (source == "mirror") throw IOException("mirror unavailable")
            "downloaded"
        }

        assertEquals("downloaded", result)
        assertEquals(listOf("mirror", "github"), tried)
    }

    @Test
    fun `reports the last error when every source fails`() {
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                firstSuccessfulSource(listOf("mirror", "github")) { source ->
                    throw IOException("$source unavailable")
                }
            }
        }

        assertTrue(error.message.orEmpty().contains("2 source"))
        assertTrue(error.message.orEmpty().contains("github unavailable"))
    }

    @Test
    fun `stops without trying another source when cancelled`() {
        val tried = mutableListOf<String>()
        assertThrows(CancellationException::class.java) {
            runBlocking {
                firstSuccessfulSource(listOf("mirror", "github")) { source ->
                    tried += source
                    throw CancellationException("cancelled")
                }
            }
        }

        assertEquals(listOf("mirror"), tried)
    }
}
