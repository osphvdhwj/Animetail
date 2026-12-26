# Resume checkpoint

Active item: - [ ] 119. Preserve extension-update notification payloads when the Browse tab is hidden. Files: HomeScreen.kt, BrowseTab.kt, AppRoutes.kt, AppNavGraph.kt, ExtensionUpdateNotifier.kt, NotificationReceiver.kt, Anime/Manga extensions screens. Verify: route SHORTCUT_EXTENSIONS and SHORTCUT_ANIMEEXTENSIONS to a standalone extension-list destination or another safe flow when Browse is hidden, without re-enabling the hidden nav item or dispatching to an unmounted BrowseTab; add pure route tests and a runtime test when available.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/browse/BrowseTab.kt
- app/src/main/java/mihon/core/navigation/AppNavGraph.kt
- core/navigation/src/main/kotlin/mihon/core/navigation/AppRoutes.kt
- app/src/main/java/eu/kanade/tachiyomi/extension/ExtensionUpdateNotifier.kt
- app/src/main/java/eu/kanade/tachiyomi/data/notification/NotificationReceiver.kt

Last passing checks:
- Item 117 migration failure policy proxy: 21/21 assertions passed; one-shot caught-failure behavior and false/no-op behavior tested in source.
- Item 116 overlay provider ancestry proxy: 12/12 assertions passed.
- Item 115 Haze category proxy: 12/12 assertions passed.
- Item 114 StartScreen fallback proxy: 10/10 assertions passed.
- Item 113 navigation intent producer proxy: 14/14 assertions passed.
- Item 112 active-tab reconciliation proxy: 10/10 assertions passed.
- Item 111 AndroidPreferenceStore enum proxy: 10/10 assertions passed.
- Item 110 navigation migration proxy: 18/18 assertions passed.
- Gradle/JUnit/Android runtime tests were not run; no APK build was triggered.

Exact next command:
- Read the first open backlog item (119); trace BrowseShowExtensionsEvent consumption and all Anime/Manga extension list route/screen components, then design a route-safe fallback for extension-update notification payloads when Browse is hidden.
