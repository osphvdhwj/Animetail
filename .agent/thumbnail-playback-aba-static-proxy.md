# Thumbnail playback ABA static proxy

## Inspected
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuard.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCache.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuardTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCacheTest.kt`
- `PlayerActivity.kt` for SetVideo start-position consumption.

## Finding
The previous guard keyed its current identity directly to the `Video` object. An A→B→A selection cycle could reuse the same A object reference, allowing an old A fetch to pass the identity check and publish into the new A playback session. The ViewModel now creates a fresh token on every `setCurrentVideo` call and captures that token for every metadata fetch, tile fetch, cache insertion, and UI bitmap publication.

## Static verification
29/29 assertions passed:
- Every selection generates and stores a fresh volatile token.
- No guard check or publication uses the Video object as its identity.
- Both cached and fetched tile render paths use the captured token.
- Metadata preloads and tile-cache writes use the captured token.
- Stale tokens are rejected under the guard's shared publication lock.
- Regression test covers a new token on reselection; existing tests cover equal-but-distinct identities and cleared selections.
- LRU cache access/eviction/clear operations remain synchronized and bounded.
- Local video resume policy is wired through network-stream playback start, progress, and save paths.
- PlayerActivity consumes the SetVideo event position and passes it to MPV's start property.
- Network Stream OpenDocument picker no longer requests broad storage permissions; saved connections stack in a full-width column.
- Anime4K asset refresh and SQL-backed History source-ID regression test/dependency wiring remain present.

## Limitations
No Gradle/JUnit/Compose/device execution was performed. This is a source-level proxy only; race scheduling and actual MPV rendering remain unverified.


## Selection-token capture correction

The token returned by setCurrentVideo is now captured before thumbnailJob launch and reused after isLoadingEpisode.first. The delayed coroutine no longer rereads the shared current token after suspension. Static source assertions 14/14: old-selection token capture, guarded metadata/tile publication, cache synchronization, regression tests and changelog. Runtime scheduling remains unverified.
