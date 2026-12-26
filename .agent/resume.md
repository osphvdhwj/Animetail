# Resume checkpoint

Active item: - [ ] 127. Audit process-death replay safety for partially completed migration batches. Files: app/src/main/java/mihon/core/migration/Migrator.kt, app/src/main/java/mihon/core/migration/MigrationJobFactory.kt, app/src/main/java/mihon/core/migration/MigrationStrategyFactory.kt, all registered app/src/main/java/mihon/core/migration/migrations/*.kt implementations, and migration tests. Verify: simulate cancellation after one migration succeeds and before the next completes; confirm last_version_code remains unchanged and the full version range is selected again. Classify every migration for replay idempotency; make unsafe multi-step migrations atomic or persist per-migration completion state before claiming retry safety.

Files in flight:
- app/src/main/java/mihon/core/migration/Migrator.kt
- app/src/main/java/mihon/core/migration/MigrationJobFactory.kt
- app/src/main/java/mihon/core/migration/MigrationStrategyFactory.kt
- app/src/main/java/mihon/core/migration/migrations/ (all registered migrations)
- app/src/test/java/mihon/core/migration/

Last passing checks:
- Item 126 subtitle migration skip static proxy: 12/12 assertions passed; evidence in .agent/subtitle-migration-skip-static-proxy.md.
- Item 125 atomic sorting migration static proxy: 19/19 assertions passed; evidence in .agent/sorting-migration-atomic-static-proxy.md.
- Item 124 PendingIntent identity static proxy: 21/21 assertions passed; evidence in .agent/pending-intent-identity-static-proxy.md.
- Item 123 launcher shortcut ID static proxy: 11/11 assertions passed; evidence in .agent/shortcut-id-compat-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 127; inspect Migrator version persistence, MigrationStrategyFactory range selection, MigrationJobFactory cancellation/exception aggregation, migration completion listener, and every registered migration's writes/side effects; classify replay-safe vs non-idempotent before changing code.
