# Appearance surface callsite inventory

Result: **30/30 targeted source assertions passed**. No new category defect was found in the full inspected presentation source set.

## Scope and method

- Fetched and inspected all 401 Kotlin files under app/src/main/java/eu/kanade/presentation, including all 28 reusable component files.
- Fetched and inspected all 46 Kotlin files under presentation-core/src/main/java/tachiyomi/presentation/core.
- Also rechecked HomeScreen, the app/core Design facades, theme preference wiring, and setComposeContent roots.
- Enumerated direct appearances of appearanceSurface, glassSurface, glassIsland, glassBento, glassPill, and AppearanceSurfaceCategory by fetching source files in bounded batches and scanning their contents. GitHub code search was not used because its index was incomplete.
- Reviewed each matching callsite's role and interaction semantics to distinguish navigation, top bars, controls, and card-like content.

## Category inventory

### NAVIGATION
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt — floating navigation container.
- app/src/main/java/eu/kanade/presentation/components/FloatingIslandNavigationBar.kt — floating navigation surface.
- presentation-core/src/main/java/tachiyomi/presentation/core/components/material/NavigationBar.kt.
- presentation-core/src/main/java/tachiyomi/presentation/core/components/material/NavigationRail.kt.

### TOP_BAR
- app/src/main/java/eu/kanade/presentation/components/AppBar.kt.
- app/src/main/java/eu/kanade/presentation/components/Banners.kt — DownloadedOnlyModeBanner, IncognitoModeBanner, and IndexingDownloadBanner.
- app/src/main/java/eu/kanade/presentation/reader/appbars/ReaderAppBars.kt.

### CONTROL
- app/src/main/java/eu/kanade/presentation/components/DropdownMenu.kt — platform and in-window menu surfaces.
- app/src/main/java/eu/kanade/presentation/components/SegmentedPillSwitcher.kt — explicitly CONTROL after the correction recorded in item 99.
- app/src/main/java/eu/kanade/presentation/home/HomeFeedSettingsDialog.kt — both selector surfaces.
- app/src/main/java/eu/kanade/presentation/reader/appbars/BottomReaderBar.kt.
- presentation-core/src/main/java/tachiyomi/presentation/core/components/WheelPicker.kt.

### CARD
- app/src/main/java/eu/kanade/presentation/components/AppAlertDialog.kt — glassSurface wrapper.
- app/src/main/java/eu/kanade/presentation/components/InWindowDialogs.kt.
- app/src/main/java/eu/kanade/presentation/components/QuickActionTile.kt.
- app/src/main/java/eu/kanade/presentation/components/Banners.kt — WarningBanner.
- app/src/main/java/eu/kanade/presentation/design/Design.kt — entryDetailsSection helper.
- app/src/main/java/eu/kanade/presentation/browse/anime/GlobalAnimeSearchScreen.kt.
- app/src/main/java/eu/kanade/presentation/browse/manga/GlobalMangaSearchScreen.kt.
- app/src/main/java/eu/kanade/presentation/browse/components/BrowseDiscoveryHub.kt.
- app/src/main/java/eu/kanade/presentation/browse/components/FeedOrderListItem.kt — an ElevatedCard with row actions; the surface remains a card.
- app/src/main/java/eu/kanade/presentation/category/components/CategoryHeaderCard.kt — three card/hero surfaces.
- app/src/main/java/eu/kanade/presentation/home/HomeFeedCards.kt — media cards.
- app/src/main/java/eu/kanade/presentation/home/HomeFeedCarousel.kt — static featured/rating badges.
- app/src/main/java/eu/kanade/presentation/library/components/CommonAnimeItem.kt — tappable library row card.
- app/src/main/java/eu/kanade/presentation/player/components/PlayerSheet.kt — glassSurface sheet.
- app/src/main/java/eu/kanade/presentation/updates/anime/AnimeUpdatesUiItem.kt.
- app/src/main/java/eu/kanade/presentation/updates/manga/MangaUpdatesUiItem.kt.
- presentation-core/src/main/java/tachiyomi/presentation/core/components/AdaptiveSheet.kt — both sheet variants.
- presentation-core/src/main/java/tachiyomi/presentation/core/components/Badges.kt — static badges.
- presentation-core/src/main/java/tachiyomi/presentation/core/components/Pill.kt — non-interactive pill.

## Helper defaults and findings

- appearanceSurface defaults to CARD; explicit non-card callsites above pass their category.
- glassSurface, glassIsland, glassBento, and glassPill helper defaults remain CARD. In the inspected source set, glassSurface is used for card/sheet surfaces; no app callsites of glassIsland, glassBento, or glassPill were found outside their helper definitions.
- The prior concrete misclassification, SegmentedPillSwitcher defaulting to CARD, was corrected to CONTROL in item 99.
- No other misclassified interactive controls, navigation surfaces, or top bars were found in the 447 inspected Kotlin files.

## Limitations

- This inventory covers the two stated presentation source trees, not every Kotlin file in the repository, generated code, tests, or other app source packages.
- No Gradle build or runtime UI/blur test was available through the GitHub connector. Category intent was verified from source and modifier/click semantics, not device rendering.
