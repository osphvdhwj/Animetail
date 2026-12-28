# Animetail feature re-implementation queue

Reference: `master-before-restore-2026-12-27` at `85860370f877d94df105f39841d30c4cce63a84a`
Target: `master` (session base `ab4bcef3235fdb73da23364296eb4b024f4419af`)
Method: read reference symbols and compare with master; re-implement against master APIs; never cherry-pick.

## 1. Reader auto-scroll toolbar setting
- STATUS: DONE
- NOTES: Already verified on master. Persisted `show_auto_scroll_bar` preference (default true), Settings Reader switch, and reader toolbar controls exist. No duplicate implementation needed.

## 2. Aniyomi Plus detail presentation changes
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `presentation/entries/anime/AnimeScreen.kt`, `presentation/entries/manga/MangaScreen.kt`
- SYMBOL CHECK: Both master and reference contain `AnimeScreen`, `AnimeScreenSmallImpl`, `MangaScreen`, `MangaScreenSmallImpl`, and the shared entry header/tracking/cover structure. Reference MangaScreen additionally contains `showChapterTimestamps`, absent in master.
- NOTES: Main detail screens are present, but the reference-specific presentation behavior is incomplete. Master files are shorter (Anime 75,771 vs 79,660 chars; Manga 46,629 vs 47,965). Implement only the verified reference deltas.

## 3. Video / Matroska metadata support
- STATUS: ALREADY_PRESENT
- REFERENCE FILES: `DownloadedVideoMetadata.kt`, `MatroskaMetadata.kt`
- SYMBOL CHECK: Master and reference both contain `DownloadedVideoMetadata`, `MatroskaMetadata`, `MatroskaTrack`, `MatroskaVideo`, and `MatroskaAudio`; file lengths match (6,718 and 9,975 chars).
- NOTES: Metadata extraction and EBML/Matroska parsing are already present. Do not duplicate.

## 4. History collapsed groups + continue-watching row
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `HistoryContinueWatchingRow.kt`, `HistoryPaginationPolicy.kt`
- SYMBOL CHECK: Reference defines `HistoryContinueWatchingItem`, `HistoryContinueWatchingRow`, `shouldShowHistoryContinueRow`, `HistoryPageRequest`, and `isCurrentHistoryPageRequest`. Both reference files are absent on master; the existing Anime/Manga history screens and viewmodels remain present.
- NOTES: Existing history foundation is present, but continue-watching row and request-generation policy are missing. Collapsed-group behavior still needs a targeted diff.
- SESSION SKIP: Reference adds both helper files plus extensive changes to both history screens and both viewmodels (screens alone are ~277 extra lines each). Full gap exceeds the 500-line session limit; retain as PENDING.

## 5. Local video resume
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `EpisodeProgressSaver.kt`, `PlayerViewModel.kt`
- SYMBOL CHECK: Master has `PlayerViewModel`; reference adds `EXTRACTION_PERMITS`, `REMEMBERED_VIDEO`, `PRELOAD_NEXT_EPISODE_PROGRESS`, `STALL_TIMEOUT_SECONDS`, and `ABLoopState`. Reference-only `EpisodeProgressSaver` with `save` is absent on master.
- NOTES: Player foundation exists, but the dedicated progress saver and several reference playback/resume capabilities are missing.
- SESSION SKIP: PlayerViewModel reference has a broad ~450-line net expansion and over 1,100 reference-only nonblank lines by rough symbol comparison, plus the saver and multiple supporting playback types. Exceeds the 500-line limit; retain as PENDING.

## 6. Per-item Manga pause/resume
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `DownloadWorkerSupervision.kt`, `MangaDownloadSchedulingPolicy.kt`, `MangaDownloader.kt`
- SYMBOL CHECK: Reference-only `DownloadWorkerSupervision` exposes `attach`, `detachIfIdle`, `detach`, and `startSupervised`; reference-only policy exposes `shouldResumeMangaDownloads` and `shouldRestartMangaSourceJobs`. Master has `MangaDownloader`, but it lacks these two supporting files.
- NOTES: Manga download pipeline exists; supervised per-item pause/resume and restart policy are missing.
- SESSION SKIP: Reference downloader uses a Kotlin source-worker scheduler and retry lifecycle, while master uses a RustCoreEngine-based scheduler. The two small helper files cannot safely complete the feature without reworking the incompatible scheduler architecture; retain as PENDING.

## 7. Download queue sorting
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `DownloadQueueSettingsDialog.kt`, `DownloadQueueSection.kt`, `DownloadsTab.kt`
- SYMBOL CHECK: Reference-only `DownloadQueueSettingsDialog` exposes sort selection (`storedSort`, `selectedSort`, `sortName`); reference-only `DownloadQueueSection` provides stable queue ordering (`currentByKey`, `requestedKeys`, `orderedKeys`). Master has `DownloadsTab` and queue screens/viewmodels, but lacks both reference files.
- NOTES: Queue UI exists; configurable sorting and the reference stable-section ordering implementation are missing.

## 8. SyncYomi device identification / sync lifecycle
- STATUS: PARTIAL_PRESENT
- REFERENCE FILE: `SyncYomiSyncService.kt`
- SYMBOL CHECK: Both contain `SyncYomiSyncService` and `deviceName`; reference additionally contains `deviceId` and `identify`, both absent on master.
- NOTES: Existing service is present, but the reference's device identity handshake/lifecycle behavior is missing.

## 9. Anime4K shader catalog integration
- STATUS: PARTIAL_PRESENT
- REFERENCE FILE: `Anime4KShaderCatalog.kt` plus shader assets/decoder integration
- SYMBOL CHECK: Both contain `Anime4KShaderCatalog`, `Quality`, `Preset`, `FAST`, `BALANCED`, and `HIGH`; master catalog is shorter (3,913 vs 5,072 chars) and lacks some reference catalog entries/assets.
- NOTES: Catalog integration exists in part; remaining catalog entries, assets, and decoder hookup need a focused diff before implementation.

## 10. Downloads Library foundation
- STATUS: PARTIAL_PRESENT
- REFERENCE FILE: `DownloadedTitlesViewModel.kt` and related download-library UI
- SYMBOL CHECK: Reference `DownloadedTitlesViewModel` defines/uses `DownloadsState`, `DownloadedTitle`, and `DownloadedMedia`; the file and those UI state/controller definitions are absent on master. Master does have supporting download-library data/domain/model types.
- NOTES: Data/model foundation exists, but the user-facing library viewmodel/controller layer is missing.

## 11. Tracker redesign
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `TrackerWorkspace.kt`, `TrackerDiscoverScreen.kt`, `TrackerProviderState.kt`
- SYMBOL CHECK: Master and reference both have `TrackerWorkspace` with HOME/LIBRARY/DISCOVER/PROFILE navigation. Reference-only `TrackerDiscoverScreen` and `TrackerProviderState` are absent on master; reference workspace also includes `TrackerCatalogItem` not present in master workspace.
- NOTES: Workspace shell exists, but Discover UI/provider state and catalog-item integration are missing.

## Pre-scan summary
- ALREADY_PRESENT: 1 (#3)
- PARTIAL_PRESENT: 9 (#2, #4–#11)
- ABSENT: 0
- No feature qualifies for the requested first-ABSENT implementation step. Continue by selecting a PARTIAL_PRESENT feature for targeted re-implementation after approval/instruction.
