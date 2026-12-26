# Resume checkpoint

Active item: - [ ] 166. Add coordinator-level tests for Tracker offline sync recovery and conflict resolution.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinator.kt
- app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerSyncWorker.kt
- tracker store implementation
- app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking
- .agent/backlog.md

Last passing checks:
- Item 160: migration editor/replay-safety audit; static proxy 10/10; evidence .agent/preference-migration-static-proxy.md. Migration test sources added/extended; JUnit not run.
- Item 161: complete recursive Git tree inventory and inspection of MovePlayerPreferencesMigration, defensive parser, both Anime/Manga stores and workers, and parser/migration tests. Malformed legacy values are ignored safely; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit not run.
- Item 162: Anime/Manga grouped notification producers and dismissal coordinator audited; shared lock, pending-post count, fresh activeNotifications snapshot, and remaining-child guard verified. Static proxy 10/10; evidence .agent/grouped-notification-auto-cancel-static-proxy.md. Android system-server timing remains unverified; JUnit/device tests not run.
- Item 163: corrected v0.18.1.3 to v0.18.1.1, moved three 2026 maintenance notes out of false v0.16.0 heading into Unreleased, sorted 24 dated release sections descending. Evidence .agent/changelog-release-order-static-proxy.md.
- Item 164: integrated accessible hold-for-2× control, exact restore on release/cancel/disposal, expanded/compact HUD preference, PlayerUpdates.Speed overlay, persistent speed lock for horizontal gestures, and focused policy tests. Static proxy 16/16; evidence .agent/hold-for-2x-static-proxy.md. JUnit/device tests not run.
- Item 165: seekbar-style and player-button-background preferences wired to HUD; static proxy 7/7 in .agent/player-hud-preference-wiring-static-proxy.md.
- Item 158 Unreleased inventory updated to 84 categorized bullets (48 Added, 7 Fixed, 29 Other) plus 6 preamble format-description bullets; 20 imported-history entries remain explicitly attributed.
- No Gradle/JUnit/Compose/device checks or APK builds were run.
- Existing audit artifact is stale after later code commits; re-audit current HEAD before any DONE stop.

Exact next command:
- Fetch TrackerLibraryCoordinator.kt, TrackerSyncWorker.kt, tracker store implementations, and existing tracker tests; map coordinator queue durability, retry deadlines, permanent-failure requeue, conflict detection/clearing, Trakt watchlist deduplication, and identify the smallest missing coordinator-level test seam.
