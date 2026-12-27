# Resume checkpoint

Active item: - [ ] 193. Run DelayedTrackingQueueItemParserTest and MovePlayerPreferencesMigrationTest, then exercise delayed Anime/Manga queue reconstruction with malformed legacy entries.

Files in flight:
- app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParser.kt
- app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParserTest.kt
- app/src/main/java/mihon/core/migration/migrations/MovePlayerPreferencesMigration.kt
- app/src/test/java/mihon/core/migration/migrations/MovePlayerPreferencesMigrationTest.kt
- .agent/tracking-queue-malformed-value-static-proxy.md
- .agent/backlog.md

Last passing checks:
- Item 192: MigrationUtils helper/callsites and HorizontalSwipeGestureMigration statically audited; collision, identity mapping, malformed string-set handling and preservation of unrelated volume/brightness preferences covered by source tests. Static proxy 21/21; evidence .agent/preference-migration-static-proxy.md. No BRIGHTNESS→VOLUME migration exists among 53 migration files; item 222 tracks provenance clarification. JUnit not run.
- Item 221: thumbnail playback ABA race fixed with a unique token per setCurrentVideo selection; seek fetches, metadata preloads, cache writes, and UI bitmap publication all use the captured token. Static proxy 29/29; evidence .agent/thumbnail-playback-aba-static-proxy.md. JUnit/device tests not run.
- Items 173, 175, 178, 180, 181, 184, 185, 187, 189, 191, 206, 210, 211, 213 remain as previously checkpointed.
- Latest audit .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is stale after later code commits; re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch DelayedTrackingQueueItemParser and its tests, MovePlayerPreferencesMigration and its tests, plus the full tracking queue malformed-value proxy; trace all serialized queue read/write paths, partial parsing, legacy position conversion, and malformed-entry isolation. Since Gradle execution is unavailable, run source-level assertions and keep runtime JUnit/device verification as a separate backlog item.
