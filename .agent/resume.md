# Resume checkpoint

Active item: - [ ] 205. Run DownloadPausePolicyTest, AnimeDownloadProgressTest, AnimeDownloadStoreObjectTest, and MangaDownloadStoreObjectTest; verify one-item pause cancels only that transfer while same-source/other-source downloads continue, all-paused worker suspension, resume, global pause interaction, and pause-state restoration after app restart on device.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicy.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/anime/model/AnimeDownload.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/manga/model/MangaDownload.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloader.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloader.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadManager.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadManager.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadStore.kt
- app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadStore.kt
- app/src/test/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicyTest.kt
- app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadProgressTest.kt
- app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadStoreObjectTest.kt
- app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadStoreObjectTest.kt
- .agent/download-item-pause-static-proxy.md

Last passing checks:
- Item 192: MigrationUtils helper/callsites and HorizontalSwipeGestureMigration statically audited; collision, identity mapping, malformed string-set handling and preservation of unrelated volume/brightness preferences covered by source tests. Static proxy 21/21; evidence .agent/preference-migration-static-proxy.md. No BRIGHTNESS→VOLUME migration exists among 53 migration files; item 222 tracks provenance clarification. JUnit not run.
- Item 193: delayed Anime/Manga tracking queue parser, stores, WorkManager consumers, migration and TrackEpisode/TrackChapter call paths audited. Migration and store writes now reject negative/non-finite positions; malformed neighbors remain isolated. Static proxy 25/25; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit/WorkManager runtime not run.
- Item 194: grouped Anime/Manga notification post/dismiss paths and summary cleanup logic re-audited. Static proxy 11/11; evidence .agent/grouped-notification-auto-cancel-static-proxy.md. JUnit/Android system-server timing not run.
- Item 195: hold-for-2× pointer/accessibility lifecycle, speed capture/restore, preference wiring and speed lock re-audited; duplicate starts cannot replace the original restore speed. Static proxy 19/19; evidence .agent/hold-for-2x-static-proxy.md. JUnit/Compose/device tests not run.
- Item 197: TrackerLibraryCoordinator, Worker, LocalTrackingStore, adapters, sync eligibility, conflict policy, AtomicFile source and tests re-audited. Static proxy 22/22; evidence .agent/tracker-offline-sync-static-proxy.md. Gaps 230-232 added; Gradle/WorkManager/provider/AtomicFile runtime not run.
- Item 198: Network Stream encrypted storage/fallback, password lifecycle, URI/host/path validation, FTP command argument validation, and diagnostic redaction re-audited. Static proxy 27/27; evidence .agent/network-stream-security-static-proxy.md. JUnit/AndroidKeyStore/live-server tests not run.
- Item 200: latest-per-Manga/Anime SQL views now choose the highest entity ID when timestamps tie; tests cover tie rows and generated SQL assertions. Static proxy 21/21; evidence .agent/history-query-retention-static-proxy.md. Standalone SQLite tie-selection proxy passed both schemas; JUnit/SQLDelight generation not run.
- Item 201: SQLDelight query/test source, schema fixture columns, restore/retention tests, and configured dialect/dependencies verified. Static proxy 14/14; standalone SQLite tie-selection proxy passed both schemas. Gradle/JUnit/generated SQLDelight verification not run; runtime item 236.
- Item 202: Anime4K catalog/manager/assets re-audited; 22 required GLSL assets present and non-empty, 23 total including one unused upstream asset, no unresolved includes, license present. Static proxy 27/27; evidence .agent/anime4k-catalog-static-proxy.md. MPV property-read failure now returns false. Gradle/JUnit/GLSL compiler/GPU runtime not run; manager tests item 214 and device render item 237.
- Item 204: SourcePreferences defaults/flows, shared policy, Anime/Manga screens, search, and media-scoped collapse keys re-audited; Last Used/Pinned isolation regression test added. Static proxy 19/19; evidence .agent/browse-source-policy-static-proxy.md. PreferenceStore restart/Compose tests not run; runtime item 238.
- Item 221: thumbnail playback ABA race fixed with a unique token per setCurrentVideo selection; seek fetches, metadata preloads, cache writes, and UI bitmap publication all use the captured token. Static proxy 29/29; evidence .agent/thumbnail-playback-aba-static-proxy.md. JUnit/device tests not run.
- Items 173, 175, 178, 180, 181, 184, 185, 187, 189, 191, 206, 210, 211, 213 remain as previously checkpointed.
- Latest audit .agent/audit-fc983b89402f73e9f73b8cccfffed5621b0ee40d.md is stale after subsequent code commits; re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch DownloadPausePolicy, Anime/Manga download models, both downloaders/managers/stores, queue ViewModels/screens, DownloadQueueList, focused policy/progress/store tests, and the static proxy. Trace pause state persistence, worker selection, per-item cancellation, all-paused suspension, resume, global pause interaction, and queue order preservation. Run source assertions; keep transfer cancellation, service lifecycle, and restart/device verification separately tracked.
