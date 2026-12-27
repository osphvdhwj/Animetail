# Resume checkpoint

Active item: - [ ] 178. Replace unavailable Network Stream Compose/device verification with a source-level composition and action-wiring audit; retain runtime verification as an explicit separate gap.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkStreamScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnections.kt
- .agent/network-stream-static-proxy.md
- .agent/backlog.md

Last passing checks:
- Item 173: Tracker provider Home feed and catalogue capability tests added for local modifiedAt ordering independent of sync time, positive score filtering, completed/finishedAt filtering, Trakt search-only, unsupported self-hosted adapters, unauthenticated/already-linked add gating, and remote bind-before-local-merge/failure behavior. Static proxy 12/12; .agent/tracker-home-catalogue-static-proxy.md. Gradle/JUnit/Compose/provider integration not run.
- Item 175: added in-memory JdbcSqliteDriver regression tests for Anime and Manga source-ID search beyond first page: 205-row fixtures, target only on oldest row, 200-row first page, exact expected result. SQLDelight JVM SQLite dependency is test-only. Static proxy 11/11; .agent/history-source-id-pagination-static-proxy.md. Gradle/JUnit not run.
- Item 206: corrected History cleanup changelog to include permanent purge of expired deleted rows and consolidated duplicate Other headings. Static proxy 6/6.
- Item 174 source-ID search predicates remain in both paged SQL WHERE clauses before LIMIT/OFFSET; .agent/history-changelog-static-proxy.md.
- Re-audit artifact .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is valid for its parent tree, but subsequent SQLDelight test dependency and test-source commits make it stale for current HEAD. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. No local checkout or command runner is available through the GitHub connector.

Exact next command:
- Fetch NetworkStreamScreen.kt and NetworkConnections.kt from master; inspect full Compose hierarchy, action callbacks, picker contracts, saved-connection browsing, and playback request construction; rerun focused static assertions from .agent/network-stream-static-proxy.md and record any uncovered wiring gap.
