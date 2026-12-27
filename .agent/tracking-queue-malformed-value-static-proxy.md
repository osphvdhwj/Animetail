# tracking_queue malformed-value consumer audit

## Scope inspected
- `app/src/main/java/mihon/core/migration/migrations/MovePlayerPreferencesMigration.kt`
- `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParser.kt`
- `app/src/main/java/eu/kanade/domain/track/anime/store/DelayedAnimeTrackingStore.kt`
- `app/src/main/java/eu/kanade/domain/track/manga/store/DelayedMangaTrackingStore.kt`
- `app/src/main/java/eu/kanade/domain/track/anime/service/DelayedAnimeTrackingUpdateJob.kt`
- `app/src/main/java/eu/kanade/domain/track/manga/service/DelayedMangaTrackingUpdateJob.kt`
- `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParserTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/MovePlayerPreferencesMigrationTest.kt`

## Consumer trace
The migration reads the legacy `tracking_queue` preference file and converts values only when `migratedTrackingQueuePosition` can extract a finite, non-negative numeric second colon-delimited field. Malformed, negative, non-finite, already-converted, and unsupported values remain unchanged for the defensive runtime parser to skip. Both Anime and Manga store add paths now validate incoming Double positions through the same parser before writing, preventing NaN/Infinity/negative queue writes.

Both runtime stores open the same `tracking_queue` file:
- Anime store: `DelayedAnimeTrackingStore`
- Manga store: `DelayedMangaTrackingStore`

Both stores route every read through `parseDelayedTrackingPosition` / `parseDelayedTrackingQueueEntries`. There are no direct Float casts or unchecked String parses in either store. Both add paths also parse the prior value through the same defensive helper before comparing; malformed retained values are treated as zero and replaced only when a valid new progress value is greater than zero.

The Anime and Manga WorkManager jobs consume only typed store entries. They do not read SharedPreferences directly. They remove entries whose corresponding tracked record no longer exists, and retry while valid entries remain.

## Malformed-value behavior
- Non-numeric keys, zero/negative IDs, null/unsupported values, malformed strings, negative positions, NaN, and infinities are skipped by the parser.
- Numeric values and valid legacy numeric strings are accepted.
- Migration conversion rejects negative, NaN, and positive/negative infinity strings; parser rejects non-finite/negative Float and Double inputs.
- Anime/Manga store add methods reject invalid incoming Double values before comparing or writing.
- Valid entries are preserved when malformed neighbors exist.
- Existing tests cover all of these cases in `DelayedTrackingQueueItemParserTest`.
- `MovePlayerPreferencesMigrationTest` covers malformed legacy strings and already-converted Float/Double values being left unconverted.

## Static verification
- Confirmed exactly two production store consumers by enumerating the full recursive repository tree for tracking/queue-related Kotlin paths and inspecting the Anime/Manga store and worker paths.
- Confirmed both store constructors use the exact `tracking_queue` preference file name.
- Confirmed both store read paths and prior-value paths use the defensive parser.
- Confirmed both workers consume typed store APIs rather than SharedPreferences.
- Confirmed parser tests cover malformed keys/values, negative/non-finite positions, invalid IDs, and mixed valid/invalid entries.
- Confirmed migration conversion is guarded by String type, `toFloatOrNull`, finiteness, and non-negative range.
- Confirmed both store write paths validate the incoming Double and persist only the validated Float.
- Static proxy result: 25/25 source assertions passed.

## Limitations
GitHub code-search returned zero results with `incomplete_results=true`, so it cannot prove a global text search. The recursive Git tree is complete (`truncated=false`) and contains only the migration, parser, two stores, and two worker files relevant by path; all six production paths were inspected. No Gradle/JUnit execution was available, so tests are source-inspected, not executed.


## Store persistence boundary tests (2026-12-27)

Added `DelayedTrackingStoreTest.kt` with eight JUnit Jupiter tests backed by an in-memory implementation of the Android SharedPreferences interface and a mocked Context. Both Anime and Manga stores are covered for invalid incoming NaN/±Infinity/negative positions, replacing malformed prior values with valid progress, refusing progress regression, and preserving valid entries beside malformed neighbors. The fake editor applies putFloat updates on apply(), exercising the same androidx.core.content.edit path used by production stores.

Current source/test re-audit: 15/15 assertions passed. Gradle/JUnit and real Android SharedPreferences/Robolectric execution remain unverified; runtime item 263.
