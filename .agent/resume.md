# Resume checkpoint

Active item: - [ ] 214. Add or complete Anime4KShaderManagerTest by inspecting the existing manager/catalogue tests and asset/property boundaries; cover first install, stale asset refresh, partial-copy retry, missing assets, MPV property failures, OFF behavior, and unmanaged shader preservation, then run focused Gradle tests only if a runner is available.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManagerTest.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalogTest.kt
- app/src/main/assets/shaders/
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
- Item 202: Anime4K catalog/manager/assets re-audited; 22 required GLSL assets present and non-empty, 23 total including one unused upstream asset, no unresolved includes, license present. Static proxy 27/27; evidence .agent/anime4k-catalog-static-proxy.md. MPV property-read failure now returns false. Gradle/JUnit/GLSL compiler/GPU runtime not run; manager tests item 214 and device render item 237.
- Item 204: SourcePreferences defaults/flows, shared policy, Anime/Manga screens, search, and media-scoped collapse keys re-audited; Last Used/Pinned isolation regression test added. Static proxy 19/19; evidence .agent/browse-source-policy-static-proxy.md. PreferenceStore restart/Compose tests not run; runtime item 238.
- Item 205: Anime/Manga per-item pause, cancellation, all-paused and global pause re-audited. Manga ERROR-vs-pause race and Anime stop-vs-pause behavior fixed; failed Anime rows now stay on Retry. Static proxy 28/28 plus persistence/resource checks; evidence .agent/download-item-pause-static-proxy.md. Gradle/JUnit/transfer/service/restart device verification not run; runtime item 243.
- Item 221: thumbnail playback ABA race fixed with a unique token per setCurrentVideo selection; seek fetches, metadata preloads, cache writes, and UI bitmap publication all use the captured token. Static proxy 29/29; evidence .agent/thumbnail-playback-aba-static-proxy.md. JUnit/device tests not run.
- Items 173, 175, 178, 180, 181, 184, 185, 187, 189, 191, 206, 210, 211, 213 remain as previously checkpointed.
- Item 244: failed paused Anime/Manga rows cannot expose Resume or be reset to QUEUE through downloader entry points; static proxy 11/11, evidence .agent/failed-download-resume-static-proxy.md. Gradle/JUnit/device tests not run.
- Item 207: provider Home and catalogue behavior re-audited, including the media-type capability gate; static source assertions 24/24, evidence .agent/tracker-home-catalogue-static-proxy.md. Gradle/JUnit/provider/device checks not run; runtime item 246.
- Item 208: Manga/Anime source-ID pagination queries, 205-row fixtures, schema/FK ordering and test dependencies re-audited; static assertions 26/26 and equivalent SQLite query proxy 2/2, evidence .agent/history-source-id-pagination-static-proxy.md. Gradle/JUnit/SQLDelight codegen not run; runtime item 247.
- Item 209: NetworkStreamScreen and local SAF picker flow re-audited; OpenDocument uses the selected content URI directly and does not request broad permissions in this path. Static source assertions 20/20, evidence .agent/network-stream-static-proxy.md. Compose/device/remote-server checks not run; runtime item 248.
- Item 212: Local video resume policy and PlayerViewModel/Activity lifecycle wiring re-audited; static assertions 23/23. Converted 15 policy/progress tests to JUnit Jupiter; import audit 15/15. Evidence .agent/local-video-resume-lifecycle-static-proxy.md and .agent/local-video-resume-junit-import-static-proxy.md. Gradle/JUnit/MPV/device checks not run; runtime item 249.
- Item 250: all 15 local video resume policy/progress tests now import JUnit Jupiter, matching app/build.gradle.kts and the version catalog; static import audit 15/15.
- Item 245: catalogue search/Add/Connect controls now respect the selected Anime/Manga capability; included in the 24/24 source proxy above.
- Latest audit .agent/audit-5b8a4b64e23334e8fcf51bf8ee6c72aa8f668db3.md covers the focused Tracker Home/catalogue scope at code HEAD 5b8a4b64e23334e8fcf51bf8ee6c72aa8f668db3; it is partial and other changed paths remain outside scope.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch Anime4KShaderManager, Anime4KShaderCatalog, Anime4KShaderManagerTest, Anime4KShaderCatalogTest, the complete Anime4K asset tree, and .agent/anime4k-catalog-static-proxy.md. Confirm whether the requested manager test already exists (item 213 says it was added), inspect every case and injectable boundary, and only add missing coverage; run static source/asset assertions and do not retry Gradle without a local runner.
