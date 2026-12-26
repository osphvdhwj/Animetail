# Local Media and Anime4K changelog static proxy

## Inspected source
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoLibraryQuery.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoPlaybackQueue.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoPlaylistPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoCopyWorker.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerObserver.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt`
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/player/PlayerSettingsLocalMediaScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerSheets.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerPanels.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerDialogs.kt`

## Verified Local Media claims
1. Selection Play orders selected items through the current visible library URI order and packages the queue into PlayerActivity.newFileIntent.
2. Selection Info opens details for the first matching selected video in the current videos list.
3. Selection Share builds ACTION_SEND for one URI and ACTION_SEND_MULTIPLE for multiple content URIs.
4. Selection Blacklist persists selected video URIs in blacklistedVideoUris.
5. PlayerActivity.newFileIntent wraps the content URI and optional playlist in NetworkStreamRequest.
6. PlayerActivity routes the shared request envelope to PlayerViewModel.prepareNetworkStream.
7. prepareNetworkStream constructs a synthetic episode playlist, clamps the active playlist index, and sets the selected video.
8. LocalVideoRecentHistoryPolicy is written from the MPV playback-restart path for local content/file URIs and guards duplicate recording by playback ID.
9. LocalVideoResumePolicy exposes read/upsert/bounded-position helpers; LocalVideoScreen reads positions to show progress and scroll to the last played item.

## Local Media gap
PlayerSettingsLocalMediaScreen exposes localVideoResumePlaybackEnabled with the description "Continue from the last saved position when reopening a video." However, in the inspected PlayerActivity, PlayerViewModel, PlayerObserver, and LocalVideoScreen callsites, no writer invokes LocalVideoResumePolicy.upsert or persists current playback positions. The setting is not read by the inspected player callsites. This is a concrete inert preference/data-path gap, recorded as backlog item 180. Existing LocalFileOperation tests do not cover this resume-position lifecycle.

## Anime4K finding
Anime4KShaderCatalog defines presets/quality chains and required asset names. Anime4KShaderManager can install assets and apply the selected chain to an MPV handle while retaining unmanaged shader entries. However, no callsites were found in PlayerActivity, PlayerViewModel, PlayerControls, PlayerSheets, PlayerPanels, PlayerDialogs, or Player Settings screens; no Anime4K preference or user-facing preset control exists in those inspected files. The current implementation is an internal catalog/manager plus assets, not a functioning user-selectable playback renderer. CHANGELOG.md now explicitly states this boundary. Backlog item 181 tracks integration; item 169 tracks catalog/asset/preset tests.

## Limitations
The complete shader asset directory listing was truncated and individual asset contents were not all fetched, so catalog-to-asset completeness is not asserted here. No Gradle/JUnit/Compose/device playback checks were run. Static inspection only; no runtime shader application is claimed.
