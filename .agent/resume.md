# Resume checkpoint

Active item: - [ ] 125. Make MigrateSortingModeMigration preference replacement atomic. Files: app/src/main/java/mihon/core/migration/migrations/MigrateSortingModeMigration.kt, migration preference abstractions, app/src/test/java/mihon/core/migration/migrations/MigrateSortingModeMigrationTest.kt. Verify: move old-key removal and new-key writes into one SharedPreferences.Editor transaction; test the full mapping for Anime/Manga sort modes and direction, including commit failure and repeat invocation.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/MigrateSortingModeMigration.kt
- app/src/main/java/mihon/core/migration/Migration.kt
- app/src/main/java/mihon/core/migration/Migrator.kt
- app/src/test/java/mihon/core/migration/migrations/MigrateSortingModeMigrationTest.kt (new)

Last passing checks:
- Item 124 PendingIntent identity static proxy: 21/21 assertions passed; evidence in .agent/pending-intent-identity-static-proxy.md.
- Item 123 launcher shortcut ID static proxy: 11/11 assertions passed; evidence in .agent/shortcut-id-compat-static-proxy.md.
- Item 122 deep-link intent routing static proxy: 13/13 assertions passed; evidence in .agent/deeplink-intent-routing-static-proxy.md.
- Item 121 grouped notification dismissal static proxy: 17/17 assertions passed; evidence in .agent/grouped-notification-dismissal-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 125; inspect MigrateSortingModeMigration, preference keys/defaults/data-store API, and existing migration test conventions; identify every old Anime/Manga sort preference key and map it to the new key/value before editing.
