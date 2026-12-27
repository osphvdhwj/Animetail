# History source-ID pagination SQLite regression static proxy

## Inspected
- `data/src/main/sqldelight/view/historyView.sq`
- `data/src/main/sqldelightanime/view/animehistoryView.sq`
- `data/src/test/java/tachiyomi/data/HistoryQueryRegressionTest.kt`
- `data/src/test/java/tachiyomi/data/HistoryRestoreQueryTest.kt`
- `data/src/main/sqldelight/data/manga.sq`
- `data/src/main/sqldelight/data/chapter.sq`
- `data/src/main/sqldelight/data/history.sq`
- `data/src/main/sqldelight/view/historyStatsView.sq`
- `data/src/main/sqldelightanime/dataanime/animes.sq`
- `data/src/main/sqldelightanime/dataanime/episodes.sq`
- `data/src/main/sqldelightanime/dataanime/animehistory.sq`
- `data/src/main/sqldelightanime/view/animehistorystatsView.sq`
- `data/build.gradle.kts`
- `gradle/libs.versions.toml`

## Change
- Added SQLDelight's JVM `sqlite-driver` as a data-module test-only dependency, using the existing SQLDelight version-catalog version (2.4.1).
- Added in-memory SQLite tests that create the generated Manga/Anime schemas, insert 205 valid media/history rows, and make the only source-ID match the oldest row (row 205).
- Each test requests the first page with a 200-row limit and searches only for source ID `999`; the exact expected result is the target history ID, excluding every nonmatching source.
- The fixture seeds base manga/chapter/history and anime/episode/animehistory tables in FK-safe order and closes the JDBC driver in `finally`.
- Existing recording-driver tests remain for SQL predicate ordering, search fields, recently-deleted ordering, and cleanup boundaries.

## Static verification
11/11 assertions passed:
- Centralized SQLDelight JVM driver dependency is test-only.
- Both generated schemas are initialized using `JdbcSqliteDriver.IN_MEMORY`.
- Both fixtures contain 205 records, with source ID 999 placed on the oldest record.
- Both generated paged query APIs use a 200-row first page and assert the exact single matching ID.
- Both SQLDelight paged queries include the source-ID text predicate in WHERE before LIMIT/OFFSET.
- Both drivers are closed in `finally`; no overlong lines or TODO/FIXME markers were introduced in the test file.

## Limitations
Gradle/JUnit execution was unavailable through the GitHub connector. The new tests are real SQLite-backed test sources, but their compilation and execution are not claimed. Run `HistoryQueryRegressionTest` and the existing History tests when a Gradle runner is available.
