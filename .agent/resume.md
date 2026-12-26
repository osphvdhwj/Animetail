# Resume checkpoint

Active item: - [ ] 115. Add a renderer-backed Haze sampling regression test for in-window overlays. Files: InWindowOverlay.kt, TachiyomiTheme.kt, app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/InWindowOverlayFocusTest.kt. Verify: render a high-contrast underlying pattern with a frosted overlay, assert sampled blur changes when the source changes and remains absent when blur/category is disabled; run on Android instrumentation.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt
- presentation-core/src/main/java/tachiyomi/presentation/core/design/Design.kt
- app/src/main/java/eu/kanade/presentation/theme/TachiyomiTheme.kt
- app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt
- related Haze/appearance tests

Last passing checks:
- Item 114 StartScreen fallback proxy: 10/10 assertions passed; all StartScreen enum values and More fallback covered.
- Item 113 navigation intent producer proxy: 14/14 assertions passed.
- Item 112 active-tab reconciliation proxy: 10/10 assertions passed.
- Item 111 AndroidPreferenceStore enum proxy: 10/10 assertions passed.
- Item 110 navigation migration proxy: 18/18 assertions passed.
- Item 108 appearance surface inventory: 477 Kotlin files scanned; 39 direct callsites classified; 8/8 post-fix assertions passed.
- Gradle/JUnit/Android runtime tests were not run; no APK build was triggered.

Exact next command:
- Read the first open backlog item (115) and fetch AppearanceBlurPolicy.kt, TachiyomiTheme.kt, Design.kt, and the relevant blur policy/Haze tests; trace whether every per-category toggle changes a real rendered surface and whether overlays inherit the correct Haze source.
