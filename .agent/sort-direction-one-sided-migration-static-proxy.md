# Sort direction one-sided migration static proxy

Inspected MergeSortTypeDirectionMigration.kt and PreferenceReplayMigrationsTest.kt.

## Defect

The migration previously returned immediately if either the Manga or Anime sort key was absent. Since default-valued preferences may not be persisted, this silently skipped migration of the other media type and left the legacy direction key behind.

## Fix

- Read the two stored sort values independently.
- Transform each present String value independently; leave an absent or non-String value untouched.
- Do not create a missing sort preference merely to add a direction.
- Accept only ASCENDING or DESCENDING as the legacy direction; invalid values fall back to an already serialized valid direction or ASCENDING.
- Normalize a malformed serialized suffix instead of preserving any arbitrary comma-containing value.
- Remove the legacy direction key only when at least one valid stored sort is available for migration.
- Keep replay idempotent for values that already include a direction.

## Regression coverage

Added cases for Manga-only, Anime-only, both absent, invalid legacy direction, invalid serialized suffix, replay, and preservation of an already serialized direction.

Static proxy: source and test anchors reviewed; JUnit not run because no Gradle runner/local checkout is available.
