# Resume checkpoint

Active item: - [ ] 112. Test runtime reconciliation when a currently selected navigation tab becomes hidden. Files: HomeScreen.kt, NavigationTabVisibilityTest.kt, navigation event test harness. Verify: change each visibility preference while its route is active and assert navigation selects a visible route without rendering a hidden destination.

Files in flight:
- app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt
- app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt
- presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt
- related appearance policy tests

Last passing checks:
- Item 111 AndroidPreferenceStore enum proxy: 10/10 assertions passed.
- Item 110 navigation migration proxy: 18/18 assertions passed; atomic preference transaction and version-range tests added.
- Item 108 appearance surface inventory: 477 Kotlin files scanned; 39 direct callsites classified; 8/8 post-fix assertions passed.
- Item 105 Haze overlay static proxy: 14/14 assertions passed.
- Gradle/JUnit/Android runtime tests were not run; no APK build was triggered.

Exact next command:
- Read the first open backlog item (112) and fetch its named appearance policy, theme, and test files; trace policy boundaries and preference behavior, then add a focused static proxy or regression test for any concrete gap.
