# Storyboard thumbnail lifecycle static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuard.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuardTest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuard.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuardTest.kt`
- `CHANGELOG.md`

## Change
- Added `ThumbnailPlaybackGuard`, which serializes selected-video identity changes with asynchronous thumbnail publication under one lock.
- Centralized current-video selection in `setCurrentVideo`: it changes the guard identity, cancels the prior metadata job, clears metadata/preview/tile cache/on-demand job/throttle state, then publishes the new current video.
- Routed reset, network/local stream setup, resolved-video selection, and explicit current-video updates through the centralized setter.
- Metadata completion, first-two-tile prefetch writes, cached seek preview rendering, and on-demand tile/bitmap publication all verify the selected video identity. Preview rendering also verifies the exact metadata object, preventing a stale tile map from publishing after metadata changes for the same video.
- Added `ThumbnailPlaybackGuardTest` covering late metadata/tile completion after a video switch, equal-but-distinct identity tokens, and clearing the selected video.
- Updated the existing Unreleased storyboard fix to describe the atomic stale-result guard.

## Static verification
10/10 assertions passed:
- Identity check and publish callback are serialized.
- Current-video updates are centralized.
- All video replacement paths use the centralized setter.
- Metadata and prefetched/on-demand tile writes are identity-gated.
- Both cached and asynchronous preview rendering verify video plus metadata identity.
- Clearing state cancels jobs and clears metadata, preview, cache, and throttle state.
- Focused stale-completion tests cover old/new/cleared identities.

## Limitations
No Gradle/JUnit execution, concurrent stress test, source network response, MPV seek, or device UI test was run. Static checks do not prove runtime scheduling behavior. Test execution is tracked in backlog item 215.


## Current session re-audit (2026-12-27)

Found and fixed a delayed metadata-load race: loadResolvedVideo previously read the shared thumbnailPlaybackIdentity after awaiting isLoadingEpisode, so a cancelled old coroutine could theoretically capture a newer selection token. setCurrentVideo now returns the unique token it creates, and loadResolvedVideo captures that token synchronously before launching/awaiting. The guard then rejects the old completion after any selection change. Current source assertions: 14/14. Gradle/JUnit/concurrency/device tests remain unavailable; runtime item 253.
