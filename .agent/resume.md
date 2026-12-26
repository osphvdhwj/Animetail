# Resume checkpoint

Active item: - [ ] 161. Verify tracking_queue consumers tolerate malformed legacy values that MovePlayerPreferencesMigration intentionally leaves untouched.

Files in flight:
- MovePlayerPreferencesMigration.kt
- All consumers of the tracking_queue preferences file
- Tracker queue repository/worker and tests
- .agent/backlog.md

Last passing checks:
- Item 160 completed: no nested PreferenceStore writes inside SharedPreferences.Editor blocks found in the inspected migration set. NavigationOptionsMigration reads PreferenceStore values before its single editor commit. Fixed replay safety in MigrationUtils.replacePreferences, ContentWarningMigration, and HorizontalSwipeGestureMigration; combined removed-sort resets into one editor commit. Static proxy 10/10; evidence .agent/preference-migration-static-proxy.md.
- Added MigrationUtilsTest (missing/existing/incompatible destination cases, plus ContentWarning replay cases) and extended HorizontalSwipeGestureMigrationTest. JUnit not run.
- Item 158 completed: 74 Unreleased bullets (48 Added, 6 Fixed, 20 Other), 20 imported-history entries, 0 duplicate bullets; current-project claims traced with source proxies and prior scoped audits.
- Prior audit artifact covers HEAD 52f57e447e030e2df58a8919cf01d8ea054c7008 and is stale after code commits; re-audit current HEAD before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run.

Exact next command:
- Find every reader/writer of the tracking_queue SharedPreferences file, trace the malformed legacy value path from MovePlayerPreferencesMigration through deserialization/queue reconstruction, and verify each consumer either safely ignores invalid entries or has a regression test; add a static proxy/test for any unguarded cast or parse.
