# Resume checkpoint

Active item: - [ ] 129. Make ExternalRepoMigration safe to replay after process interruption. Files: app/src/main/java/mihon/core/migration/migrations/ExternalRepoMigration.kt, app/src/main/java/eu/kanade/domain/source/service/SourcePreferences.kt, app/src/test/java/mihon/core/migration/migrations/ExternalRepoMigrationTest.kt (new). Verify: normalize legacy repository identifiers idempotently, leave already-migrated raw.githubusercontent.com URLs unchanged, and test two consecutive invocations so a process-death replay cannot double-prefix repository URLs.

Files in flight:
- app/src/main/java/mihon/core/migration/migrations/ExternalRepoMigration.kt
- app/src/main/java/eu/kanade/domain/source/service/SourcePreferences.kt
- app/src/test/java/mihon/core/migration/migrations/ExternalRepoMigrationTest.kt (new)

Last passing checks:
- Item 128 Trust extension repository static proxy: 10/10 assertions passed; evidence in .agent/trust-extension-repo-static-proxy.md.
- Item 127 migration process-death replay static proxy: 10/10 assertions passed; classification in .agent/migration-replay-audit.md.
- Item 126 subtitle migration skip static proxy: 12/12 assertions passed; evidence in .agent/subtitle-migration-skip-static-proxy.md.
- Item 125 atomic sorting migration static proxy: 19/19 assertions passed; evidence in .agent/sorting-migration-atomic-static-proxy.md.
- No APK build was triggered; no build verification is claimed.

Exact next command:
- Read backlog item 129; inspect ExternalRepoMigration input/output transformations, SourcePreferences.externalRepos and repo host conventions, then test normalization against raw GitHub URLs and already-prefixed values.
