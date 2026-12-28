# Animetail feature re-implementation queue

Session 2 skipped #4, #5, #6 — revisit after #7-#11 are attempted.
#4 History: >500 lines missing across screens+viewmodels.
#5 Local video resume: extensive player changes missing.
#6 Manga pause/resume: scheduler architecture conflicts (RustCoreEngine).

Reference: `master-before-restore-2026-12-27` at `85860370f877d94df105f39841d30c4cce63a84a`
Target: `master` (session base `94800780`)
Method: read reference symbols and compare with master; complete only verified gaps against master APIs; never cherry-pick.
Rule: process PARTIAL features in queue order; complete the first PARTIAL gap (not the first ABSENT feature).

## 1. Reader auto-scroll toolbar setting
- STATUS: DONE
- NOTES: Already verified on master. Persisted `show_auto_scroll_bar` preference (default true), Settings Reader switch, and reader toolbar controls exist. No duplicate implementation needed.

## 2. Aniyomi Plus detail presentation changes
- STATUS: DONE
- REFERENCE FILES: `presentation/entries/anime/AnimeScreen.kt`, `presentation/entries/manga/MangaScreen.kt`
- SYMBOL CHECK: Both master and reference contain `AnimeScreen`, `AnimeScreenSmallImpl`, `MangaScreen`, `MangaScreenSmallImpl`, and the shared entry header/tracking/cover structure. Reference MangaScreen additionally contains `showChapterTimestamps`, absent in master.
- COMPLETED GAP: Wired `UiPreferences.showChapterTimestamps` into both compact and tablet Manga detail chapter lists, passing the value into `sharedChapterItems`; upload dates now render only when the existing preference is enabled. AnimeScreen had no verified missing behavior in the inspected delta.
- COMMIT: `4e853b8cdba60d58f629b490d8b96c4a8c607bd6`

## 3. Video / Matroska metadata support
- STATUS: DONE
- REFERENCE FILES: `DownloadedVideoMetadata.kt`, `MatroskaMetadata.kt`
- SYMBOL CHECK: Master and reference both contain `DownloadedVideoMetadata`, `MatroskaMetadata`, `MatroskaTrack`, `MatroskaVideo`, and `MatroskaAudio`; file lengths match (6,718 and 9,975 chars).
- NOTES: Metadata extraction and EBML/Matroska parsing are already present. Do not duplicate.

