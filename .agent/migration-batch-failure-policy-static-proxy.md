# Migration failure/retry policy static proxy

Inspected:
- All 51 registered migration implementation files under `app/src/main/java/mihon/core/migration/migrations/`
- `Migration.kt`, `MigrationJobFactory.kt`, `MigrationStrategy.kt`, `MigrationStrategyFactory.kt`, `Migrator.kt`
- `App.kt` completion callback
- `MigratorTest.kt`
- Focused replay/idempotency reads: CoverToExternalFileMigration, MigrateSortingModeMigration, ExternalRepoMigration, TrustExtensionRepositoryMigration, VideoPlayerPreferenceMigration, PrefLangMigration, MigrationUtils, SetupBackgroundTasksMigration, four ALWAYS migrations, Anime/Manga extension repository implementations, Anime/Manga library update jobs, BackupCreateJob.

Policy established:
- A non-empty selected migration batch is a one-shot attempt. Migration Boolean means “changed data” versus “skipped/no work”; it does not determine whether the version range is retried.
- Migrations are sorted by version and run sequentially.
- Ordinary exceptions are logged and converted to false so later migrations still run. CancellationException is rethrown.
- The chain starts with true and combines `ran || prev`; therefore any non-empty batch completes true after all attempts, including a false result or caught exception.
- DefaultMigrationStrategy invokes the completion listener when the chain is true; App.kt stores BuildConfig.VERSION_CODE as last_version_code.
- A subsequent same-version launch selects NoopMigrationStrategy and does not rerun the batch.
- This prevents replay after a caught migration exception, but process death/cancellation before the completion callback leaves last_version_code unchanged; the whole selected range can replay on the next launch. That separate replay risk is tracked in item 127.

Migration inventory findings:
- Only VideoPlayerPreferenceMigration returns false from its invoke implementation (invalid legacy JSON); PrefLangMigration's false returns are only its language-code validation helper.
- Version 64 is shared by MigrateSortingModeMigration and SetupBackgroundTasksMigration; their inspected effects are independent (sort preferences versus unique Anime/Manga WorkManager scheduling).
- Four ALWAYS migrations are InstallationIdMigration and Anime/Manga library update plus backup setup. Installation ID is set only if unset; WorkManager setup uses unique periodic work with UPDATE.
- TrustExtensionRepositoryMigration uses SQLDelight upsert by indexUrl, so repeated successful inserts are idempotent, but it deletes all legacy repository preferences after per-entry exceptions; item 128 tracks preservation of failed URLs.
- MigrationUtils.replacePreferences writes the destination key before deleting the source key, making each key move replayable.
- Unsafe/partial cases found and tracked: MigrateSortingModeMigration deletes old sort keys in one commit before writing new keys (item 125); ExternalRepoMigration prefixes repository URLs on every invocation (item 129); VideoPlayerPreferenceMigration silently skips malformed JSON without a warning (item 126).

Tests added to MigratorTest:
- A migration failure before a successful migration and another failure after it still allow later migrations to run in ascending version order; the completion listener fires once.
- A false/no-op migration result still completes the selected batch and invokes the listener.
- Simulating last_version_code advancement and recreating the same-version strategy does not rerun the batch.

Static proxy: 21/21 assertions passed.

Limitations:
- Gradle/JUnit tests were added but not executed; the GitHub connector has no command runner.
- Process-death replay was not simulated in this item; it is explicitly tracked in item 127.
- The inventory is source inspection, not a fault-injected Android migration run.
