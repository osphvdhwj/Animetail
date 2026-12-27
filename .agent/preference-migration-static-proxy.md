# Preference migration static proxy

## Inspected
- `app/src/main/java/mihon/core/migration/migrations/MigrationUtils.kt`
- Production call sites: `PrivatePreferenceMigration.kt` and `NoAppStateMigration.kt`
- `HorizontalSwipeGestureMigration.kt`
- `app/src/test/java/mihon/core/migration/migrations/MigrationUtilsTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/HorizontalSwipeGestureMigrationTest.kt`
- `GesturePreferences.kt` and `PlayerEnums.kt`
- All 53 current files under `app/src/main/java/mihon/core/migration/migrations/` (searched for BRIGHTNESS/VOLUME mapping terms).

## Findings and corrections
1. `replacePreferences` originally checked destination keys against a single initial snapshot. If multiple legacy keys mapped to the same missing destination, later writes could overwrite the first migrated value. It now processes source keys in deterministic lexical order and refreshes destination state after each write; first mapped value wins, subsequent compatible sources are removed.
2. An identity mapping previously treated its own source as an existing destination and deleted it. Identity mappings now remain untouched.
3. String-set destination type checks previously accepted any Set, including malformed non-string sets. Destination sets must contain only strings; malformed source sets are retained rather than silently converted to an empty set or deleted.
4. Destination writes occur before legacy-source deletion. Incompatible destination types retain both source and destination for recovery. Missing destinations receive a typed value. Replaying after a completed migration leaves the destination unchanged.
5. Both production call sites use injective prefix mappings: `Preference.privateKey` and `Preference.appStateKey`. Their predicates do not select their own destination prefixes.
6. `HorizontalSwipeGestureMigration` maps the legacy boolean to Seek/Off only when the new enum preference is unset; an existing new preference wins, and an untouched legacy switch leaves the Seek default unset. Tests now also verify the separate volume/brightness preferences and unrelated values survive.
7. No BRIGHTNESS→VOLUME migration exists in the current tree. All 53 migration source files were fetched and searched; none contains BRIGHTNESS/VOLUME mapping terms. `GesturePreferences` has separate `pref_gesture_volume_brightness` and `pref_swap_volume_and_brightness` booleans; `VideoFilters.BRIGHTNESS` is a separate filter enum. No conversion was invented. The origin/meaning of the requested mapping is tracked as backlog item 222.

## Static verification
21/21 assertions passed:
- deterministic key order, identity guard, fresh destination snapshot;
- primitive and string-set destination type checks;
- source-set validation and destination-before-source removal ordering;
- collision, identity, malformed-set, replay, and unrelated-value regression test source;
- HorizontalSwipeGesture legacy true/false/default/existing-destination behavior and unrelated preference preservation;
- no unsupported BRIGHTNESS→VOLUME mapping inferred.

## Limitations
No Gradle/JUnit runner is available through the GitHub connector, and the repository is not mounted in a local checkout. Tests were added/extended but not executed. This is a static source proxy, not runtime migration verification.


## Current session re-audit (2026-12-27)

15/15 focused assertions passed for deterministic migration order, identity handling, fresh destination snapshots, primitive/string-set type validation, source preservation on incompatible values, write-before-delete ordering, private/app-state prefix mappings, HorizontalSwipeGesture behavior, collision/identity/malformed-set test coverage, and unrelated volume/brightness preference preservation.

Found and corrected a stale assertion in the replay test: after the first pass preserves the existing `current` destination and deletes the legacy source, the second pass must continue to expect `current`, not `12`. The test now asserts idempotent preservation. Gradle/JUnit remains unexecuted; runtime item 261.


## BRIGHTNESS→VOLUME provenance investigation (2026-12-27)

History checked for GesturePreferences.kt (15 commits), PlayerEnums.kt (14 commits), HorizontalSwipeGestureMigration.kt (2 commits), and MigrationUtils.kt (8 commits). The 2024-12-30 commit `9bdb3b178cae` (“refactor: Move slider preferences to gestures”) moved `pref_gesture_volume_brightness` and `pref_swap_volume_and_brightness` from PlayerPreferences to GesturePreferences without changing either key or value semantics. `pref_display_vol_as_per` remained a separate display preference.

The 2024-12-24/2024-12-30 PlayerEnums revisions already contained `VideoFilters.BRIGHTNESS` as a video filter; current GestureHandler shows independent slider behavior: left/right changes brightness/volume, with `swapVolumeBrightness` reversing sides. HorizontalSwipeGestureMigration only migrates the horizontal-seek preference. The current 53-file migration audit found no BRIGHTNESS→VOLUME key/value/enum conversion. No mapping was invented or implemented because no source key/value or intended conversion exists in repository history.
