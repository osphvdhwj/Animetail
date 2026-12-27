package tachiyomi.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.async.coroutines.await
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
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
        assertTrue(sql.contains("not exists ( select 1 from chapter as newer_chapter"))
        assertTrue(sql.contains("newer_history.read_at > history.read_at"))
        assertTrue(sql.contains("newer_history.read_at = history.read_at and newer_chapter.id > chapter.id"))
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
        assertTrue(sql.contains("not exists ( select 1 from episodes as newer_episode"))
        assertTrue(sql.contains("newer_history.last_seen > animehistory.last_seen"))
        assertTrue(sql.contains("newer_history.last_seen = animehistory.last_seen and newer_episode._id > episodes._id"))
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
    fun `Manga latest history selects the highest chapter ID when timestamps tie`() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            Database.Schema.create(driver).await()
            seedMangaTiedHistory(driver)

            val latestChapterIds = Database(driver).historyViewQueries.historyPaged(
                query = "",
                sortMode = 0L,
                limit = 10L,
                offset = 0L,
            ) { _, _, chapterId, _, _, _, _, _, _, _, _, _, _, _, _ ->
                chapterId ?: -1L
            }.awaitAsList()

            assertEquals(listOf(20L), latestChapterIds)
        } finally {
            driver.close()
        }
    }

    @Test
    fun `Anime latest history selects the highest episode ID when timestamps tie`() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            AnimeDatabase.Schema.create(driver).await()
            seedAnimeTiedHistory(driver)

            val latestEpisodeIds = AnimeDatabase(driver).animehistoryViewQueries.animehistoryPaged(
                query = "",
                sortMode = 0L,
                limit = 10L,
                offset = 0L,
            ) { _, _, episodeId, _, _, _, _, _, _, _, _, _, _, _, _ ->
                episodeId ?: -1L
            }.awaitAsList()

            assertEquals(listOf(20L), latestEpisodeIds)
        } finally {
            driver.close()
        }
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

    @Test
    fun `Manga source ID search finds a match after the first 200 rows`() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            Database.Schema.create(driver).await()
            seedMangaHistory(driver)

            val matchingIds = Database(driver).historyViewQueries.historyPaged(
                query = "999",
                sortMode = 0L,
                limit = 200L,
                offset = 0L,
            ) { historyId, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                historyId ?: -1L
            }.awaitAsList()

            assertEquals(listOf(205L), matchingIds)
        } finally {
            driver.close()
        }
    }

    @Test
    fun `Anime source ID search finds a match after the first 200 rows`() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            AnimeDatabase.Schema.create(driver).await()
            seedAnimeHistory(driver)

            val matchingIds = AnimeDatabase(driver).animehistoryViewQueries.animehistoryPaged(
                query = "999",
                sortMode = 0L,
                limit = 200L,
                offset = 0L,
            ) { historyId, _, _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                historyId ?: -1L
            }.awaitAsList()

            assertEquals(listOf(205L), matchingIds)
        } finally {
            driver.close()
        }
    }

    private suspend fun seedMangaTiedHistory(driver: SqlDriver) {
        driver.execute(
            null,
            """
            INSERT INTO manga(
                id, source_id, remote_url, remote_title, remote_status,
                remote_update_strategy, remote_memo, user_notes, user_reader_flags,
                user_chapter_flags, state_chapter_fetch_interval, state_cover_last_modified,
                state_initialized
            ) VALUES (1, 1, 'manga-1', 'Manga 1', 0, 0, x'7b7d', '', 0, 0, 0, 0, 0)
            """.trimIndent(),
            0,
            null,
        ).await()
        listOf(10L, 20L).forEach { chapterId ->
            driver.execute(
                null,
                """
                INSERT INTO chapter(
                    id, manga_id, remote_url, remote_name, remote_chapter_number,
                    remote_date_upload, remote_order, remote_memo, user_read, user_bookmark,
                    user_last_page_read, user_date_upload_override, state_date_fetch
                ) VALUES (
                    $chapterId, 1, 'chapter-$chapterId', 'Chapter $chapterId', 1,
                    0, 0, x'7b7d', 0, 0, 0, 0, 0
                )
                """.trimIndent(),
                0,
                null,
            ).await()
        }
        driver.execute(
            null,
            "INSERT INTO history(id, manga_id, chapter_id, read_at, read_duration) VALUES (200, 1, 10, 100, 0)",
            0,
            null,
        ).await()
        driver.execute(
            null,
            "INSERT INTO history(id, manga_id, chapter_id, read_at, read_duration) VALUES (100, 1, 20, 100, 0)",
            0,
            null,
        ).await()
    }

    private suspend fun seedAnimeTiedHistory(driver: SqlDriver) {
        driver.execute(
            null,
            """
            INSERT INTO animes(
                _id, source, url, title, status, favorite, initialized, viewer,
                episode_flags, cover_last_modified, date_added, update_strategy,
                calculate_interval, version, fetch_type, season_flags, season_number,
                season_source_order, background_last_modified, memo, notes,
                audio_language, original_language, auto_download
            ) VALUES (
                1, 1, 'anime-1', 'Anime 1', 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                1, 0, 0, 0, 0, x'7b7d', '', '', '', 0
            )
            """.trimIndent(),
            0,
            null,
        ).await()
        listOf(10L, 20L).forEach { episodeId ->
            driver.execute(
                null,
                """
                INSERT INTO episodes(
                    _id, anime_id, url, name, seen, bookmark, last_second_seen,
                    total_seconds, episode_number, source_order, date_fetch, date_upload,
                    fillermark, memo
                ) VALUES (
                    $episodeId, 1, 'episode-$episodeId', 'Episode $episodeId', 0, 0, 0,
                    0, 1, 1, 0, 0, 0, x'7b7d'
                )
                """.trimIndent(),
                0,
                null,
            ).await()
        }
        driver.execute(
            null,
            "INSERT INTO animehistory(_id, episode_id, last_seen) VALUES (200, 10, 100)",
            0,
            null,
        ).await()
        driver.execute(
            null,
            "INSERT INTO animehistory(_id, episode_id, last_seen) VALUES (100, 20, 100)",
            0,
            null,
        ).await()
    }

    private suspend fun seedMangaHistory(driver: SqlDriver) {
        repeat(205) { index ->
            val id = index + 1L
            val sourceId = if (id == 205L) 999L else 1_000L + index
            val readAt = if (id == 205L) 1L else 206L - id
            driver.execute(
                null,
                """
                INSERT INTO manga(
                    id, source_id, remote_url, remote_title, remote_status,
                    remote_update_strategy, remote_memo, user_notes, user_reader_flags,
                    user_chapter_flags, state_chapter_fetch_interval, state_cover_last_modified,
                    state_initialized
                ) VALUES (
                    $id, $sourceId, 'manga-$id', 'Manga $id', 0,
                    0, x'7b7d', '', 0, 0, 0, 0, 0
                )
                """.trimIndent(),
                0,
                null,
            ).await()
            driver.execute(
                null,
                """
                INSERT INTO chapter(
                    id, manga_id, remote_url, remote_name, remote_chapter_number,
                    remote_date_upload, remote_order, remote_memo, user_read, user_bookmark,
                    user_last_page_read, user_date_upload_override, state_date_fetch
                ) VALUES (
                    $id, $id, 'chapter-$id', 'Chapter $id', 1,
                    0, 0, x'7b7d', 0, 0, 0, 0, 0
                )
                """.trimIndent(),
                0,
                null,
            ).await()
            driver.execute(
                null,
                "INSERT INTO history(id, manga_id, chapter_id, read_at, read_duration) VALUES ($id, $id, $id, $readAt, 0)",
                0,
                null,
            ).await()
        }
    }

    private suspend fun seedAnimeHistory(driver: SqlDriver) {
        repeat(205) { index ->
            val id = index + 1L
            val sourceId = if (id == 205L) 999L else 1_000L + index
            val seenAt = if (id == 205L) 1L else 206L - id
            driver.execute(
                null,
                """
                INSERT INTO animes(
                    _id, source, url, title, status, favorite, initialized, viewer,
                    episode_flags, cover_last_modified, date_added, update_strategy,
                    calculate_interval, version, fetch_type, season_flags, season_number,
                    season_source_order, background_last_modified, memo, notes,
                    audio_language, original_language, auto_download
                ) VALUES (
                    $id, $sourceId, 'anime-$id', 'Anime $id', 0, 0, 0, 0,
                    0, 0, 0, 0, 0, 0, 1, 0, 0,
                    0, 0, x'7b7d', '', '', '', 0
                )
                """.trimIndent(),
                0,
                null,
            ).await()
            driver.execute(
                null,
                """
                INSERT INTO episodes(
                    _id, anime_id, url, name, seen, bookmark, last_second_seen,
                    total_seconds, episode_number, source_order, date_fetch, date_upload,
                    fillermark, memo
                ) VALUES (
                    $id, $id, 'episode-$id', 'Episode $id', 0, 0, 0,
                    0, 1, 1, 0, 0, 0, x'7b7d'
                )
                """.trimIndent(),
                0,
                null,
            ).await()
            driver.execute(
                null,
                "INSERT INTO animehistory(_id, episode_id, last_seen) VALUES ($id, $id, $seenAt)",
                0,
                null,
            ).await()
        }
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
