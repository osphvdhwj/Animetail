# Resume checkpoint

Active item: - [ ] 126. Make malformed legacy subtitle-preference skips observable. Files: app/src/main/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigration.kt, app/src/main/java/mihon/core/migration/MigrationJobFactory.kt, app/src/test/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigrationTest.kt (new). Verify: when legacy JSON is invalid, preserve the original value, emit a structured migration warning, return the documented no-op result, and test that the batch still completes without silently implying the preferences were migrated.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigration.kt
- app/src/main/java/mihon/core/migration/MigrationJobFactory.kt
- app/src/test/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigrationTest.kt (new)

Last passing checks:
- Item 125 atomic sorting migration static proxy: 19/19 assertions passed; evidence in .agent/sorting-migration-atomic-static-proxy.md.
- Item 124 PendingIntent identity static proxy: 21/21 assertions passed; evidence in .agent/pending-intent-identity-static-proxy.md.
- Item 123 launcher shortcut ID static proxy: 11/11 assertions passed; evidence in .agent/shortcut-id-compat-static-proxy.md.
- Item 122 deep-link intent routing static proxy: 13/13 assertions passed; evidence in .agent/deeplink-intent-routing-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 126; inspect VideoPlayerPreferenceMigration parsing, writes, logcat conventions, MigrationJobFactory Boolean aggregation and migration listener semantics; determine how malformed JSON is currently skipped and whether its original preference value is left untouched.
