# Preference replay migration static proxy

Reviewed migration implementations:
- MergeSortTypeDirectionMigration.kt
- MigrateRotationViewerValuesMigration.kt
- MoveChapterPreferencesMigration.kt
- VideoOrientationMigration.kt

Related contracts inspected:
- LibraryPreferences.kt (current chapter/episode values are Long; sort values are serialized Strings).
- PlayerPreferences.kt and PreferenceStore.kt (player orientation is an enum stored by name as a String).
- ReaderOrientation.kt and PlayerEnums.kt (legacy value mappings).
- MigrationJobFactory.kt and MigrationStrategy.kt (selected version ranges are attempted sequentially; batch completion behavior).

## Changes

- Sort direction migration now preserves already-serialized values, infers direction from an already-migrated peer when the legacy direction key is gone, and writes/removes values in one committed editor transaction.
- Reader rotation/viewer migration now uses a typed snapshot, preserves destination keys already written by a prior run, removes legacy keys and writes both destinations in one committed transaction.
- Chapter/episode preference migration now converts Int values to Long, leaves already-converted Long values unchanged, removes unsupported stored types, and commits the batch atomically.
- Player orientation migration now recognizes the enum's serialized String as already migrated, maps legacy Int values (including the absent-key default), and writes the enum name in one committed transaction.

## Static assertions

1. Sort migration reads current serializer strings safely.
2. Existing serialized sort direction is preserved.
3. Direction is inferred when the legacy key is absent.
4. Sort values and legacy direction are committed in one editor.
5. Reader migration uses a typed snapshot rather than unsafe getInt calls.
6. Existing destination reader preferences are preserved.
7. Reader destination writes and legacy removals are atomic.
8. Legacy chapter Int values convert to Long.
9. Already-converted chapter Long values are preserved.
10. Unsupported chapter stored types are removed to avoid future read-time casts.
11. Chapter migration uses one committed editor transaction.
12. Existing player enum Strings are preserved on replay.
13. Player enum value and legacy value replacement use one committed write.
14. Missing player legacy value uses the historical full-sensor mapping.
15. Pure regression tests cover all four migrations.
16. Current chapter/episode preference declarations use Long.
17. Current player orientation preference is a String-backed enum.

Static proxy result: 17/17 assertions passed.

## Limitations and remaining scope

JUnit/Gradle tests were not executed. No local checkout or Android runtime was available. Tests were added as source but are not build-verified. MergeSortTypeDirectionMigration still skips the whole migration if either sort key is missing or not a String; whether it should independently migrate the available media key and how malformed values should be repaired is tracked in backlog item 159.