## 4. History collapsed groups + continue-watching row
- STATUS: IN_PROGRESS
- REMAINING: see chunk list below; pagination request policy, paged data APIs, and ViewModel stale-response protection are complete.
- GAP ASSESSMENT (reference 85860370 vs master 5fee68d6):
| Gap | Type | Size estimate |
|---|---|---:|
| `HistoryPageRequest` + stale-request equality guard | helper file | ~295 bytes / 10 lines |
| Request-generation token, paged first-page subscription, append/load-more flow, stale-response guards | viewmodel (Anime + Manga) | ~100–140 lines each |
| Persisted grouping mode + collapsed-group preference streams and state | preferences + viewmodels | ~40–70 lines total, plus preference definitions |
| Date normalization/group header generation and group-aware date selection | viewmodels (Anime + Manga) | ~25–40 lines each |
| Collapsed-group header UI and hiding children when collapsed | UI (Anime + Manga screens) | ~35–55 lines each |
| Continue-watching/reading item model + horizontal row composable | new UI helper | ~150–190 lines / ~5.5 KB |
| Continue-watching item derivation, resume callbacks, row insertion | UI (Anime + Manga screens) | ~45–70 lines each |
| History search/source/time filters, selection toolbar, grouping controls and list polish in reference | UI (Anime + Manga screens) | broad; reference screens ~30.7 KB each vs master ~17.3 KB each |
| Full-history bulk delete safety and usage-stat refresh around paged data | viewmodels (Anime + Manga) | ~20–40 lines each |
- ALREADY PRESENT ON MASTER: baseline history screens/viewmodels, basic sort/search, selection actions, time filter bar, and basic per-date headers. These are not to be duplicated.
- CHUNK ORDER: (1) add isolated `HistoryPaginationPolicy.kt` helper; (2) add paged repository/interactor APIs and SQLDelight queries; (3) wire generation token + stale page response checks in both viewmodels; (4) persisted grouping/collapse state; (5) collapsed-group UI; (6) continue-watching row model/composable; (7) derive and insert rows in both screens; (8) remaining reference-only filters/cleanup polish.
- CHUNK 1 STATUS: DONE — added `HistoryPaginationPolicy.kt` with `HistoryPageRequest(query, sortMode, generation)` and `isCurrentHistoryPageRequest` equality guard. Commit: `6ec66147d6531e01b092041d91814b1b65d0ca46`.
- CHUNK 2 STATUS: DONE — added additive paged Anime/Manga repository + interactor APIs (`subscribePaged` / `awaitPage`) and SQLDelight page queries. Commit: `ecd3414b71d1eb82d84af1c3ec667a788e180d0a`.
- CHUNK 3 STATUS: DONE — both ViewModels now use `subscribePaged` for their first page, `awaitPage` for subsequent pages, and a generation/query/sort request token to reject stale page responses. Query, sort, and retry changes invalidate outstanding page requests immediately; cancellation is rethrown and stale completions cannot clear the current loading state. Existing unpaged interactor methods remain available.
- CHUNK 3 COMMIT: `cce69771f3852936ecb392cdb32ae09510a0995f`.
- SQLDelight safety: `SCHEMA_UNCHANGED` — only SELECT queries were added; no table/column DDL or migration was required.
- CHUNK 4 STATUS: DONE — added persisted day/week/month grouping preference and separate Anime/Manga collapsed-group key storage. Both ViewModels expose `groupingMode` and `collapsedGroups` in `State`, with setters that persist changes.
- CHUNK 4 FEATURE COMMIT: `faa93a5c92ee4a8f6f25b1b34ca293d44fe26e4c`.
- CHUNK 5 STATUS: DONE — both ViewModels now subscribe to the persisted grouping mode and normalize date separators to day, Monday-based week, or month-start dates. Existing header model remains compatible; the UI receives the normalized date key.
- CHUNK 5 FEATURE COMMIT: `fd72b2b319a11297d5d8580372af49f17276b6d4`.
- CHUNK 6 STATUS: DONE — Anime and Manga History screens now render grouping-aware headers, toggle persisted collapsed keys on header tap, and omit item rows for collapsed groups. Existing item composables remain intact.
- CHUNK 6 FEATURE COMMIT: 062bc0eb40caee49edf0ef86fbe9469f5efd68ef.
- CHUNK 7 STATUS: DONE — added the shared ContinueWatching row composable/model and derived up to five distinct unfinished Anime/Manga entries from the loaded history list; inserted the row at the top of each History list, hidden during selection mode or when empty.
- CHUNK 7 FEATURE COMMIT: 18392d76ab4f3e576627ae211a83342781a99eb6.
- NEXT CHUNK: remaining reference-only History filters and cleanup polish.
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `HistoryContinueWatchingRow.kt`, `HistoryPaginationPolicy.kt`
- SYMBOL CHECK: Reference defines `HistoryContinueWatchingItem`, `HistoryContinueWatchingRow`, `shouldShowHistoryContinueRow`, `HistoryPageRequest`, and `isCurrentHistoryPageRequest`. Both reference files are absent on master; the existing Anime/Manga history screens and viewmodels remain present.
- NOTES: Existing history foundation is present, but continue-watching row and request-generation policy are missing. Collapsed-group behavior still needs a targeted diff.
- SESSION SKIP: Both helper files are absent, and the reference changes both history screens by ~277 lines each plus both viewmodels. Full gap exceeds the 500-line session limit; retain as PENDING.
- SESSION SKIP: Reference adds both helper files plus extensive changes to both history screens and both viewmodels (screens alone are ~277 extra lines each). Full gap exceeds the 500-line session limit; retain as PENDING.

