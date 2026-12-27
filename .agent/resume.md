# Resume checkpoint

Active item: - [ ] 194. Run NotificationsTest and instrument grouped-notification auto-cancel behavior on Android: tap one child while another remains, tap the final child, and race a new Anime/Manga library update against child dismissal.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/Notifications.kt
- app/src/main/java/eu/kanade/tachiyomi/data/library/anime/AnimeLibraryUpdateNotifier.kt
- app/src/main/java/eu/kanade/tachiyomi/data/library/manga/MangaLibraryUpdateNotifier.kt
- app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt
- .agent/grouped-notification-auto-cancel-static-proxy.md
- .agent/backlog.md

Last passing checks:
- Item 192: MigrationUtils helper/callsites and HorizontalSwipeGestureMigration statically audited; collision, identity mapping, malformed string-set handling and preservation of unrelated volume/brightness preferences covered by source tests. Static proxy 21/21; evidence .agent/preference-migration-static-proxy.md. No BRIGHTNESS→VOLUME migration exists among 53 migration files; item 222 tracks provenance clarification. JUnit not run.
- Item 193: delayed Anime/Manga tracking queue parser, stores, WorkManager consumers, migration and TrackEpisode/TrackChapter call paths audited. Migration and store writes now reject negative/non-finite positions; malformed neighbors remain isolated. Static proxy 25/25; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit/WorkManager runtime not run.
- Item 221: thumbnail playback ABA race fixed with a unique token per setCurrentVideo selection; seek fetches, metadata preloads, cache writes, and UI bitmap publication all use the captured token. Static proxy 29/29; evidence .agent/thumbnail-playback-aba-static-proxy.md. JUnit/device tests not run.
- Items 173, 175, 178, 180, 181, 184, 185, 187, 189, 191, 206, 210, 211, 213 remain as previously checkpointed.
- Latest audit .agent/audit-fc983b89402f73e9f73b8cccfffed5621b0ee40d.md is stale after delayed-tracking queue code commit; re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch NotificationReceiver, Notifications, Anime/Manga library update notifiers, NotificationsTest, and the grouped-notification static proxy. Re-check pending-post reference-count ownership, group identity, auto-cancel fresh-snapshot logic, and races between dismissal and concurrent posts; rewrite unavailable Android instrumentation execution as a source-proxy task and keep device verification separately tracked.
