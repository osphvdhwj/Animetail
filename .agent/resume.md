# Resume checkpoint

Active item: - [ ] 145. Make MovePlayerPreferencesMigration tracking-queue conversion idempotent. Files: app/src/main/java/mihon/core/migration/migrations/MovePlayerPreferencesMigration.kt, app/src/test/java/mihon/core/migration/migrations/MovePlayerPreferencesMigrationTest.kt. Verify: convert each String entry once, skip already-converted Float entries and malformed values, run queue conversion once outside the unrelated preference loop, and survive a second invocation.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/MovePlayerPreferencesMigration.kt
- app/src/test/java/mihon/core/migration/migrations/MovePlayerPreferencesMigrationTest.kt

Last passing checks:
- Item 144 tri-state/enum replay migration static proxy: 20/20 assertions passed; evidence in .agent/tri-state-enum-replay-migrations-static-proxy.md. Added regression test source; JUnit not run.
- Item 143 preference replay migration static proxy: 17/17 assertions passed; evidence in .agent/preference-replay-migrations-static-proxy.md. JUnit not run.
- Item 142 changelog coverage static proxy: 20/20 assertions passed; evidence in .agent/changelog-coverage-static-proxy.md.
- Item 141 grouped notification dismissal race static proxy: 19/19 assertions passed; evidence in .agent/grouped-notification-dismissal-race-static-proxy.md.
- Latest audit .agent/audit-a87c299d643f1e6665966b04dede09d20b02ab87.md is stale after CHANGELOG.md and migration source/test commits; re-audit current HEAD before any DONE stop.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 145; inspect MovePlayerPreferencesMigration and all related preference declarations/serializers; trace tracking queue element types, old/new keys, loop placement, and replay states before modifying code.
