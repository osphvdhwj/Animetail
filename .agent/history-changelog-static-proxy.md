# History Unreleased claim static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/anime/AnimeHistoryViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/manga/MangaHistoryViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/anime/AnimeHistoryTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/manga/MangaHistoryTab.kt`
- `data/src/main/sqldelight/data/history.sq`
- `data/src/main/sqldelightanime/dataanime/animehistory.sq`
- `data/src/main/java/tachiyomi/data/history/manga/MangaHistoryRepositoryImpl.kt`
- `data/src/main/java/tachiyomi/data/history/anime/AnimeHistoryRepositoryImpl.kt`
- `domain/src/main/java/tachiyomi/domain/history/manga/interactor/GetMangaHistory.kt`
- `domain/src/main/java/tachiyomi/domain/history/anime/interactor/GetAnimeHistory.kt`
- `domain/src/main/java/tachiyomi/domain/history/manga/interactor/CleanupMangaHistory.kt`
- `domain/src/main/java/tachiyomi/domain/history/anime/interactor/CleanupAnimeHistory.kt`

## Verified assertions
1. Anime history page size is 200.
2. Manga history page size is 200.
3. Anime ViewModel invokes paged subscription and page fetch with query, limit, and offset.
4. Manga ViewModel invokes paged subscription and page fetch with query, limit, and offset.
5. Anime cleanup accepts only 30/60/90-day retention.
6. Manga cleanup accepts only 30/60/90-day retention.
7. Anime ViewModel runs configured cleanup at initialization and when a non-zero preference is set.
8. Manga ViewModel runs configured cleanup at initialization and when a non-zero preference is set.
9. Anime ViewModel subscribes to recently deleted rows and restores a selected row through the restore interactor.
10. Manga ViewModel subscribes to recently deleted rows and restores a selected row through the restore interactor.
11. Anime ViewModel requests weekly and monthly usage aggregates.
12. Manga ViewModel requests weekly and monthly usage aggregates.
13. Anime grouping maps Day/Week/Month modes to daily, week-start, and month-start date keys.
14. Manga grouping maps Day/Week/Month modes to daily, week-start, and month-start date keys.
15. Manga SQL schema stores deleted timestamps, deleted read timestamp, aggregate usage query, and restore update.
16. Anime SQL schema stores deleted timestamps, deleted seen timestamp, aggregate usage query, and restore update.
17. Both repositories delegate pagination to their generated history-view query objects with search, sort, limit, and offset.

Static proxy result: 17/17 assertions passed.

## Changelog assessment
The inspected ViewModels, repositories, interactors, and table SQL support the 200-row pagination flow, persisted retention values, soft-delete/restore data model, usage-stat retrieval, and Day/Week/Month grouping. Both tabs pass callbacks for grouping, cleanup, recently-deleted restoration, and load-more. No directly contradicted History behavior claim was established in the inspected scope.

## Limitations and open coverage
The generated history-view SQL query definitions were not located in the inspected table SQL files, so search-before-pagination semantics and the actual recently-deleted result predicate are not independently verified at SQL level. Presentation screen implementations were not located/read, so explicit cleanup confirmation, visible row-tap default/Resume action behavior, and exact weekly/monthly insight labels remain unverified. The existing backlog item for History database regression tests remains open. No Gradle/JUnit/Compose/device checks were run; this is static source evidence only.
