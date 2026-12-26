# Navigation preference migration/default static proxy

Result: **17/17 source assertions passed** on `master` after the migration fix.

Inspected:
- `app/src/main/java/mihon/core/migration/migrations/NavigationOptionsMigration.kt`
- `app/src/test/java/mihon/core/migration/migrations/NavigationOptionsMigrationTest.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt`
- `app/src/main/java/eu/kanade/domain/ui/model/{StartScreen,NavStyle,NavBarStyle,NavPillDensity}.kt`
- `core/common/src/main/java/tachiyomi/core/common/preference/{PreferenceStore,AndroidPreference}.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt`

Assertions covered:
1. Legacy values are read only when their keys are set.
2. Legacy keys are removed only after their values are captured.
3. Missing legacy values cause no writes to the modern start-screen or nav-style preferences.
4. The migration's modern preference defaults match `UiPreferences`.
5. Legacy boolean values map to Anime/Manga and legacy integer values map to the original navigation destinations.
6. New navigation preference defaults preserve the standard bottom bar, standard density, labels, and existing per-tab visibility defaults.
7. Enum deserialization catches invalid enum names and returns the supplied default; Android string-backed preferences also guard deserialization failures.
8. Appearance settings expose the preferences and HomeScreen consumes the matching runtime preferences.
9. Existing hidden-start-tab fallback tests and localized enum title resources remain wired.

Concrete defect fixed: migration version 120 previously treated absent legacy keys as their default values and unconditionally overwrote `start_screen` and `bottom_rail_nav_style`. An upgrade with no legacy values could therefore replace the current Home/default navigation selection with Anime/History. The migration now captures only explicitly stored legacy values and writes modern preferences only for those values.

Added JVM test source `NavigationOptionsMigrationTest.kt` for absent values and legacy mappings. **Gradle/JVM tests were not executed**: the GitHub connector has no command runner. This proxy confirms source structure and test presence only; it is not a compiler/runtime pass.
