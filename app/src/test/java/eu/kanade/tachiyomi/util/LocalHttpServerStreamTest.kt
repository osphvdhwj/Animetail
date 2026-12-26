package eu.kanade.tachiyomi.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.IOException

class LocalHttpServerStreamTest {

    @Test
    fun `closes tracked response input when response preparation fails`() {
        var closed = false
        val stream = object : ByteArrayInputStream(byteArrayOf(1)) {
            override fun close() {
                closed = true
                super.close()
            }
        }

        val error = org.junit.jupiter.api.Assertions.assertThrows(IOException::class.java) {
            closeOnFailure(stream) { throw IOException("response preparation failed") }
        }

        assertTrue(closed)
        assertEquals("response preparation failed", error.message)
    }

    @Test
    fun `keeps response failure when stream close also fails`() {
        val closeFailure = IOException("close failed")
        val responseFailure = IOException("response failed")
        val stream = object : ByteArrayInputStream(byteArrayOf(1)) {
            override fun close() {
                throw closeFailure
            }
        }

        val error = org.junit.jupiter.api.Assertions.assertThrows(IOException::class.java) {
            closeOnFailure(stream) { throw responseFailure }
        }

        assertSame(responseFailure, error)
        assertEquals(listOf(closeFailure), error.suppressed.toList())
    }
}
