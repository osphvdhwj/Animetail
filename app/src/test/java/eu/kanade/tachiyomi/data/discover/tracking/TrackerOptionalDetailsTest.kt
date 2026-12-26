package eu.kanade.tachiyomi.data.discover.tracking

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class TrackerOptionalDetailsTest {

    @Test
    fun `returns provider details when lookup succeeds`() = runTest {
        fetchTrackerDetailsOrNull { "details" } shouldBe "details"
    }

    @Test
    fun `returns null for ordinary provider lookup failure`() = runTest {
        assertNull(fetchTrackerDetailsOrNull<String> { error("provider unavailable") })
    }

    @Test
    fun `propagates provider lookup cancellation`() = runTest {
        val cancellation = CancellationException("lookup cancelled")
        val thrown = assertThrows(CancellationException::class.java) {
            runTest {
                fetchTrackerDetailsOrNull<String> { throw cancellation }
            }
        }
        assertSame(cancellation, thrown)
    }
}
