# Tracker Unreleased claim static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackerProductShell.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackerWorkspace.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/ProviderMiniApps.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingScreenModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinator.kt`

## Verified assertions
1. TrackingTab delegates to TrackerProductShell.
2. Global Tracker shell declares exactly Home, Library, Discover, Profile.
3. Profile exposes Connected services, Sync center, Statistics, Settings.
4. Provider workspace declares the same four primary pages.
5. Trakt catalogue capability is search=true and add=false.
6. Search operation enforces declared supportsSearch capability.
7. Search filters invalid IDs/blank titles and deduplicates by remote ID.
8. Search dispatches through the matching AnimeTracker or MangaTracker adapter.
9. Add operation enforces supportsAdd and requires an authenticated provider.
10. Add operation invokes provider bind before merging the confirmed provider link into the local aggregate.

Static proxy result: 19/19 assertions passed (10 shell/coordinator assertions plus 9 provider Home/Discover UI assertions).

## Changelog assessment
The current four-destination shell and four-page provider workspace are directly supported by source. The Unreleased entry describing an earlier seven-section shell is a historical implementation step followed by a later Changed entry explicitly replacing the global seven-destination shell; it is not independently demonstrably false as a record of an earlier change, so it was not deleted. The Trakt search-without-add and adapter capability-gating description is supported by the inspected coordinator and screen-model paths.

## Limitations and open coverage
ProviderMiniApps.kt confirms that MiniHome renders Recently changed, Top rated, and Recently completed when their feed lists are non-empty; Recently changed sorts by local modifiedAt (not sync time), Top rated filters positive scores, and Recently completed requires COMPLETED plus a positive finishedAt. MiniDiscover hides catalogue search when supportsCatalogSearch is false, displays add-unavailable when supportsCatalogAdd is false, and only offers account add after the logged-in check. No JUnit, Compose UI, Gradle, or Android runtime checks were run. This is source-structure evidence only, not a compilation or runtime pass.
