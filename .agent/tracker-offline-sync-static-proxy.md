# Tracker offline-sync and conflict-policy static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinator.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerSyncWorker.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStore.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStoreTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerSyncLockTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinatorTest.kt`

## Implementation seam
Extracted deterministic policy from coordinator/store/worker code so it can be exercised without constructing Android Context, AtomicFile, TrackerManager, WorkManager, or live provider adapters:
- `trackerSyncEligibility`
- `shouldRetryTrackerSync`
- `filterUnwatchedTraktItems`
- `pendingTrackerChangesForSync`
- `requeuePermanentTrackerChange`
- `detectTrackerSyncConflict`
- `remoteTrackerStateResolvesConflict`

Production coordinator, worker, and store now use these exact helpers.

## Verified scenarios
1. Paused provider returns PAUSED and leaves the pending change intact.
2. Disconnected provider marks a deferral only when the existing deadline is due; a future deadline is not extended.
3. Reconnected account with the disconnect marker resumes immediately and clears the stale deadline.
4. A normal future retry deadline remains BACKOFF.
5. WorkManager retries transient failures/backoff, but does not retry when all waiting work is explained by paused/disconnected providers.
6. Active sync queue retains paused/disconnected entries and excludes permanent failures; entries remain sorted by creation time.
7. Permanent failure requeue resets attempts, error, deadline, failure flag, and timestamp only for the selected permanent item.
8. Remote progress divergence from a known successful baseline and a pending local edit creates a stable per-entry/provider conflict.
9. Remote status divergence is detected only against a known normalized baseline.
10. Remote values matching the pending edit or returning to the last-synced baseline clear the conflict; unrelated divergence does not.
11. Trakt show and movie watchlist items already present in watched history are excluded from import.

Static source assertions: 16/16 passed. Added `TrackerLibraryCoordinatorTest` with focused JUnit source for the extracted policies.

## Limitations
No Gradle/JUnit execution was available. These tests are source-added and statically inspected, not executed. No live provider API calls, WorkManager execution, or persistent AtomicFile/Android integration tests were run. Existing `LocalTrackingStoreTest` and `TrackerSyncLockTest` remain in place.
