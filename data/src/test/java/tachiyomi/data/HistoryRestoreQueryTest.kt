package tachiyomi.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.async.coroutines.await
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.data.history.manga.MangaHistoryRepositoryImpl
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.mi.data.AnimeDatabase
import java.util.Date

class HistoryRestoreQueryTest {

    @Test
    fun `Manga restore restores timestamp without adding read duration again`() = runTest {
        val driver = RecordingSqlDriver()
        val database = Database(driver)

        database.historyQueries.resetHistoryById(Date(500L), 7L).await()
        database.historyQueries.restoreHistory(Date(100L), 7L).await()

        driver.statements[0].replace(Regex("\\s+"), " ").also {
            assertTrue(it.contains("deleted_read_at = read_at"))
            assertTrue(it.contains("read_at = 0"))
            assertTrue(it.contains("deleted_at IS NULL"))
        }
        driver.statements[1].replace(Regex("\\s+"), " ").also {
            assertTrue(it.contains("SET read_at = ?"))
            assertTrue(it.contains("deleted_at = NULL"))
            assertTrue(it.contains("deleted_read_at = NULL"))
            assertTrue(!it.contains("read_duration ="))
        }
    }

    @Test
    fun `Anime restore restores timestamp and clears deletion metadata`() = runTest {
        val driver = RecordingSqlDriver()
        val database = AnimeDatabase(driver)

        database.animehistoryQueries.resetAnimeHistoryById(Date(500L), 7L).await()
        database.animehistoryQueries.restoreAnimeHistory(Date(100L), 7L).await()

        driver.statements[0].replace(Regex("\\s+"), " ").also {
            assertTrue(it.contains("deleted_last_seen = last_seen"))
            assertTrue(it.contains("last_seen = 0"))
            assertTrue(it.contains("deleted_at IS NULL"))
        }
        driver.statements[1].replace(Regex("\\s+"), " ").also {
            assertTrue(it.contains("SET last_seen = ?"))
            assertTrue(it.contains("deleted_at = NULL"))
            assertTrue(it.contains("deleted_last_seen = NULL"))
        }
    }

    @Test
    fun `Manga bulk restore snapshot preserves timestamps and leaves deleted rows untouched`() = runTest {
        val driver = RecordingSqlDriver()
        val database = Database(driver)

        database.historyQueries.resetHistoryByMangaId(Date(500L), 9L).await()

        driver.statements.single().replace(Regex("\\s+"), " ").also {
            assertTrue(it.contains("deleted_read_at = read_at"))
            assertTrue(it.contains("read_at = 0"))
            assertTrue(it.contains("AND deleted_at IS NULL"))
        }
    }

    @Test
    fun `Anime bulk restore snapshot preserves timestamps and leaves deleted rows untouched`() = runTest {
        val driver = RecordingSqlDriver()
        val database = AnimeDatabase(driver)

        database.animehistoryQueries.resetHistoryByAnimeId(Date(500L), 9L).await()

        driver.statements.single().replace(Regex("\\s+"), " ").also {
            assertTrue(it.contains("deleted_last_seen = last_seen"))
            assertTrue(it.contains("last_seen = 0"))
            assertTrue(it.contains("AND deleted_at IS NULL"))
        }
    }

    @Test
    fun `Manga history repository awaits every mutation query`() = runTest {
        val driver = RecordingSqlDriver()
        val repository = MangaHistoryRepositoryImpl(Database(driver))

        repository.resetMangaHistory(7L)
        repository.restoreMangaHistory(7L, Date(100L))
        repository.resetHistoryByMangaId(9L)
        assertTrue(repository.deleteAllMangaHistory())
        repository.deleteMangaHistoryBefore(Date(200L))
        repository.purgeDeletedMangaHistoryBefore(Date(300L))
        repository.upsertMangaHistory(MangaHistoryUpdate(8L, Date(400L), 5L))

        assertEquals(7, driver.statements.size)
    }

    private class RecordingSqlDriver : SqlDriver {
        val statements = mutableListOf<String>()

        override fun execute(
            identifier: Int?,
            sql: String,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<Long> = QueryResult.AsyncValue {
            statements += sql
            1L
        }

        override fun <R> executeQuery(
            identifier: Int?,
            sql: String,
            mapper: (SqlCursor) -> QueryResult<R>,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<R> = throw UnsupportedOperationException()

        override fun newTransaction(): QueryResult<Transacter.Transaction> =
            throw UnsupportedOperationException()

        override fun currentTransaction(): Transacter.Transaction? = null

        override fun addListener(vararg queryKeys: String, listener: Query.Listener) = Unit

        override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = Unit

        override fun notifyListeners(vararg queryKeys: String) = Unit

        override fun close() = Unit
    }
}
