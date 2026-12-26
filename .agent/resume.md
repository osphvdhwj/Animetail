# Resume checkpoint

Active item: 45 — Verify appearance and navigation behavior in light/dark themes and standard/floating navigation modes.
Files in flight: presentation-core/src/main/java/tachiyomi/presentation/core/theme/TachiyomiTheme.kt, design tokens, SettingsAppearanceScreen.kt, HomeScreen.kt, FloatingIslandNavigationBar.kt, ReaderAppBars.kt, BottomReaderBar.kt, and appearance/navigation tests; no source edits in flight.
Last passing check: item 44 static proxy passed after inspecting all 17 Activity classes and the overlay host/components; verified host CompositionLocal, zIndex layering, BackHandler/scrim handling, Haze source, and migrated PlayerActivity/DirectCast/DLNA roots. Compose UI tests unavailable through GitHub connector.
Exact next command: GET https://api.github.com/repos/osphvdhwj/Animetail/git/trees/master?recursive=1 — locate theme, appearance, navigation, reader bar, and related test paths, then inspect color/blur and layout state flows.
