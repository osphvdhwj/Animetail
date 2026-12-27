# Storyboard LRU cache static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCache.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuard.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCacheTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuardTest.kt`

## Change
- Replaced the exposed LinkedHashMap plus scattered external synchronized blocks with `ThumbnailTileCache`.
- The helper synchronizes access-order `get`, `put`, `clear`, and `size` operations on one monitor and evicts the least-recently-used entry above the configured bound.
- PlayerViewModel now routes all storyboard tile-cache reads/writes/clear operations through the helper; no direct map access or external synchronization remains.
- Stale async tile writes remain guarded by ThumbnailPlaybackGuard before entering the cache.

## Regression coverage added
- LRU ordering test: read an older entry, insert a fourth item, verify the least-recently-used item is evicted and the cache remains at three.
- Concurrent test: six threads perform 12,000 mixed reads/writes/clears; captures any thrown exception and checks the cache remains bounded.
- Late-completion test: switch video identity, clear the cache, reject the old tile completion, and accept the current video's tile.

## Static verification
10/10 assertions passed:
- Cache helper is access-order and synchronizes all mutable operations.
- The ViewModel uses the helper for all cache reads, writes, and clears.
- No direct LinkedHashMap access or external cache synchronization remains in PlayerViewModel.
- Cache max size is configured to three.
- Tests cover LRU eviction, concurrent read/write/clear, and late completion after a video switch.
- ThumbnailPlaybackGuard still serializes current identity with late publication.

## Limitations
No Gradle/JUnit execution or concurrent stress run was available through the GitHub connector. The concurrency test is source-added but unexecuted; item 216 tracks runtime verification.
