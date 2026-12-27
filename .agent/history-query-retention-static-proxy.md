# History pagination, cleanup retention, and restoration static proxy

## Inspected
- `data/src/main/sqldelight/view/historyView.sq`
- `data/src/main/sqldelightanime/view/animehistoryView.sq`
- `data/src/main/sqldelight/data/history.sq`
- `data/src/main/sqldelightanime/dataanime/animehistory.sq`
- `data/src/main/java/tachiyomi/data/history/manga/MangaHistoryRepositoryImpl.kt`
- `data/src/main/java/tachiyomi/data/history/anime/AnimeHistoryRepositoryImpl.kt`
- `domain/src/main/java/tachiyomi/domain/history/manga/repository/MangaHistoryRepository.kt`
- `domain/src/main/java/tachiyomi/domain/history/anime/repository/AnimeHistoryRepository.kt`
- `domain/src/main/java/tachiyomi/domain/history/manga/interactor/CleanupMangaHistory.kt`
- `domain/src/main/java/tachiyomi/domain/history/anime/interactor/CleanupAnimeHistory.kt`
- `domain/src/main/java/tachiyomi/domain/history/interactor/HistoryRetentionPolicy.kt`
- `data/src/test/java/tachiyomi/data/HistoryQueryRegressionTest.kt`
- `data/src/test/java/tachiyomi/data/HistoryRestoreQueryTest.kt`
- `domain/src/test/java/tachiyomi/domain/history/HistoryRetentionPolicyTest.kt`

## Findings and corrections
1. Manga and Anime paged History queries apply positive-read/seen and latest-entry filters plus title/name/number/source search predicates before LIMIT/OFFSET. Replaced bare-column GROUP BY/MAX subqueries with correlated NOT EXISTS selection: highest positive timestamp wins, then highest chapter/episode ID. The outer view joins both entity ID and selected row ID, so equal timestamps cannot select an arbitrary row.
2. Recently deleted lists already filtered on deleted_at and were capped at 100, but equal deletion timestamps lacked a stable order. Added descending history row ID tie-breakers for Manga and Anime.
3. SQL already contained `purgeDeletedHistoryBefore` queries, but cleanup interactors and repository contracts never called them. Added Manga/Anime repository methods and wired both cleanup interactors to purge deleted rows older than the selected retention cutoff, alongside old active read/watch history.
4. Extracted `historyRetentionCutoff`; only the supported 30/60/90-day options produce a cutoff. Added exact cutoff and invalid-value tests.
5. Existing `HistoryRestoreQueryTest` verifies reset snapshots the original read/seen timestamp, restore clears deletion metadata, and restore does not add read duration again. Restore SQL updates only the history tables; it does not update Manga/Anime library or download tables.
6. Added `HistoryQueryRegressionTest`, using a recording SQLDelight driver to capture generated SQL and assert pagination/filter/search/sort shape, recently-deleted ordering/cap, and active/deleted cleanup predicates.
7. CHANGELOG.md records stable ordering and deleted-history retention behavior.

## Static verification
21/21 source assertions passed:
- Manga/Anime pagination filters and search precede LIMIT/OFFSET.
- Both latest-per-entity subqueries use deterministic timestamp/ID comparison and join on the selected row ID.
- Query regression tests insert tied timestamps with history row IDs intentionally opposite to chapter/episode IDs and assert the highest entity row ID wins.
- Both paged queries retain stable top-level ID tie-breakers.
- Recently deleted queries filter deleted_at, sort deterministically, and cap at 100.
- Active cleanup targets positive read/seen timestamps; deleted cleanup targets deleted_at.
- 30/60/90-day retention cutoff is shared by both cleanup interactors.
- Repository interfaces/implementations and cleanup interactors call the deleted-history purge.
- Query regression test source captures generated SQL.
- Existing restore regression tests verify deletion metadata clearing and timestamp preservation.
- Restore SQL does not mutate library/download tables.
- Changelog entry exists.

## Build/test compatibility checks
14/14 source assertions passed for SQLDelight 2.4.1, the SQLite 3.38 dialect, bundled SQLite 2.7.1, the test sqliteDriver dependency, both generated-schema test entry points, restore/retention test coverage, and fixture columns against the Manga/Chapter/Anime/Episode table definitions. The new correlated NOT EXISTS/ORDER BY logic uses SQLite features available well before the configured 3.38 dialect.

## Limitations
JUnit/Gradle and generated SQLDelight compilation were not run. The new query tests capture SQLDelight-generated SQL through a fake SqlDriver and execute tie fixtures through JdbcSqliteDriver when run, but this session only executed standalone SQLite fragments, not the repository test suite or Android database runtime. A separate gap remains: the view-level GROUP BY/MAX subqueries select a non-aggregated chapter/episode ID when timestamps tie, which SQLite may choose arbitrarily; backlog item 200 tracks deterministic latest-row selection.

## SQLite tie-selection proxy
Executed the correlated selection logic against in-memory SQLite for both schemas with two equal-timestamp rows and inverse history-row/entity IDs. Manga selected chapter ID 20; Anime selected episode ID 20. This validates SQLite syntax and the tie-break result for the query fragment, but is not a Gradle/SQLDelight-generated-query run.
