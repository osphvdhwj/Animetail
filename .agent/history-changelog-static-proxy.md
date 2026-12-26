# History Unreleased claim static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/anime/AnimeHistoryViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/manga/MangaHistoryViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/anime/AnimeHistoryTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/manga/MangaHistoryTab.kt`
- `app/src/main/java/eu/kanade/presentation/history/anime/AnimeHistoryScreen.kt`
- `app/src/main/java/eu/kanade/presentation/history/manga/MangaHistoryScreen.kt`
- `app/src/main/java/eu/kanade/presentation/history/components/HistoryMediaCard.kt`
- `data/src/main/sqldelight/view/historyView.sq`
- `data/src/main/sqldelightanime/view/animehistoryView.sq`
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

Static proxy result: 29/29 assertions passed (17 repository/ViewModel/schema assertions plus 12 query/UI assertions).

## Changelog assessment
The inspected ViewModels, repositories, interactors, and table SQL support the 200-row pagination flow, persisted retention values, soft-delete/restore data model, usage-stat retrieval, and Day/Week/Month grouping. Both tabs pass callbacks for grouping, cleanup, recently-deleted restoration, and load-more. No directly contradicted History behavior claim was established in the inspected scope.

## Limitations and open coverage
The generated view queries confirmed search predicates are evaluated in WHERE before LIMIT/OFFSET and recently-deleted queries require deleted_at > 0. The paged Anime and Manga queries initially omitted source-ID matching although the UI supports source-ID search; both queries were fixed by adding their source casts to the paged WHERE clauses. The UI confirms cleanup only after an explicit AlertDialog, defaults row taps to details, preserves a Resume action in the row sheet, and labels Anime runtime as estimated and Manga duration as recorded reading time. Static post-fix assertions: 12/12 passed. SQLDelight/JUnit/database execution remains unavailable; item 175 tracks a focused regression test, and item 168 tracks broader DB tests. No Gradle/JUnit/Compose/device checks were run; this is static source evidence only.
