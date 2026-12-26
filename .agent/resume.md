# Resume checkpoint

Active item: - [ ] 116. Enumerate InWindowOverlayRoot callsites and verify theme/Haze provider ancestry. Files: all source callsites of InWindowOverlayRoot, TachiyomiTheme.kt, Activity/ComposeView root installers. Verify: enumerate every root, prove LocalHazeState is provided above each root, and verify no host silently falls back to null outside the intended test case; use a complete source scan rather than incomplete GitHub code search.

Files in flight:
- app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt
- presentation-core/src/main/java/tachiyomi/presentation/core/components/InWindowOverlay.kt
- presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt
- .agent/backlog.md

Last passing checks:
- Item 115 Haze category proxy: 12/12 assertions passed; pure category toggle/Haze gate tests added; overlay source placement verified.
- Item 114 StartScreen fallback proxy: 10/10 assertions passed.
- Item 113 navigation intent producer proxy: 14/14 assertions passed.
- Item 112 active-tab reconciliation proxy: 10/10 assertions passed.
- Item 111 AndroidPreferenceStore enum proxy: 10/10 assertions passed.
- Item 110 navigation migration proxy: 18/18 assertions passed.
- Item 108 appearance surface inventory: 477 Kotlin files scanned; 39 direct callsites classified; 8/8 post-fix assertions passed.
- Gradle/JUnit/Android runtime tests were not run; no APK build was triggered.

Exact next command:
- Read the first open backlog item (116) and fetch TachiyomiTheme.kt, InWindowOverlay.kt, and related CompositionLocal/source-provider definitions; trace theme-provider ancestry, preview/Activity entrypoints, and overlay source lifetime.
