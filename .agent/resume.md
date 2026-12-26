# Resume checkpoint

Active item: - [ ] 168. Add database-level regression coverage for History pagination, search, cleanup retention, and recently-deleted restoration.

Files in flight:
- data/src/main/sqldelight/data/history.sq
- data/src/main/sqldelightanime/dataanime/animehistory.sq
- related History views and interactors
- app/src/test/java/eu/kanade/tachiyomi/data/history
- .agent/backlog.md

Last passing checks:
- Item 160: migration editor/replay-safety audit; static proxy 10/10; evidence .agent/preference-migration-static-proxy.md. Migration test sources added/extended; JUnit not run.
- Item 161: complete recursive Git tree inventory and inspection of MovePlayerPreferencesMigration, defensive parser, both Anime/Manga stores and workers, and parser/migration tests. Malformed legacy values are ignored safely; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit not run.
- Item 162: Anime/Manga grouped notification producers and dismissal coordinator audited; shared lock, pending-post count, fresh activeNotifications snapshot, and remaining-child guard verified. Static proxy 10/10; evidence .agent/grouped-notification-auto-cancel-static-proxy.md. Android system-server timing remains unverified; JUnit/device tests not run.
- Item 163: corrected v0.18.1.3 to v0.18.1.1, moved three 2026 maintenance notes out of false v0.16.0 heading into Unreleased, sorted 24 dated release sections descending. Evidence .agent/changelog-release-order-static-proxy.md.
- Item 164: integrated accessible hold-for-2× control, exact restore on release/cancel/disposal, expanded/compact HUD preference, PlayerUpdates.Speed overlay, persistent speed lock for horizontal gestures, and focused policy tests. Static proxy 16/16; evidence .agent/hold-for-2x-static-proxy.md. JUnit/device tests not run.
- Item 165: seekbar-style and player-button-background preferences wired to HUD; static proxy 7/7 in .agent/player-hud-preference-wiring-static-proxy.md.
- Item 166: extracted tracker sync eligibility/retry/Trakt filtering/queue/conflict policies and added TrackerLibraryCoordinatorTest. Static proxy 16/16; evidence .agent/tracker-offline-sync-static-proxy.md. JUnit/provider integration not run.
- Item 167: hardened saved Network Stream credentials, AndroidKeyStore invalidation, fail-closed password editing, URI host/path encoding, and redaction across diagnostics/player errors. NetworkConnectionSecurityTest source added; static proxy 18/18; evidence .agent/network-stream-security-static-proxy.md. JUnit/Android/live-server tests not run.
- Item 158 Unreleased inventory updated to 84 categorized bullets (48 Added, 7 Fixed, 29 Other) plus 6 preamble format-description bullets; 20 imported-history entries remain explicitly attributed.
- No Gradle/JUnit/Compose/device checks or APK builds were run.
- Existing audit artifact is stale after later code commits; re-audit current HEAD before any DONE stop.

Exact next command:
- Fetch the Anime/Manga history SQLDelight queries, generated query interfaces, History interactors/views, and current tests; trace pagination ordering, filters-before-limit, search matching, cleanup retention timestamps, and recently-deleted restoration before extracting testable query contracts.
