# Resume checkpoint

Active item: - [ ] 143. Make sort/viewer/player-orientation preference migrations safe to replay after process death. Files: app/src/main/java/mihon/core/migration/migrations/MergeSortTypeDirectionMigration.kt, MigrateRotationViewerValuesMigration.kt, MoveChapterPreferencesMigration.kt, VideoOrientationMigration.kt. Verify: existing serialized values are preserved, old integer keys convert only once, type-changed keys do not throw on replay, and each migration uses one atomic editor transaction where possible.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/MergeSortTypeDirectionMigration.kt
- app/src/main/java/mihon/core/migration/migrations/MigrateRotationViewerValuesMigration.kt
- app/src/main/java/mihon/core/migration/migrations/MoveChapterPreferencesMigration.kt
- app/src/main/java/mihon/core/migration/migrations/VideoOrientationMigration.kt

Last passing checks:
- Item 142 changelog coverage static proxy: 20/20 assertions passed; evidence in .agent/changelog-coverage-static-proxy.md. JUnit not run; backup-share PendingIntent runtime identity not exercised.
- Item 141 grouped notification dismissal race static proxy: 19/19 assertions passed; evidence in .agent/grouped-notification-dismissal-race-static-proxy.md. JUnit not run.
- Re-audit of HEAD a87c299d643f1e6665966b04dede09d20b02ab87: 0 findings within six inspected files; partial due no Gradle/JUnit/Android runtime. Audit: .agent/audit-a87c299d643f1e6665966b04dede09d20b02ab87.md. Subsequent CHANGELOG.md commit makes this audit stale for current HEAD.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 143; inspect all four migration implementations, preference key declarations/defaults and existing migration tests; trace type changes, replay behavior, editor transaction boundaries, and cancellation/error handling before modifying code.
