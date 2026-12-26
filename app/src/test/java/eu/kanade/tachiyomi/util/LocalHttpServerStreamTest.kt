package eu.kanade.tachiyomi.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.IOException

class LocalHttpServerStreamTest {

    @Test
    fun `skips exactly the requested number of bytes`() {
        val stream = ByteArrayInputStream(byteArrayOf(1, 2, 3))

        skipFully(stream, 2)

        assertEquals(3, stream.read())
    }

    @Test
    fun `fails when the source ends before a requested range offset`() {
        val stream = ByteArrayInputStream(byteArrayOf(1))

        val error = org.junit.jupiter.api.Assertions.assertThrows(EOFException::class.java) {
            skipFully(stream, 2)
        }

        assertTrue(error.message.orEmpty().contains("Unexpected end of stream"))
    }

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