## 5. Local video resume
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `EpisodeProgressSaver.kt`, `PlayerViewModel.kt`
- SYMBOL CHECK: Master has `PlayerViewModel`; reference adds `EXTRACTION_PERMITS`, `REMEMBERED_VIDEO`, `PRELOAD_NEXT_EPISODE_PROGRESS`, `STALL_TIMEOUT_SECONDS`, and `ABLoopState`. Reference-only `EpisodeProgressSaver` with `save` is absent on master.
- NOTES: Player foundation exists, but the dedicated progress saver and several reference playback/resume capabilities are missing.
- SESSION SKIP: PlayerViewModel reference has a broad ~450-line net expansion and over 1,100 reference-only nonblank lines by rough symbol comparison, plus the saver and multiple supporting playback types. Exceeds the 500-line limit; retain as PENDING.
- SESSION SKIP: PlayerViewModel reference has a broad ~450-line net expansion and over 1,100 reference-only nonblank lines by rough symbol comparison, plus the saver and multiple supporting playback types. Exceeds the 500-line limit; retain as PENDING.

## 6. Per-item Manga pause/resume
- STATUS: PARTIAL_PRESENT
- REFERENCE FILES: `DownloadWorkerSupervision.kt`, `MangaDownloadSchedulingPolicy.kt`, `MangaDownloader.kt`
- SYMBOL CHECK: Reference-only `DownloadWorkerSupervision` exposes `attach`, `detachIfIdle`, `detach`, and `startSupervised`; reference-only policy exposes `shouldResumeMangaDownloads` and `shouldRestartMangaSourceJobs`. Master has `MangaDownloader`, but it lacks these two supporting files.
- NOTES: Manga download pipeline exists; supervised per-item pause/resume and restart policy are missing.
- SESSION SKIP: Reference downloader uses a Kotlin source-worker scheduler and retry lifecycle, while master uses a RustCoreEngine-based scheduler. The helper files alone cannot safely complete the feature without reworking the incompatible scheduler architecture; retain as PENDING.

## 7. Download queue sorting
- STATUS: SKIPPED_FOR_NOW
- REFERENCE FILES: `DownloadQueueSettingsDialog.kt`, `DownloadQueueSection.kt`, `DownloadsTab.kt`
- SYMBOL CHECK: Reference-only `DownloadQueueSettingsDialog` exposes sort selection (`storedSort`, `selectedSort`, `sortName`); reference-only `DownloadQueueSection` provides stable queue ordering (`currentByKey`, `requestedKeys`, `orderedKeys`). Master has `DownloadsTab` and queue screens/viewmodels, but lacks both reference files.
- NOTES: Master already has persisted `DownloadQueueSort` preferences and working sort controls for added time, title, progress, upload date, and episode/chapter order. The reference adds a standalone sort-settings dialog (including SIZE) and stable grouped-section ordering (`moveToEdge` / `reconcileQueueOrder`).
- SESSION SKIP: The reference implementation changes both queue viewmodels from master’s adapter/header-item model to grouped `queueState` / `StateFlow<DownloadQueueSection>` and uses new section-level reorder/move APIs. This is an architectural rewrite rather than a safe <500-line gap; retained for a dedicated queue architecture port. No queue code changed.

## 8. SyncYomi device identification / sync lifecycle
- STATUS: DONE
- REFERENCE FILE: `SyncYomiSyncService.kt`
- SYMBOL CHECK: Both contain `SyncYomiSyncService` and `deviceName`; reference additionally contains `deviceId` and `identify`, both absent on master.
- COMPLETED GAP: `doSync` now checks the local device ID against the remote backup's `deviceId`, avoids merging the device's own backup into itself, and rethrows coroutine cancellation rather than swallowing it as a sync failure. Existing request headers already send the device ID/name and app metadata.
- COMMIT: `bf917204d51f28405e118576d8988acc370a7d04`

