# Resume checkpoint

Active item: - [ ] 173. Verify regression coverage for Tracker provider Home feed ordering and catalogue capability-gated UI.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/discover/ProviderMiniApps.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingScreenModel.kt
- data/src/main/java/tachiyomi/data/discover/tracking/TrackerLibraryCoordinator.kt
- corresponding app/src/test paths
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
- Item 168: added generated-SQL regression tests for Manga/Anime pagination/search/recently deleted/cleanup, stable page ordering, shared 30/60/90-day retention policy, and purge of expired deleted records. Existing restore tests cover deletion metadata/timestamp behavior. Static proxy 16/16; evidence .agent/history-query-retention-static-proxy.md. SQLite/JUnit not run.
- Item 169: added all 13 missing Anime4K GLSL assets and MIT license; catalog now has 22/22 required files, validates missing/duplicate/invalid references, and tests deterministic preset order and unmanaged shader retention. Static proxy 12/12; evidence .agent/anime4k-catalog-static-proxy.md. JUnit/GLSL/MPV runtime not run.
- Item 170: centralized Browse source sorting/collapse/search policies; made NAME/LANGUAGE/PINNED_FIRST section ordering distinct, namespaced Anime/Manga/category collapse keys, and trimmed search. SourceBrowsePolicyTest added; static proxy 13/13; evidence .agent/browse-source-policy-static-proxy.md. JUnit/Compose tests not run.
- Item 171: restored per-item Anime/Manga pause/resume with reactive persisted state, worker selection exclusion, cancellation and queue/menu wiring. Added policy, UI-state, and store compatibility tests. Static proxy 17/17 plus 10/10 persistence/resource checks; evidence .agent/download-item-pause-static-proxy.md. JUnit/network/service/device checks not run.
- Item 158 Unreleased inventory updated to 84 categorized bullets (48 Added, 7 Fixed, 29 Other) plus 6 preamble format-description bullets; 20 imported-history entries remain explicitly attributed.
- No Gradle/JUnit/Compose/device checks or APK builds were run.
- Existing audit artifact is stale after later code commits; re-audit current HEAD before any DONE stop.

Exact next command:
- Fetch ProviderMiniApps.kt, TrackingScreenModel.kt, TrackerLibraryCoordinator.kt, tracker catalogue/provider models, and existing discover/tracking tests; map each behavior in item 173 to a test or source assertion, then add the smallest missing tests.
