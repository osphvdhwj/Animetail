# Resume checkpoint

Active item: - [ ] 144. Make tri-state and player-enum preference migrations safe to replay after process death. Files: MigrateToTriStateMigration.kt, MigrateTriStateMigration.kt, EnumsMigration.kt, SubtitleAssEnumMigration.kt. Verify: do not overwrite already-migrated new preferences with defaults when legacy keys are absent; write new values and remove old keys atomically; test old, partially migrated, and replay states.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/MigrateToTriStateMigration.kt
- app/src/main/java/mihon/core/migration/migrations/MigrateTriStateMigration.kt
- app/src/main/java/mihon/core/migration/migrations/EnumsMigration.kt
- app/src/main/java/mihon/core/migration/migrations/SubtitleAssEnumMigration.kt

Last passing checks:
- Item 143 preference replay migration static proxy: 17/17 assertions passed; evidence in .agent/preference-replay-migrations-static-proxy.md. Added regression test source; JUnit not run.
- Item 142 changelog coverage static proxy: 20/20 assertions passed; evidence in .agent/changelog-coverage-static-proxy.md. JUnit not run.
- Item 141 grouped notification dismissal race static proxy: 19/19 assertions passed; evidence in .agent/grouped-notification-dismissal-race-static-proxy.md.
- Latest audit .agent/audit-a87c299d643f1e6665966b04dede09d20b02ab87.md is stale after CHANGELOG.md and migration source/test commits; re-audit current HEAD before any DONE stop.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 144; inspect all four migration implementations, old/new preference keys and serializers, current preference defaults, and migration tests; trace partial/replay states and atomicity before changing code.