## 9. Anime4K shader catalog integration
- STATUS: SKIPPED_FOR_NOW
- REFERENCE FILE: `Anime4KShaderCatalog.kt` plus shader assets/decoder integration
- SYMBOL CHECK: Both contain `Anime4KShaderCatalog`, `Quality`, `Preset`, `FAST`, `BALANCED`, and `HIGH`; master catalog is shorter (3,913 vs 5,072 chars) and lacks some reference catalog entries/assets.
- NOTES: Master catalog already defines the A/B/C and plus presets and all 22 shader filenames. Master has 10 of the 24 reference shader assets; 14 reference assets are absent, including the S-tier restore/soft-restore, upscale and denoise-upscale shaders, plus Thin variants and LICENSE. The reference catalog also adds validation and managed-path merge helpers.
- SESSION SKIP: Missing assets include multiple large CNN GLSL files (roughly 400 KB combined) and the reference queue calls for decoder integration; this exceeds the 500-line feature budget. Retain for a dedicated shader/assets port; no files changed.

## 10. Downloads Library foundation
- STATUS: SKIPPED_FOR_NOW
- REFERENCE FILE: `DownloadedTitlesViewModel.kt` and related download-library UI
- SYMBOL CHECK: Reference `DownloadedTitlesViewModel` defines/uses `DownloadsState`, `DownloadedTitle`, and `DownloadedMedia`; the file and those UI state/controller definitions are absent on master. Master does have supporting download-library data/domain/model types.
- NOTES: Master contains the supporting library data/domain/model layer, but the reference's `DownloadedTitlesViewModel.kt` (14,890 bytes) and `DownloadedTitlesScreen.kt` (8,451 bytes) are both absent; the library screen/controller route is not implemented.
- SESSION SKIP: The missing user-facing viewmodel plus Compose screen is a multi-file feature well beyond the 500-line limit. Retain for a dedicated Downloads Library implementation; no files changed.

## 11. Tracker redesign
- STATUS: SKIPPED_FOR_NOW
- REFERENCE FILES: `TrackerWorkspace.kt`, `TrackerDiscoverScreen.kt`, `TrackerProviderState.kt`
- SYMBOL CHECK: Master and reference both have `TrackerWorkspace` with HOME/LIBRARY/DISCOVER/PROFILE navigation. Reference-only `TrackerDiscoverScreen` and `TrackerProviderState` are absent on master; reference workspace also includes `TrackerCatalogItem` not present in master workspace.
- NOTES: Master has the large `TrackerWorkspace` shell and `TrackingScreenModel`; the reference adds `TrackerDiscoverScreen.kt` (209 lines), `TrackerProviderState.kt` (state resolver/notice), and 11 workspace-only lines for `TrackerCatalogItem` search/add callbacks plus date-conflict detail.
- SESSION SKIP: The reference workspace's new `TrackerCatalogItem` type and `onSearchCatalog` / `onAddCatalogEntry` callback contract are not present in master’s tracking data/model or screen model. The missing provider/catalog integration needs a broader data/API wiring pass, not just copying the two UI files; retain for a dedicated tracker integration. No files changed.

## Session queue summary
- DONE: 4 (#1, #2, #3, #8)
- IN_PROGRESS: #4 History
- DEFERRED: #5 Local video resume, #6 Manga pause/resume
- PENDING: 0 (among active deferred-feature work)
- SKIPPED_FOR_NOW: #4 (history gap exceeds 500 lines), #5 (player gap exceeds 500 lines), #6 (scheduler architecture incompatible), #7 (adapter/header queue architecture differs from reference grouped StateFlow sections), #9 (14 missing shader assets and large CNN files; >500-line gap), #10 (missing Downloads Library viewmodel and screen; >500-line gap), #11 (TrackerCatalogItem and catalog callback/data integration missing).
- Session 2: #4, #5, #6 intentionally not retried; #7, #9, #10 and #11 skipped for architecture/size/dependency gaps.
- Session 3: #4 pagination policy and paged data APIs completed; SQLDelight schema verified unchanged.
- Session 4: #4 Anime/Manga ViewModel pagination generation and stale-response protection completed.
- Session 5: #4 persisted grouping/collapse preferences and ViewModel state completed; date grouping added in both ViewModels. #5 and #6 remain deferred.
- Session 6: #4 collapsed-group headers and conditional item rendering completed in Anime/Manga History screens.
- Session 7: shared ContinueWatching row, per-type item derivation and top-of-list insertion completed.
