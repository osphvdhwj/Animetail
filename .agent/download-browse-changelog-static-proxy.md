# Downloads and Browse/Sources changelog static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadsTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/anime/AnimeDownloadQueueScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/manga/MangaDownloadQueueScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/anime/AnimeDownloadQueueViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/manga/MangaDownloadQueueViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadManager.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadManager.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadNotifier.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadNotifier.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadQueueSettingsDialog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/browse/anime/source/AnimeSourcesViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/browse/manga/source/MangaSourcesViewModel.kt`
- `app/src/main/java/eu/kanade/presentation/browse/anime/AnimeSourcesScreen.kt`
- `app/src/main/java/eu/kanade/presentation/browse/manga/MangaSourcesScreen.kt`
- `app/src/main/java/eu/kanade/domain/source/service/SourcePreferences.kt`

## Verified assertions
1. Downloads tab has separate Anime/Manga pages and per-tab queue counts.
2. Downloads FAB toggles Anime pause/start.
3. Downloads FAB toggles Manga pause/start.
4. Anime queue exposes retry and retry-with-another-video callbacks.
5. Manga queue screen does not expose a retry callback.
6. Anime retry delegates to AnimeDownloadManager.retryDownloads.
7. Anime manager retries failed items and starts the queue.
8. Manga queue ViewModel and manager expose no retry method.
9. Anime and Manga notifiers both gate posting on downloadNotificationsEnabled.
10. Queue settings persist retry count, notification visibility, and sort selection.
11. Anime and Manga source screens search source name, language code, and localized language.
12. Both source screens compute section counts after filtering and omit collapsed rows.
13. Both source ViewModels observe sort and collapsed-section preferences.
14. SourcePreferences persists NAME-default sort and collapsed-section string set.
15. Both source ViewModels implement NAME, LANGUAGE, and PINNED_FIRST sorting.

Static proxy result: 15/15 assertions passed.

## Changelog correction
The prior Unreleased wording grouped "retry execution" under the general Download queue claim, but retry/retry-with-another-video actions are exposed only by the Anime queue. Manga queue screen and ViewModel do not expose a retry action or API. CHANGELOG.md now explicitly scopes retry actions to Anime while retaining the Anime/Manga queue-wide pause/resume, notification gating, persistent sorting, and confirmed clear claims.

## Limitations
No Gradle/JUnit/Compose/device checks were run. Existing backlog items 170 and 171 track Browse/Sources tests and remaining per-item download controls. This is source-level evidence only.
