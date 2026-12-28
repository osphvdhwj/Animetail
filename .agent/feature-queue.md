# Animetail feature re-implementation queue

Reference: `master-before-restore-2026-12-27` at `85860370f877d94df105f39841d30c4cce63a84a`
Target: `master` (baseline `ca88af2e175c100d12dbb9514280528296d57a62`)
Method: read reference, re-implement against current master APIs; never cherry-pick.

## 1. Reader auto-scroll toolbar setting
- Reference: presentation/more/settings/screen/SettingsReaderScreen.kt; presentation/reader/appbars/ReaderAppBars.kt
- STATUS: DONE
- COMMIT: — (already present at baseline; no code commit needed)
- NOTES: Verified against reference. Master already contains the persisted `show_auto_scroll_bar` preference (default true), the Settings Reader switch, the reader toolbar `ExhUtils` controls, and identical `ReaderAppBars`/`ExhUtils` implementations. No missing behavior found; avoided a duplicate implementation.

## 2. Aniyomi Plus detail presentation changes
- Reference: `presentation/entries/anime/AnimeScreen.kt`; `presentation/entries/manga/MangaScreen.kt`
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: Both detail screens exist on master, but are not identical to the reference (master AnimeScreen 75,771 chars vs reference 79,660; MangaScreen 46,629 vs 47,965). Core screen/header/tracking/source/cover/description structure exists; reference presentation changes remain to be diffed and selectively re-implemented.

## 3. Video / Matroska metadata support
- Reference: `DownloadedVideoMetadata.kt`; `MatroskaMetadata.kt`
- STATUS: ALREADY_PRESENT
- COMMIT: — (no code commit needed)
- NOTES: Both files exist on master and reference with matching content lengths and symbol sets (6,718 and 9,975 chars respectively). Metadata extraction and EBML/Matroska parsing are already present; avoid duplicate implementation.

## 4. History collapsed groups + continue-watching row
- Reference: History screens, viewmodels, preferences
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: Anime/Manga history screens, components, tabs and viewmodels exist. Reference-only `HistoryContinueWatchingRow.kt` and `HistoryPaginationPolicy.kt` are absent on master, so the continue-watching row and related policy are missing; collapsed-group behavior still needs a targeted symbol-level diff.

## 5. Local video resume
- Reference: PlayerViewModel and player persistence
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: `PlayerViewModel.kt` exists but is substantially behind the reference (119,423 vs 140,912 chars). Reference-only `EpisodeProgressSaver.kt` and its tests are absent on master; local episode resume persistence needs re-implementation.

## 6. Per-item Manga pause/resume
- Reference: MangaDownloader gating and UI toggles
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: `MangaDownloader.kt` exists but differs substantially (29,438 vs 38,530 chars). Reference-only `DownloadWorkerSupervision.kt` and `MangaDownloadSchedulingPolicy.kt` are absent; per-item pause/resume gating is not fully present.

## 7. Download queue sorting
- Reference: DownloadsTab, queue ViewModels, sort enum
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: DownloadsTab and Anime/Manga queue screens/viewmodels exist, but reference-only `DownloadQueueSettingsDialog.kt` and `DownloadQueueSection.kt` are absent. Queue sorting settings/UI and sort enum integration remain missing.

## 8. SyncYomi device identification / sync lifecycle
- Reference: SyncYomiSyncService
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: SyncYomiSyncService exists, but master lacks the reference's `deviceId` and `identify` logic (master file 7,578 chars vs reference 7,369). Existing device-name handling is not equivalent to the reference device identification/sync lifecycle behavior.

## 9. Anime4K shader catalog integration
- Reference: Anime4K shaders and decoder integration
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: Shader catalog/manager and bundled assets exist on master, but catalog differs from reference (3,913 vs 5,072 chars) and master has fewer bundled shader files. Remaining catalog entries/decoder integration need comparison and porting.

## 10. Downloads Library foundation
- Reference: ui/download/library, data, model, domain
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: Master already has the download-library data/domain/model foundation (including metadata, filters, playback, storage and catalog models), but reference UI controllers/screens/viewmodel such as `DownloadedTitlesViewModel.kt` are absent. This is a foundation-only partial port, not a complete Library feature.

## 11. Tracker redesign
- Reference: Tracker workspaces: Home, Library, Discover, Profile
- STATUS: PARTIAL_PRESENT
- COMMIT: —
- NOTES: `TrackerWorkspace.kt` exists and contains HOME/LIBRARY/DISCOVER/PROFILE navigation, but reference-only `TrackerDiscoverScreen.kt` and `TrackerProviderState.kt` are absent; reference workspace also has additional catalog item state. Discover/provider lifecycle pieces remain missing.
