# Navigation preference migration static proxy

Audited HEAD: 17b64f5bef14fa3acbd4e46cc1224ac4c3dd135c

Inspected:
- `app/src/main/java/mihon/core/migration/migrations/NavigationOptionsMigration.kt`
- `app/src/test/java/mihon/core/migration/migrations/NavigationOptionsMigrationTest.kt`
- `app/src/main/java/mihon/core/migration/MigrationJobFactory.kt`
- `app/src/main/java/mihon/core/migration/MigrationStrategyFactory.kt`
- `app/src/main/java/mihon/core/migration/MigrationStrategy.kt`
- `app/src/main/java/mihon/core/migration/Migrator.kt`
- `app/src/main/java/eu/kanade/tachiyomi/App.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivity.kt`
- `app/build.gradle.kts`
- `core/common/src/main/java/tachiyomi/core/common/preference/AndroidPreferenceStore.kt`

Static proxy: 18/18 assertions passed.
1. NavigationOptionsMigration is version 120.
2. Legacy values are read before the migration transaction.
3. The two modern enum strings and both legacy-key removals now share one SharedPreferences.Editor commit.
4. A failed commit throws so MigrationJobFactory logs the migration failure.
5. Added a MockK test proving one editor transaction writes both modern keys and removes both legacy keys.
6. Added a test that a failed SharedPreferences commit is surfaced.
7. Version-range test is bound to the actual NavigationOptionsMigration.version property.
8. Version-range test covers upgrade 119→143 (runs), 120→143 (does not run), and fresh install 0→143 (non-ALWAYS migration does not run).
9. AndroidPreferenceStore and NavigationOptionsMigration both use PreferenceManager.getDefaultSharedPreferences(context), so the helper writes the same preference file used by PreferenceStore.
10. NavigationOptionsMigration is contributed to the app migration set.
11. App initializes Migrator with persisted last_version_code and BuildConfig.VERSION_CODE.
12. Current app versionCode is 143.
13. VersionRangeMigrationStrategy selects the inclusive range old+1..new.
14. Fresh installs use InitialMigrationStrategy, which selects only ALWAYS migrations.
15. MigrationJobFactory sorts selected migrations by ascending version and chains them sequentially.
16. DefaultMigrationStrategy calls the completion listener when the chain result is true.
17. App's completion listener stores BuildConfig.VERSION_CODE as last_version_code.
18. MigrationJobFactory currently seeds the chain with true and combines `ran || prev`; a caught exception/false result therefore does not make a non-empty chain false. The completion listener still advances last_version_code, so failed migrations are not automatically retried.

Finding tracked separately:
- Item 117 audits the framework's failure/retry policy. Changing it requires reviewing the semantics of existing migrations and their idempotency, not just this navigation migration.

Limitations:
- Gradle/JUnit execution is unavailable through the GitHub connector; added tests were source-inspected but not executed.
- No Android runtime or process-kill fault injection was available. The single synchronous SharedPreferences commit removes the previous multi-edit partial-write window, but an actual disk commit failure is surfaced and remains subject to the migration framework completion-policy issue tracked by item 117.
