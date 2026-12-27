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

Static source assertions: 22/22 passed after re-fetching the coordinator, worker, store, adapters, and focused tests. Added `TrackerLibraryCoordinatorTest` with focused JUnit source for the extracted policies.

## Limitations
No Gradle/JUnit execution was available. These tests are source-added and statically inspected, not executed. No live provider API calls, WorkManager execution, or persistent AtomicFile/Android integration tests were run. Existing `LocalTrackingStoreTest` covers pure decode/identity/rebase/coalescing helpers; it does not instantiate `LocalTrackingStore` or exercise AtomicFile backup recovery. `TrackerSyncLockTest` covers coordinator sync serialization.

## Additional gaps found
- Conflict detection compares progress, score, and normalized status only. `PendingTrackerChange` and `ProviderTrackingState` also carry started/finished dates, but those fields are absent from `TrackerSyncConflict` and conflict/rebase helpers. Item 230 tracks this.
- Generic linked Anime/Manga fallback adapters only map CURRENT/WATCHING, COMPLETED, and REPEATING; PLANNING, PAUSED, and DROPPED fall through to the existing provider-native status while the change can still be marked synced. Item 232 tracks explicit mapping or safe failure behavior.
- Durable AtomicFile write/recovery and cross-instance persistence are not covered by current JVM source tests; item 231 tracks instrumentation coverage.


## Current session re-audit (2026-12-27)

23/23 focused assertions passed for pause/disconnect eligibility, deadline preservation, reconnect resume, backoff/retry policy, pending queue filtering/order, permanent-failure requeue, progress/score/normalized-status conflicts, conflict resolution, Trakt watched-history filtering, coordinator serialization, and AtomicFile start/finish/fail plus process-wide mutex/snapshot wiring. Date conflict semantics remain separately tracked by item 230.

Gradle/JUnit, WorkManager, live provider APIs and real AtomicFile recovery were not run; runtime item 268.


## Start/finish date conflict handling (2026-12-27)

Extended persisted TrackerSyncConflict with zero-default start/finish date fields so older snapshots remain decodable. Remote date changes now conflict only when they differ from both the last successful provider baseline and the pending local edit. Conflict resolution checks both dates when deciding whether remote state matches the pending edit or has returned to baseline.

Keep local refreshes the provider date baseline and clears the conflict. Accept remote applies dates to the unified entry and selected provider, removes that provider's pending revision, and rebases other provider queues and conflicts to the accepted dates. The conflict card now renders differing start/finish dates through the localized relative-date utility.

Added tests for date-only conflicts, start-only and finish-only divergence, matching-pending/baseline resolution, and accepted-remote date rebasing of pending changes and other conflicts.

Static source assertions: 19/19 passed. Gradle/JUnit and Compose rendering were not run; runtime verification is tracked separately. This proxy is source-level evidence, not test execution.


## Tracker date-conflict path re-audit (2026-12-27)

The prior backlog description was stale: date conflict support is already present. 20/20 assertions passed across PendingTrackerChange/ProviderTrackingState date fields, backward-compatible TrackerSyncConflict defaults, startedAt/finishedAt detection, conflict snapshots, pending/baseline resolution, keep-local baseline refresh, accept-remote local/provider update, cross-provider pending/conflict rebase, TrackerWorkspace date display, zero-date formatting, tests and CHANGELOG entry. No source change was required.

Gradle/JUnit and live provider date mapping remain unexecuted; runtime item 268.


## LocalTrackingStore AtomicFile persistence boundary (2026-12-27)

The store uses companion-object `processMutex` and `processSnapshot`, and each instance points its `mutex` and `mutableSnapshot` fields at those shared process-wide objects. `refresh` and all mutations use the same lock. Mutations read the latest disk snapshot under lock, transform it, durably write it, and only then publish the shared StateFlow.

Reads consider both the base file and `.bak` when deciding whether a snapshot exists, then use `AtomicFile.openRead()` for platform backup recovery. Writes use `startWrite()`, serialize the snapshot, call `fd.sync()`, then `finishWrite()`; exceptions call `failWrite()` and rethrow.

Existing `LocalTrackingStoreTest` exercises pure decode/identity/rebase helpers; it does not instantiate the Android AtomicFile-backed store. The app configures AndroidJUnitRunner and AndroidX test core/JUnit/runner dependencies, but no Robolectric dependency or LocalTrackingStore AtomicFile instrumentation test exists in the recursive source tree.

Static assertions: 13/13 passed. No Android test runner/device was available, so .bak restoration, failWrite rollback, actual platform filesystem behavior and process recreation were not executed. Runtime verification is item 270.


## Android AtomicFile instrumentation coverage (2026-12-27)

Added `app/src/androidTest/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStoreAtomicFileTest.kt` with five AndroidJUnit4 scenarios:
1. Write a snapshot and read it from a separate LocalTrackingStore instance.
2. Interrupt an AtomicFile `startWrite()` after the prior file is backed up, then confirm store refresh restores the previous snapshot.
3. Call `failWrite()` after a partial replacement and verify the committed bytes and snapshot remain intact.
4. Corrupt the primary while preserving a valid `.bak`, then verify refresh restores the backup.
5. Write concurrently through two store instances and verify both entries plus the shared StateFlow snapshot.

Each test uses ApplicationProvider and a unique ContextWrapper filesDir, removed in finally. AndroidJUnitRunner/core/JUnit/runner dependencies already exist; no build configuration changed.

Static assertions: 12/12 passed. The instrumentation suite is source-added but was not run; actual platform behavior remains runtime item 270.


## Linked provider status mapping (2026-12-27)

Added a table-driven provider capability test to `TrackerLibraryCoordinatorTest` covering Jellyfin, TMDB, Comick Anime, Kavita, Komga, Suwayomi, MangaUpdates, and Comick Manga. It verifies CURRENT plus WATCHING/READING aliases, COMPLETED, REPEATING/REREADING, PLANNING, PAUSED, DROPPED, and UNKNOWN against each adapter's actual native constants and exposed status list. Unsupported states must throw `UnsupportedOperationException`; `syncPending` classifies that exception as permanent so the queue cannot be marked synced or retry forever with an unchanged unsupported status.

Provider behavior checked from adapter sources: Jellyfin exposes unseen/watching/completed; TMDB exposes watching/plan-to-watch/completed (its update API only synchronizes watchlist membership); Comick exposes planning/active/completed/on-hold/dropped for both media; Kavita, Komga and Suwayomi expose unread/reading/completed; MangaUpdates exposes reading/wish/complete/on-hold/unfinished. Repeating is rejected where adapters return -1 or omit it from their exposed list.

Static assertions: 17/17 passed. Test suite source now has 21 JUnit tests; Gradle/JUnit compilation and execution remain unverified because no local runner is available. Evidence: .agent/audit-12d268f7b8cc5b6b806ca9bd5c61c6d3d4ac0b6e.md.
