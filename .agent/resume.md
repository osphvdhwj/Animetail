# Resume checkpoint

Active item: - [ ] 202. Run Anime4KShaderCatalogTest and verify manager initialization plus apply/OFF/unmanaged-shader preservation on a supported MPV renderer. Confirm all 22 GLSL assets compile and render on device.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalogTest.kt
- app/src/main/assets/shaders/anime4k/
- .agent/anime4k-catalog-static-proxy.md

Last passing checks:
- Item 192: MigrationUtils helper/callsites and HorizontalSwipeGestureMigration statically audited; collision, identity mapping, malformed string-set handling and preservation of unrelated volume/brightness preferences covered by source tests. Static proxy 21/21; evidence .agent/preference-migration-static-proxy.md. No BRIGHTNESS→VOLUME migration exists among 53 migration files; item 222 tracks provenance clarification. JUnit not run.
- Item 193: delayed Anime/Manga tracking queue parser, stores, WorkManager consumers, migration and TrackEpisode/TrackChapter call paths audited. Migration and store writes now reject negative/non-finite positions; malformed neighbors remain isolated. Static proxy 25/25; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit/WorkManager runtime not run.
- Item 194: grouped Anime/Manga notification post/dismiss paths and summary cleanup logic re-audited. Static proxy 11/11; evidence .agent/grouped-notification-auto-cancel-static-proxy.md. JUnit/Android system-server timing not run.
- Item 195: hold-for-2× pointer/accessibility lifecycle, speed capture/restore, preference wiring and speed lock re-audited; duplicate starts cannot replace the original restore speed. Static proxy 19/19; evidence .agent/hold-for-2x-static-proxy.md. JUnit/Compose/device tests not run.
- Item 197: TrackerLibraryCoordinator, Worker, LocalTrackingStore, adapters, sync eligibility, conflict policy, AtomicFile source and tests re-audited. Static proxy 22/22; evidence .agent/tracker-offline-sync-static-proxy.md. Gaps 230-232 added; Gradle/WorkManager/provider/AtomicFile runtime not run.
- Item 198: Network Stream encrypted storage/fallback, password lifecycle, URI/host/path validation, FTP command argument validation, and diagnostic redaction re-audited. Static proxy 27/27; evidence .agent/network-stream-security-static-proxy.md. JUnit/AndroidKeyStore/live-server tests not run.
- Item 200: latest-per-Manga/Anime SQL views now choose the highest entity ID when timestamps tie; tests cover tie rows and generated SQL assertions. Static proxy 21/21; evidence .agent/history-query-retention-static-proxy.md. Standalone SQLite tie-selection proxy passed both schemas; JUnit/SQLDelight generation not run.
- Item 201: SQLDelight query/test source, schema fixture columns, restore/retention tests, and configured dialect/dependencies verified. Static proxy 14/14; standalone SQLite tie-selection proxy passed both schemas. Gradle/JUnit/generated SQLDelight verification not run; runtime item 236.
- Item 221: thumbnail playback ABA race fixed with a unique token per setCurrentVideo selection; seek fetches, metadata preloads, cache writes, and UI bitmap publication all use the captured token. Static proxy 29/29; evidence .agent/thumbnail-playback-aba-static-proxy.md. JUnit/device tests not run.
- Items 173, 175, 178, 180, 181, 184, 185, 187, 189, 191, 206, 210, 211, 213 remain as previously checkpointed.
- Latest audit .agent/audit-fc983b89402f73e9f73b8cccfffed5621b0ee40d.md is stale after subsequent code commits; re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch Anime4KShaderCatalog, Anime4KShaderManager, Anime4KShaderCatalogTest, the complete anime4k asset tree, and the static proxy. Re-check catalog/asset completeness, preset dependency order, path normalization, initialization copy/overwrite behavior, unmanaged shader preservation, and OFF semantics. Run source assertions; keep GLSL compiler and MPV/GPU rendering verification separately tracked.
