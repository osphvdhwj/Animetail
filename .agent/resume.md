# Resume checkpoint

Active item: - [ ] 135. Repair sorting preferences already written by the previously shipped version-64 migration. Files: app/src/main/java/mihon/core/migration/migrations/MigrateSortingModeMigration.kt, RenameEnumMigration.kt, domain/src/main/java/tachiyomi/domain/library/anime/model/AnimeLibrarySortMode.kt, domain/src/main/java/tachiyomi/domain/library/manga/model/MangaLibrarySortMode.kt, app/src/main/java/mihon/core/migration/MigrationStrategyFactory.kt, app/src/test/java/mihon/core/migration/migrations/RepairSortingModeMigrationTest.kt (new). Verify: create a new versioned idempotent repair migration after current max version 146; normalize malformed one-field sort values, legacy direction strings, and wrong Anime aliases introduced by old RenameEnumMigration; round-trip through both current serializers.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/MigrateSortingModeMigration.kt
- app/src/main/java/mihon/core/migration/migrations/RenameEnumMigration.kt
- domain/src/main/java/tachiyomi/domain/library/anime/model/AnimeLibrarySortMode.kt
- domain/src/main/java/tachiyomi/domain/library/manga/model/MangaLibrarySortMode.kt
- app/src/main/java/mihon/core/migration/MigrationStrategyFactory.kt
- app/src/test/java/mihon/core/migration/migrations/RepairSortingModeMigrationTest.kt (new)

Last passing checks:
- Item 129 external repository migration static proxy: 9/9 assertions passed; evidence in .agent/external-repo-migration-static-proxy.md.
- Item 128 Trust extension repository static proxy: 10/10 assertions passed; evidence in .agent/trust-extension-repo-static-proxy.md.
- Item 127 migration process-death replay static proxy: 10/10 assertions passed; classification in .agent/migration-replay-audit.md.
- Item 126 subtitle migration skip static proxy: 12/12 assertions passed; evidence in .agent/subtitle-migration-skip-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 135; inspect the highest registered migration version, old version-64 outputs, RenameEnumMigration Anime aliases, and both current sort serializers; define normalization that repairs LAST_CHECKED/UNREAD/DATE_FETCHED and Manga aliases stored in Anime preferences without overwriting already-valid values.
