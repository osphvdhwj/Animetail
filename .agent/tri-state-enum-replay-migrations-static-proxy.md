# Tri-state and player enum replay migration static proxy

Reviewed:
- MigrateToTriStateMigration.kt (version 52)
- MigrateTriStateMigration.kt (version 99)
- EnumsMigration.kt (version 123)
- SubtitleAssEnumMigration.kt (version 131)
- LibraryPreferences.kt, PlayerPreferences.kt, DecoderPreferences.kt, SubtitlePreferences.kt, PlayerEnums.kt, TriState.kt, PreferenceStore.kt

## Findings addressed

- Version 52 now writes the explicit integer intermediate keys read by version 99, rather than resolving destination keys through current LibraryPreferences declarations (which now point to the String-backed `_v2` keys).
- Missing old boolean values no longer become false/disabled writes. Existing intermediate values are preserved.
- Version 99 preserves existing String-backed enum values, converts only present legacy values, removes old keys and writes destination strings in one committed SharedPreferences transaction.
- Player enum migration preserves existing destination strings, handles invalid ordinals with defaults, and does not replace absent old values with defaults.
- Subtitle ASS migration preserves the current Force default when the old boolean key is absent and preserves an existing enum value.
- All migrations avoid PreferenceStore.set calls inside a separate SharedPreferences.Editor transaction; destination writes are made directly through the same editor.

## Static assertions

1. Boolean filters convert only when the old Boolean is present.
2. Version 52 writes the three intermediate keys consumed by version 99.
3. Version 52 preserves existing intermediate values and removes old keys atomically.
4. Version 99 preserves existing v2 enum strings.
5. Version 99 skips absent legacy values instead of overwriting defaults.
6. Version 99 covers standard filters and tracker-specific keys.
7. Version 99 writes/removes in one committed editor.
8. Enum migration preserves existing serialized Debanding and VideoAspect values.
9. Enum migration handles invalid ordinals without throwing.
10. Enum migration preserves existing GPU Boolean values and skips absent old values.
11. Enum migration writes new enum values and removes old values atomically.
12. Subtitle migration preserves existing enum strings.
13. Subtitle migration does not write No when the old Boolean is absent.
14. Subtitle migration preserves the current Force default when both keys are absent.
15. Subtitle migration uses one committed transaction.
16. Pure regression tests cover Boolean, tri-state, Debanding, VideoAspect, and SubtitleAssOverride mapping.
17. Current Manga tri-state preferences use String-backed `_v2` keys.
18. Current player aspect preference is String-backed; Debanding is String-backed.
19. Subtitle ASS default is Force.
20. TriState enum names are the serialized values written by the migration.

Static proxy result: 20/20 assertions passed.

## Limitations

JUnit/Gradle tests were added but not executed. No local checkout, Gradle runner, or Android runtime was available. The migration chain is source-inspected; no process-kill test was run. Other migration files using PreferenceStore writes inside SharedPreferences.Editor blocks are not covered and are tracked in backlog item 160.
