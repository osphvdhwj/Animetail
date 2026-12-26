# Resume checkpoint

Active item: - [ ] 128. Preserve failed legacy extension repositories during TrustExtensionRepositoryMigration. Files: app/src/main/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigration.kt, app/src/main/java/eu/kanade/domain/source/service/SourcePreferences.kt, app/src/main/java/mihon/data/extension/repository/AnimeExtensionStoreRepositoryImpl.kt, app/src/main/java/mihon/data/extension/repository/MangaExtensionStoreRepositoryImpl.kt, app/src/test/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigrationTest.kt (new). Verify: if any DB upsert fails, do not delete that source URL from the legacy preference set; test Anime and Manga failures independently and confirm successful URLs are upserted idempotently while failed URLs remain recoverable.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigration.kt
- app/src/main/java/eu/kanade/domain/source/service/SourcePreferences.kt
- app/src/main/java/mihon/data/extension/repository/AnimeExtensionStoreRepositoryImpl.kt
- app/src/main/java/mihon/data/extension/repository/MangaExtensionStoreRepositoryImpl.kt
- app/src/test/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigrationTest.kt (new)

Last passing checks:
- Item 127 migration process-death replay static proxy: 10/10 assertions passed; classification in .agent/migration-replay-audit.md.
- Item 126 subtitle migration skip static proxy: 12/12 assertions passed; evidence in .agent/subtitle-migration-skip-static-proxy.md.
- Item 125 atomic sorting migration static proxy: 19/19 assertions passed; evidence in .agent/sorting-migration-atomic-static-proxy.md.
- Item 124 PendingIntent identity static proxy: 21/21 assertions passed; evidence in .agent/pending-intent-identity-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 128; inspect legacy Anime/Manga repository preference types, repository insertFromPreference transaction/error behavior, and migration loop; determine how to retain only failed URLs without duplicating successful DB rows on replay.
