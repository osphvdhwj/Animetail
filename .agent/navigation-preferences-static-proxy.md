# Navigation preference migration/default static proxy

Result: **20/20 source assertions passed** on `master` after the migration correction and test-source review.

Inspected:
- `app/src/main/java/mihon/core/migration/migrations/NavigationOptionsMigration.kt`
- `app/src/test/java/mihon/core/migration/migrations/NavigationOptionsMigrationTest.kt`
- `app/src/test/java/eu/kanade/domain/ui/UiPreferencesNavigationTest.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt`
- `app/src/main/java/eu/kanade/domain/ui/model/{StartScreen,NavStyle,NavBarStyle,NavPillDensity}.kt`
- `core/common/src/main/java/tachiyomi/core/common/preference/{PreferenceStore,AndroidPreference}.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt`

Additional assertions verified the test fake's generic enum serializer/deserializer/default handling, dynamic-color test isolation, preservation of malformed stored values, and the existing migration test's current-preference precedence cases.

Assertions cover:
1. Legacy values are read only when their keys are explicitly set and are captured before old-key removal.
2. Existing modern `start_screen` and `bottom_rail_nav_style` values take precedence over legacy values; missing legacy keys produce no writes.
3. Legacy boolean values map to Anime/Manga and legacy integer values map to the original navigation destinations.
4. UiPreferences defaults and stable keys preserve the standard bottom bar, standard density, labels, and existing per-tab visibility defaults.
5. Enum deserialization falls back on invalid enum names; Android string-backed preferences also guard deserialization failures.
6. Appearance settings expose the preferences and HomeScreen consumes the matching runtime preferences.
7. Existing hidden-start-tab fallback tests remain wired.
8. JVM test sources cover preference defaults, valid/invalid enum names, appearance-style migration, absent legacy values, legacy mapping, and modern-value precedence.

Concrete defects fixed in migration version 120:
- Absent legacy keys were treated as default values and could overwrite the current Home/standard navigation defaults.
- Present legacy keys could overwrite already-populated modern preferences such as `start_screen`, which existed before this migration.

The migration now captures only explicitly stored legacy values and writes them only when the corresponding modern preference is unset. Updated CHANGELOG and added migration regression test source.

**Gradle/JVM tests were not executed**: the GitHub connector has no command runner. This proxy verifies source structure and test presence only; it is not a compiler/runtime pass.
