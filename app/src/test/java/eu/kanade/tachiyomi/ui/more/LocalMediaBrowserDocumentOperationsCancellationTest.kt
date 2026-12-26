package eu.kanade.tachiyomi.ui.more

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalMediaBrowserDocumentOperationsCancellationTest {

    @Test
    fun `approved batch finishes after caller cancellation to avoid partial destructive operations`() = runTest {
        val completed = mutableListOf<Int>()
        val job = launch {
            runApprovedDocumentOperation {
                repeat(3) { index ->
                    delay(10)
                    completed += index
                }
            }
        }

        runCurrent()
        job.cancel()
        advanceUntilIdle()
        job.join()

        assertEquals(listOf(0, 1, 2), completed)
    }
}
