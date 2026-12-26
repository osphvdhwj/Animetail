# Appearance surface inventory static proxy

Audited source scope:
- All 429 Kotlin files under `app/src/main/java/eu/kanade/presentation/`.
- All 48 Kotlin files under `presentation-core/src/main/java/`.
- Surface implementation and wrapper definitions in app and presentation-core Design.kt.

Method:
- Enumerated the full recursive Git tree, then fetched every source file in the two directories individually; no fetch errors occurred.
- Scanned each fetched file for direct calls to `appearanceSurface`, `glassSurface`, `glassIsland`, `glassBento`, and `glassPill`.
- Read the context of every matching callsite and classified its intended surface role.
- Re-fetched the three changed files and CHANGELOG after the fix commit; ran 8 focused source assertions.

Inventory:
- App presentation: 22 files, 31 direct callsites.
- Presentation-core: 6 files, 8 direct callsites.
- Total: 28 callsite files, 39 direct callsites. No other direct helper callsites were found in the 477 scanned Kotlin files. Design.kt wrapper definitions are not counted as consumer callsites.

Classification and findings:
- NAVIGATION: app FloatingIslandNavigationBar, core NavigationBar and NavigationRail.
- TOP_BAR: app AppBar, ReaderAppBars, and the three app-state banners (downloaded-only, incognito, indexing). Generic inline WarningBanner remains CARD.
- CONTROL: app DropdownMenu (both paths), SegmentedPillSwitcher, BottomReaderBar, HomeFeedSettingsDialog (both outer segmented container and options); core WheelPicker selection background.
- CARD: app search-origin cards, feed-order item, category header cards, dialogs, quick-action tile, library/update rows, player sheet, home-feed cards/carousel badges, browse discovery empty-state card; core AdaptiveSheet, Badge/BadgeGroup surfaces, and static Pill.
- Found three misclassified surfaces: HomeFeedSettingsDialog's two segmented-control surfaces used default CARD; WheelPicker's selection highlight used default CARD; NavigationRail used CARD-default `glassSurface`. Fixed the first two to CONTROL and the rail to NAVIGATION. NavigationRail now calls appearanceSurface with the same visual defaults as glassSurface (RectangleShape, supplied container color, primary accent, outlineVariant alpha 0.34, zero border width, navigation elevation) plus NAVIGATION category.
- Existing explicit mappings for the bottom reader controls, reader app bars, standard/floating navigation, menus, segmented pill switcher, and state banners were retained.

Post-fix static proxy: 8/8 assertions passed:
1. Home segmented group and option surfaces both specify CONTROL.
2. Home file has one AppearanceSurfaceCategory import.
3. WheelPicker selection background specifies CONTROL.
4. WheelPicker file has one AppearanceSurfaceCategory import.
5. NavigationRail specifies NAVIGATION.
6. NavigationRail no longer calls the CARD-default glassSurface wrapper.
7. NavigationRail has one MaterialTheme import.
8. CHANGELOG records the changed Controls and Navigation categories.

Limitations:
- GitHub connector has no Gradle runner or Android emulator; compilation, Compose UI tests, and rendered blur behavior were not executed. No build/test pass is claimed.
- Haze pixel sampling remains tracked in backlog item 115; root-provider ancestry remains tracked in item 116.
