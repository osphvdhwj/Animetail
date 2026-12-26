package tachiyomi.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.async.coroutines.await
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.mi.data.AnimeDatabase
import java.util.Date

class HistoryQueryRegressionTest {

    @Test
    fun `Manga pagination applies search and latest-per-manga filters before limit`() = runTest {
        val driver = RecordingSqlDriver()
        val database = Database(driver)
        val sql = captureQuery {
            database.historyViewQueries.historyPaged("needle", 0L, 50L, 100L) { historyId, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                historyId ?: -1L
            }.awaitAsList()
        }.normalizeSql()

        assertTrue(sql.indexOf(" where ") < sql.indexOf(" order by "))
        assertTrue(sql.indexOf(" order by ") < sql.indexOf(" limit "))
        assertTrue(sql.contains("historyview.readat > 0"))
        assertTrue(sql.contains("historyview.maxreadatchapterid = historyview.chapterid"))
        assertTrue(sql.contains("lower(historyview.title) like"))
        assertTrue(sql.contains("lower(chapter.remote_name) like"))
        assertTrue(sql.contains("cast(historyview.chapternumber as text) like"))
        assertTrue(sql.contains("cast(historyview.source as text) like"))
        assertTrue(sql.contains("case when ? = 1 then historyview.readat end asc"))
        assertTrue(sql.contains("case when ? != 1 then historyview.readat end desc"))
        assertTrue(sql.contains("historyview.id desc limit ? offset ?"))
    }

    @Test
    fun `Anime pagination applies search and latest-per-anime filters before limit`() = runTest {
        val driver = RecordingSqlDriver()
        val database = AnimeDatabase(driver)
        val sql = captureQuery {
            database.animehistoryViewQueries.animehistoryPaged("needle", 1L, 40L, 80L) { historyId, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                historyId ?: -1L
            }.awaitAsList()
        }.normalizeSql()

        assertTrue(sql.indexOf(" where ") < sql.indexOf(" order by "))
        assertTrue(sql.indexOf(" order by ") < sql.indexOf(" limit "))
        assertTrue(sql.contains("animehistoryview.seenat > 0"))
        assertTrue(sql.contains("animehistoryview.maxseenatepisodeid = animehistoryview.episodeid"))
        assertTrue(sql.contains("lower(animehistoryview.title) like"))
        assertTrue(sql.contains("lower(episodes.name) like"))
        assertTrue(sql.contains("cast(animehistoryview.episodenumber as text) like"))
        assertTrue(sql.contains("cast(animehistoryview.source as text) like"))
        assertTrue(sql.contains("case when ? = 1 then animehistoryview.seenat end asc"))
        assertTrue(sql.contains("case when ? != 1 then animehistoryview.seenat end desc"))
        assertTrue(sql.contains("animehistoryview.id desc limit ? offset ?"))
    }

    @Test
    fun `recently deleted queries order deterministically and retain a bounded undo list`() = runTest {
        val mangaDriver = RecordingSqlDriver()
        val mangaDatabase = Database(mangaDriver)
        val mangaSql = captureQuery {
            mangaDatabase.historyViewQueries.recentlyDeletedHistory { historyId, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                historyId ?: -1L
            }.awaitAsList()
        }.normalizeSql()

        val animeDriver = RecordingSqlDriver()
        val animeDatabase = AnimeDatabase(animeDriver)
        val animeSql = captureQuery {
            animeDatabase.animehistoryViewQueries.recentlyDeletedAnimeHistory { historyId, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                historyId ?: -1L
            }.awaitAsList()
        }.normalizeSql()

        assertTrue(mangaSql.contains("where history.deleted_at > 0"))
        assertTrue(mangaSql.contains("order by history.deleted_at desc, history.id desc limit 100"))
        assertTrue(mangaSql.contains("history.deleted_read_at"))
        assertTrue(animeSql.contains("where animehistory.deleted_at > 0"))
        assertTrue(animeSql.contains("order by animehistory.deleted_at desc, animehistory._id desc limit 100"))
        assertTrue(animeSql.contains("animehistory.deleted_last_seen"))
    }

    @Test
    fun `Manga cleanup removes only old active reads and purges expired deleted rows`() = runTest {
        val driver = RecordingSqlDriver()
        val database = Database(driver)
        val cutoff = Date(1_000L)

        database.historyQueries.removeHistoryBefore(cutoff).await()
        database.historyQueries.purgeDeletedHistoryBefore(cutoff).await()

        val activeCleanup = driver.statements[0].normalizeSql()
        val deletedCleanup = driver.statements[1].normalizeSql()
        assertTrue(activeCleanup.contains("where read_at > 0 and read_at < ?"))
        assertTrue(!activeCleanup.contains("deleted_at"))
        assertTrue(deletedCleanup.contains("where deleted_at > 0 and deleted_at < ?"))
    }

    @Test
    fun `Anime cleanup removes only old active watches and purges expired deleted rows`() = runTest {
        val driver = RecordingSqlDriver()
        val database = AnimeDatabase(driver)
        val cutoff = Date(1_000L)

        database.animehistoryQueries.removeHistoryBefore(cutoff).await()
        database.animehistoryQueries.purgeDeletedHistoryBefore(cutoff).await()

        val activeCleanup = driver.statements[0].normalizeSql()
        val deletedCleanup = driver.statements[1].normalizeSql()
        assertTrue(activeCleanup.contains("where last_seen > 0 and last_seen < ?"))
        assertTrue(!activeCleanup.contains("deleted_at"))
        assertTrue(deletedCleanup.contains("where deleted_at > 0 and deleted_at < ?"))
    }

    private suspend fun captureQuery(block: suspend () -> Unit): String {
        try {
            block()
        } catch (error: QueryCapturedException) {
            return error.sql
        }
        error("Expected generated query to reach the recording driver")
    }

    private fun String.normalizeSql(): String = replace(Regex("\\s+"), " ").lowercase()

    private class QueryCapturedException(val sql: String) : RuntimeException()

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
        ): QueryResult<R> = QueryResult.AsyncValue {
            throw QueryCapturedException(sql)
        }

        override fun newTransaction(): QueryResult<Transacter.Transaction> =
            throw UnsupportedOperationException()

        override fun currentTransaction(): Transacter.Transaction? = null

        override fun addListener(vararg queryKeys: String, listener: Query.Listener) = Unit

        override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = Unit

        override fun notifyListeners(vararg queryKeys: String) = Unit

        override fun close() = Unit
    }
}
