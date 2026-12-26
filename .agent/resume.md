# Resume checkpoint

Active item: - [ ] 163. Verify historical release boundaries and ordering in CHANGELOG.md instead of leaving imported release history under Unreleased.

Files in flight:
- CHANGELOG.md
- Upstream Mihon/Aniyomi changelog and release metadata
- .agent/backlog.md

Last passing checks:
- Item 160: migration editor/replay-safety audit; static proxy 10/10; evidence .agent/preference-migration-static-proxy.md. Migration test sources added/extended; JUnit not run.
- Item 161: complete recursive Git tree inventory plus inspection of MovePlayerPreferencesMigration, defensive parser, both Anime/Manga stores and workers, and parser/migration tests. Malformed legacy values are ignored safely; evidence .agent/tracking-queue-malformed-value-static-proxy.md. JUnit not run.
- Item 162: Anime/Manga grouped notification producers and dismissal coordinator audited; shared lock, pending-post count, fresh activeNotifications snapshot, and remaining-child guard verified. Static proxy 10/10; evidence .agent/grouped-notification-auto-cancel-static-proxy.md. Android system-server timing remains unverified; JUnit/device tests not run.
- Item 158 changelog audit completed: 74 Unreleased bullets (48 Added, 6 Fixed, 20 Other), 20 imported-history entries; current-project claims traced with scoped source proxies.
- No Gradle/JUnit/Compose/device checks or APK builds were run.
- Existing audit artifact is stale after later code commits; re-audit current HEAD before any DONE stop.

Exact next command:
- Read the complete CHANGELOG.md and identify every imported Mihon/Aniyomi history section and malformed/missing release heading; compare against authoritative upstream tagged changelog/release metadata, establish only evidence-backed version/date boundaries, and preserve all current Animetail Unreleased entries.
