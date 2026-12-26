# Preference migration static proxy

## Inspected source
- Migration files under `app/src/main/java/mihon/core/migration/migrations/`, with detailed reads of SplitPreferencesMigration, PlayerPreferenceMigration, VideoPlayerPreferenceMigration, MigrateSortingModeMigration, RepairSortingModeMigration, RenameEnumMigration, ResetSortPreferenceRemovedMigration, RelativeTimestampMigration, NavigationOptionsMigration, CategoryPreferencesCleanupMigration, PrivatePreferenceMigration, MigrationUtils, ContentWarningMigration, HorizontalSwipeGestureMigration, MovePlayerPreferencesMigration, MoveChapterPreferencesMigration, MigrateToTriStateMigration, MigrateTriStateMigration, EnumsMigration, MigrateRotationViewerValuesMigration, VideoOrientationMigration, PrefLangMigration, and other migration files.
- `app/src/test/java/mihon/core/migration/migrations/MigrationUtilsTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/HorizontalSwipeGestureMigrationTest.kt`

## Audit result
No migration was found that calls a PreferenceStore write from inside a SharedPreferences.Editor block. NavigationOptionsMigration is the only inspected migration with both PreferenceStore access and a direct editor: all PreferenceStore reads happen before the editor is created, and the new values plus legacy-key removals are committed together.

## Findings and corrections
1. MigrationUtils.replacePreferences previously wrote the new key and deleted the old key in separate PreferenceStore operations, overwriting an existing destination on replay. It now snapshots existing values, preserves same-type destinations, skips incompatible destination types while retaining the legacy source, and deletes the old key only after the destination is safe.
2. ContentWarningMigration now preserves an already-set enabledContentWarnings preference instead of overwriting it from the legacy boolean.
3. HorizontalSwipeGestureMigration now preserves an already-set horizontalSwipeGesture preference instead of overwriting it from the legacy boolean.
4. ResetSortPreferenceRemovedMigration now resets Anime and Manga sort keys in one SharedPreferences editor commit.

## Verified assertions
1. replacePreferences snapshots values and detects destination keys.
2. Same-type destination values are preserved.
3. Incompatible destination types retain the legacy source.
4. Legacy deletion occurs only after destination validation.
5. ContentWarningMigration preserves an already-set destination.
6. HorizontalSwipeGestureMigration preserves an already-set destination.
7. Removed-sort resets share one commit.
8. NavigationOptionsMigration performs PreferenceStore reads before its single editor commit.
9. MigrationUtilsTest covers missing, existing, and incompatible destinations.
10. HorizontalSwipeGestureMigrationTest covers existing destination preservation.

Static proxy result: 10/10 assertions passed.

## Limitations
JUnit/Gradle migration tests were added or extended but not executed. No full migration replay/instrumentation run was available.
