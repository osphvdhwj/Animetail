# Tracker Home feed and catalogue capability static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/ProviderMiniApps.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackingScreenModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinator.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackerHomeFeedTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackerProviderStateTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinatorTest.kt`
- `app/build.gradle.kts`

## Regression coverage added
- Home feed tests now cover alphabetical In progress ordering independently of sync timestamps, Recently changed ordering by local `modifiedAt`, positive-score filtering and deterministic score ties, completed-state filtering, and `finishedAt` ordering while excluding missing finish dates.
- Provider state tests cover Trakt catalogue search without account add, self-hosted providers without catalogue operations, unauthenticated add gating, already-linked add suppression, and explicit unsupported/login-required add block reasons.
- Coordinator tests prove remote bind completes before local merge and that a failed bind never invokes the local merge callback.
- Existing capability tests cover supported list-provider search/add and unsupported server adapters. The model trims blank queries, enforces provider search capability, and filters invalid IDs/blank titles/duplicate remote IDs.
- `app/build.gradle.kts` declares `testImplementation(libs.kotlinx.coroutines.test)`, used by the suspend bind-order tests.

## Static verification
12/12 focused source assertions passed for the above behaviors and test coverage.

## Limitations
No Gradle/JUnit execution, Compose UI test, authenticated provider request, or device validation was available through the GitHub connector. This is source-level regression coverage only; no test or build pass is claimed.
