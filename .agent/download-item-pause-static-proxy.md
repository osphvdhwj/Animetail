# Per-item Anime/Manga download pause and resume static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/model/AnimeDownload.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/model/MangaDownload.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloader.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloader.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadManager.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadManager.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadStore.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadStore.kt`
- Both Anime/Manga queue ViewModels and screens
- `app/src/main/java/eu/kanade/presentation/download/DownloadQueueList.kt`
- `i18n-tail/src/commonMain/moko-resources/base/strings.xml`
- `i18n-aniyomi/src/commonMain/moko-resources/base/strings.xml`
- Pause policy, Anime progress, and both store serialization tests

## Finding and correction
The previous per-item menu implementation used the ERROR status as a pause marker. That conflated an explicit pause with a failed download and could not reliably distinguish/resume one item while unrelated items continued.

Implemented a separate reactive, persisted `isPaused` flag on AnimeDownload and MangaDownload:
1. Anime and Manga worker selection excludes paused items. Anime selection is refreshed through its existing retry revision; Manga selection uses a dedicated revision for both active-source and per-source queue selection.
2. Manga's active in-flight child job watches the item's paused flow, cancels only that transfer, and returns the item to QUEUE without stopping unrelated source workers. If all remaining runnable Manga items are paused, the downloader is globally suspended; resuming an item restarts the worker.
3. Anime pause refreshes the active selection and stops the worker when no runnable item remains. Resume restores QUEUE status even if stopping the worker changed the status to ERROR.
4. Pause/resume state is serialized by both queue stores. The new JSON field defaults to false, so legacy persisted queue entries remain compatible. Queue order is preserved when writing pause changes.
5. The shared overflow menu now exposes Pause or Resume only when valid for the row. Both Anime and Manga screens wire the callbacks. Manga rows also render their per-item paused state.
6. Added localized `download_action_pause` / `download_action_resume` strings and reused existing status labels.
7. Added `DownloadPausePolicyTest`, extended `AnimeDownloadProgressTest`, and added Anime/Manga store DTO round-trip and legacy-default tests. CHANGELOG.md records the behavior.

## Static verification
28/28 source assertions passed on re-audit, plus the previously recorded persistence/resource assertions:
- Reactive paused state exists on both models.
- Anime/Manga start and worker selection exclude paused items.
- Anime selection refresh, stop-when-no-runnable, and resume status restoration are present.
- Manga selection revision, per-item cancellation watcher, and queue status restoration are present.
- Both managers and ViewModels expose pause/resume.
- Queue overflow menu and both screens wire the actions.
- Completed/failed rows cannot be paused; only explicitly paused rows offer Resume.
- Manga row status reflects paused/downloading/unfinished/finished.
- Both stores serialize/restore `isPaused`; missing legacy JSON fields default to false.
- Queue order is rewritten in current order after pause/resume.
- Action/status resource keys exist.
- Policy, Anime UI-state, and store compatibility test sources are present.

## Limitations
Gradle/JUnit, real network-transfer cancellation, service lifecycle, and app-restart/device verification were not run. Static source checks and test-source additions do not establish runtime correctness.

## Re-audit corrections
- Manga failure/pause race: the source completion callback previously reset ERROR to QUEUE whenever `isPaused` was true and the job ended with cancellation. A real failure can call `stop()` and cancel the parent worker, so cancellation cause alone was insufficient. `shouldRestorePausedDownloadToQueue` now also requires `!isFailed`; tests cover a failed cancellation.
- Anime pause semantics: pausing the last runnable item and global pause previously called `stop()`, which marked active items ERROR. Added `pauseAll()` to cancel the worker, restore active rows to QUEUE, notify, and stop the service; both pause entry points use it.
- Anime failed-row menu: a failed paused item could expose both Resume and Retry, and `resumeDownload` could mutate a failed item. Resume policy and downloader now reject the explicit failure state; restored ERROR rows also cannot be paused again when failure details are absent.
- Re-audit static source assertions: 28/28. No Gradle/JUnit, actual transfer cancellation, service lifecycle, or app-restart device test was run.


## Completed-item resume race follow-up (item 243)
A paused download can finish just before cancellation is observed, leaving its in-memory `isPaused` flag true while its status has become DOWNLOADED. The prior resume policy checked only paused/failed, so the queue menu could expose Resume for a completed item; Manga's resume entry point then unconditionally changed its status back to QUEUE.

Fixed the policy to reject completed items, wired the completed state into both Anime and Manga menu eligibility, and added defensive DOWNLOADED guards to both downloader resume entry points. Added a regression assertion to `DownloadPausePolicyTest` and documented the behavior in CHANGELOG.md.

Static source proxy: 9/9 assertions passed:
- The shared policy rejects completed items.
- Both media menu callsites supply their DOWNLOADED state.
- Both downloader entry points reject completed items.
- The regression assertion is present.
- Both stores serialize and restore the per-item paused flag.
- CHANGELOG.md documents the user-visible behavior.

No Gradle/JUnit, real transfer cancellation, WorkManager, app-restart, or device tests were executed. Those remain runtime verification, not claimed as passing.
