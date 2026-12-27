package mihon.data.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DatabaseRepositoryImplTest {

    @Test
    fun `migration state stays active until driver open completes and repeated opens are idempotent`() = runBlocking {
        val driver = mockk<SqlDriver>()
        val queryStarted = CountDownLatch(1)
        val releaseQuery = CountDownLatch(1)

        every {
            driver.executeQuery<Unit>(null, "SELECT 1", any(), 0)
        } answers {
            queryStarted.countDown()
            check(releaseQuery.await(5, TimeUnit.SECONDS))
            QueryResult.Value(Unit)
        }

        val repository = DatabaseRepositoryImpl(lazyOf(driver))
        val open = async(Dispatchers.IO) { repository.awaitOpen() }

        assertTrue(queryStarted.await(5, TimeUnit.SECONDS))
        assertTrue(repository.isMigrating.value)
        releaseQuery.countDown()
        open.await()
        repository.awaitOpen()

        assertFalse(repository.isMigrating.value)
        verify(exactly = 1) {
            driver.executeQuery<Unit>(null, "SELECT 1", any(), 0)
        }
    }

    @Test
    fun `failed driver open clears migration state and can be retried`() = runBlocking {
        val driver = mockk<SqlDriver>()
        every {
            driver.executeQuery<Unit>(null, "SELECT 1", any(), 0)
        } throws IllegalStateException("database open failed")

        val repository = DatabaseRepositoryImpl(lazyOf(driver))

        try {
            repository.awaitOpen()
            throw AssertionError("Expected driver open to fail")
        } catch (_: IllegalStateException) {
            // Expected.
        }

        assertFalse(repository.isMigrating.value)
        verify(exactly = 1) {
            driver.executeQuery<Unit>(null, "SELECT 1", any(), 0)
        }
    }
}
