# AndroidPreferenceStore malformed-enum static proxy

Inspected:
- `core/common/src/main/java/tachiyomi/core/common/preference/AndroidPreference.kt`
- `core/common/src/main/java/tachiyomi/core/common/preference/AndroidPreferenceStore.kt`
- `core/common/src/main/java/tachiyomi/core/common/preference/PreferenceStore.kt`
- `app/src/test/java/eu/kanade/domain/ui/UiPreferencesNavigationTest.kt`

Static proxy: 10/10 assertions passed.
1. The new test constructs the real AndroidPreferenceStore around a SharedPreferences interface backed by a mutable persisted-value map.
2. It exercises unknown persisted strings for NavStyle, NavBarStyle, and StartScreen.
3. It exercises a wrong-type persisted value for NavPillDensity.
4. All four preferences return their declared defaults.
5. All four keys remain present and raw stored values remain unchanged.
6. The test verifies no SharedPreferences.edit() call occurs, so invalid values are not silently repaired/deleted.
7. PreferenceStore.getEnum catches IllegalArgumentException from enumValueOf and returns the supplied default.
8. AndroidPreference.ObjectAsString catches malformed SharedPreferences reads and returns the supplied default.
9. AndroidPreferenceStore passes its SharedPreferences instance directly to ObjectAsString.
10. No deletion path is invoked for an unknown enum string.

Policy: retain unknown enum values while exposing the current default. This supports downgrade/upgrade compatibility: if a later app version recognizes a previously unknown enum name, the stored value can become valid again. A wrong-type value is also safely read as the default and left intact.

Limitations:
- Gradle/JUnit execution was unavailable through the GitHub connector; the new test was source-inspected and statically checked, not executed.
- The SharedPreferences backend is a map-backed MockK fixture, not an Android device's on-disk implementation.
