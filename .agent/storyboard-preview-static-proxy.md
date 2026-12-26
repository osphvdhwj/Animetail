# Storyboard seek-preview static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`

## Verified assertions
1. Selecting a new resolved video cancels the prior thumbnail metadata job and clears prior storyboard state.
2. resetState clears metadata, rendered image, bitmap cache, tile fetch job, and throttle timestamp.
3. clearThumbnailState clears all storyboard state.
4. Late metadata results are discarded when the current video changes.
5. Missing metadata clears thumbnailInfo instead of retaining the prior video's tile map.
6. Only the first two storyboard tilemaps are prefetched.
7. Seek selects the latest tile whose timestamp does not exceed the target position.
8. The access-order bitmap cache remains capped at three entries.
9. On-demand tile fetch is throttled to one request per two seconds.
10. Late tile results are discarded if the current video or metadata object changed during the fetch.
11. All four cache operations (read, both write paths, clear) use the same synchronization monitor.
12. Thumbnail cropping uses the source tile's x/y/width/height coordinates.

Static proxy result: 12/12 assertions passed.

## Finding and correction
Before the fix, resetState cleared the tile cache and cancelled the tile-fetch job but retained thumbnailInfo and _thumbnailImage. A following video without storyboard metadata therefore kept the previous video's seek map/preview. Async metadata/tile fetches could also complete after a video switch and publish stale data. The access-order LinkedHashMap was read from seek updates and written by IO prefetch, without synchronization.

The fix clears all storyboard state on video changes/reset, checks video/metadata identity before publishing async results, and synchronizes every bitmap-cache operation. CHANGELOG.md records the correction.

## Limitations
No JUnit/Gradle/Compose/device playback checks were run. Static source assertions do not prove MPV event timing or UI rendering. Regression tests remain tracked separately.
