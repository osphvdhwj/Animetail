# MovePlayerPreferencesMigration static proxy

Reviewed:
- MovePlayerPreferencesMigration.kt
- PlayerPreferences.kt
- GesturePreferences.kt
- MovePlayerPreferencesMigrationTest.kt

## Changes

- Numeric legacy player preference strings are converted only when parseable; already typed Int and enum String values are left alone.
- The two player preference keys are converted in one committed SharedPreferences transaction.
- Tracking-queue migration now runs once, independently of whether either player preference was set.
- The queue is read from one snapshot and converted in one committed editor transaction.
- Only String entries with a parseable second colon-delimited field are converted to Float. Already converted Float values, other types, missing fields, and malformed numbers are skipped without destructive removal.

## Static assertions

1. Only String-backed numeric legacy player values are converted.
2. Already converted Int values are skipped.
3. Both player preference keys are included.
4. Queue conversion is outside the player preference loop.
5. Queue entries are enumerated once from one snapshot.
6. Queue conversion accepts only String values.
7. The legacy second field is parsed with toFloatOrNull.
8. Already converted and malformed values are skipped.
9. Player preferences use a committed editor.
10. Queue values use one committed editor.
11. Destructuring and remove-before-parse behavior are absent.
12. Tests cover valid numeric values, malformed strings, and already typed values.
13. Migrated keys match current PlayerPreferences and GesturePreferences declarations.

Static proxy result: 13/13 assertions passed.

## Limitations

JUnit/Gradle tests were added but not executed. No local checkout or Android runtime was available. The full set of tracking_queue readers could not be established through the available indexed source search; compatibility of malformed entries deliberately left in place is tracked in backlog item 161.
