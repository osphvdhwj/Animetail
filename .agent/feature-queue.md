# Animetail feature re-implementation queue

Session 2 skipped #4, #5, #6 — revisit after #7-#11 are attempted.
#4 History: >500 lines missing across screens+viewmodels.
#5 Local video resume: extensive player changes missing.
#6 Manga pause/resume: initially deferred; later verified adaptable around Kotlin queue orchestration without changing RustCoreEngine.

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
- STATUS: DONE
- SUMMARY: 9 chunks implemented across 6 sessions — pagination policy; paged repository/interactor APIs; stale-response guards; persisted grouping/collapse preferences; date grouping; collapsed headers; Continue watching/reading row; source filters and cleanup audit; bulk-delete safety guards.
- CHUNK 1: DONE — `HistoryPaginationPolicy.kt` request token and stale-request equality guard. Commit: `6ec66147d6531e01b092041d91814b1b65d0ca46`.
- CHUNK 2: DONE — paged Anime/Manga repository + interactor APIs and SELECT-only SQLDelight queries. Commit: `ecd3414b71d1eb82d84af1c3ec667a788e180d0a`. Schema unchanged.
- CHUNK 3: DONE — ViewModel generation/query/sort guards, first-page subscription and load-more handling. Commit: `cce69771f3852936ecb392cdb32ae09510a0995f`.
- CHUNK 4: DONE — persisted day/week/month grouping and separate Anime/Manga collapsed-group preferences. Commit: `faa93a5c92ee4a8f6f25b1b34ca293d44fe26e4c`.
- CHUNK 5: DONE — date normalization and grouping-aware separators. Commit: `fd72b2b319a11297d5d8580372af49f17276b6d4`.
- CHUNK 6: DONE — grouped sticky headers and persisted collapse behavior in both screens. Commit: `062bc0eb40caee49edf0ef86fbe9469f5efd68ef`.
- CHUNK 7: DONE — shared ContinueWatching row/model and Anime/Manga integration. Commit: `18392d76ab4f3e576627ae211a83342781a99eb6`.
- CHUNK 8: DONE — Anime/Manga source filter chips, preserving existing time/favorite/in-progress/search/sort controls. Commit: `de518d5adc8d9052b7056dc24d29b363d26380cc`.
- CHUNK 9: DONE — bulk-delete cancellation propagation, page-generation invalidation, paging-cache reset, duplicate-delete guard, and post-operation refresh in both ViewModels. Repository delete-all remains a single SQL statement; no partial-row loop. No separate usage-stat refresh API/UI exists in this History path.
- CHUNK 9 FEATURE COMMIT: `4b17bfc1d0d709c93d5b9784ec409a8f1dbc2dc9`.
- CLEANUP: Existing loading, error/retry, and filtered-empty states were retained; no duplicate cleanup UI or schema changes.

## 5. Local video resume
- STATUS: DONE
- REFERENCE FILES: `ui/player/PlayerViewModel.kt`, `ui/player/PlayerActivity.kt`, `ui/player/utils/EpisodeProgressSaver.kt`, `PlaybackStallDetector.kt`, `PlaybackEarlyEndDetector.kt`, remembered-track storage, and player preferences.
- MASTER BASE: `c9d5906e98fa580f007fcd965cc6376139ee8748`.
- EXISTING FOUNDATION: Master already persists local URI resume positions in `PlayerPreferences.localVideoResumePositions()`, has `localVideoResumePlaybackEnabled()`, `LocalVideoResumePolicy`, throttled position writes, immediate persistence from Activity pause/stop/destroy, clear-position support, and recent-local-video history. Do not recreate these.
- GAP ASSESSMENT (reference 85860370):
  | Gap | Type | Est. size |
  |---|---|---:|
  | `EpisodeProgressSaver`: serialize episode progress writes with a Mutex so an older unseen snapshot cannot overwrite a later seen snapshot | helper + ViewModel integration | ~35 lines |
  | `updatePlayBackPos(Float): Boolean`: reject unasked jumps to EOF and prevent invalid progress/chapter-skip processing | ViewModel + Activity call site | ~35-55 lines |
  | Early-end detection: distinguish truncated/broken stream EOF from genuine completion; wire start/seek/restart/end events and optional error handling | helper + ViewModel + Activity | ~110-160 lines |
  | Stall detection/watchdog: timeout, pause/background suspension, loading-progress allowances, restart and failure handling | helper + ViewModel + Activity | ~150-210 lines |
  | Local resume policy hardening: restore only eligible local URIs, avoid writes before playback starts, remove completed positions, and gate throttled writes | policy + ViewModel | ~45-75 lines |
  | Remembered audio/subtitle choices per source, including incognito handling and background writes | storage + model + ViewModel | ~130-190 lines |
  | Remembered hoster video selection and bounded hoster extraction / next-episode progress preload | ViewModel + loader state | ~100-160 lines |
  | Activity lifecycle/event wiring for playback restart, stall watchdog and progress persistence | Activity | ~35-60 lines |
- SCHEMA_CHANGE_NEEDED: no. Local-video positions already use a string preference; episode progress uses the existing episode update interactor. No new DB table/column is indicated by this gap assessment.
- DEPENDENCY_NEEDED: no. Reference additions use existing Kotlin coroutines, serialization, Android and project APIs; no new library is apparent in `gradle/libs.versions.toml`.
- ARCHITECTURE_CONFLICT: no blocking conflict identified. Master and reference both use the same MPV-backed `PlayerViewModel` / `PlayerActivity` structure. The missing work is broad but can be split into isolated helpers and narrow integrations.
- CONTINUE-WATCHING CHECK: #4's ContinueWatching row is the Anime/Manga episode-history surface, not the local-file resume surface. It is not wired to the local URI position preference. Local video resume is reached through the local media browser/player flow; keep the two progress systems separate.
- CHUNK 1: DONE — added `EpisodeProgressSaver` using a coroutine `Mutex` and routed the existing `saveEpisodeProgress` path through it. Existing network-stream and incognito/tracker gates are unchanged. Commit: `a14541cb7847b94623b6b3809e9bce0d76bd7a21`.
- CHUNK 2: DONE — added the isolated `PlaybackEarlyEndDetector` state machine and focused tests for normal completion, unexpected EOF jumps, early stream termination, intentional seeks, and reset behavior. No player wiring or schema/dependency changes. Commit: `64cdf8d692cf48aadf719b287248355f49489403`.
- CHUNK 3: DONE — added isolated `PlaybackStallDetector` and focused tests for startup timeout, slow loading, background suspension, user pause, seeking, and playback-start detection. No player wiring or schema/dependency changes. Commit: `4e74d95f7d5781afb7f1982cc7a209770067222e`.
- CHUNK 4: DONE — changed `updatePlayBackPos(Float)` to return a safety Boolean; wired the early-end guard before episode/chapter processing, intentional-seek tracking, playback-restart/start-position events, loading-progress signals, lifecycle suspension, and a startup stall watchdog. The Activity's sole caller now gates chapter updates on the Boolean. Master-specific local playlist and hoster fallback behavior retained; no reference playback-ID/hoster rewrite. Feature commit: `49773278b225575d7f9173c1fc6c729b46b77747`; detector lifecycle correction: `4d729f2b5b4043c51a1c5078c0ee52af9f69cde0`.

- CHUNK 5: DONE — added reference-equivalent restore/persist gates, only permits writes after MPV playback restart, preserves the 5-second/30-second throttling, and removes positions at zero or within one second of completion. Existing URI-keyed newline preference format is unchanged. Added policy tests for restore eligibility, playback-start gating, URI/enabled checks, and completion threshold. Feature commit: `959489002766040dd8e2a8d8c223d8f84f9b65d7`; follow-up compile-safety fix: `f4fd9e924887d1c4b06eb7db35d40d624b63d87e`.
- CHUNK 6: DONE — Activity lifecycle audit found no missing reference wiring. Master already persists local resume state in onPause/onStop/onDestroy, suspends/resumes the stall watchdog across pause/resume, handles MPV PLAYBACK_RESTART through onPlaybackRestart, and retains onSaveInstanceState state handling. Reference has no additional local-resume save, back-press, or deep-link re-entry hook to port. No Activity code changes required.
- CHUNK 7 PART A: DONE — added a bounded (500-episode) persistent JSON store keyed by source ID + episode URL; matches hoster/video by name rather than unstable indices; restores only when no explicit hoster was requested; saves only after MPV FILE_LOADED. Added `rememberLastVideo` preference (default true) and incognito-mode read/write suppression. Explicit hoster choices and master's preferred-video/fallback selection remain intact. New store: `LastPlayedVideoStore.kt`; no schema/dependency changes. Commits: `89c586e70cfa07692ddb6b2b2d9a3d2f9bb7649c`, `1d08974452745b5897b13671e357dd98d279a03e`, `4d1d16533220d744ecada58610f0c67944df82e9`, `103169ce00e5be37db10b4a87bb188a9f2b131d7`, `ac86553c6dce7a97568439fe3e1b87290d5a8960`.
- CHUNK 7 PART B1: DONE — additive remembered-hoster-first preflight in `PlayerViewModel.loadHosters`: resolves the remembered hoster before launching the existing concurrent extraction, tries the remembered title first, reuses that hoster's extracted state in the concurrent pass, and falls through to master's existing concurrent selection/fallback if unavailable or unsuccessful. Lazy hosters are excluded from remembered preflight. Commit: `ec85869dbb7c00f38a61515501b7770a1d200df1`.
- CHUNK 7 PART B2: NO TIMEOUT PORT — reference `HosterLoader.getBestHosterVideo` has no `withTimeout`/elapsed-time cap; its bound is priority-order extraction and stopping after the first working hoster/video. Do not invent an arbitrary timeout. Master retains concurrent fallback after the remembered-first attempt, so extraction count/time outside that preflight remains intentionally unchanged.
- CHUNK 7 PART C: DONE — `onSecondReached` triggers at 75% of valid playback progress; checks the `preloadNextEpisode` preference (default true), skips incognito/network-stream/local-or-downloaded episodes and missing next episodes, and deduplicates by next episode ID. The scoped `viewModelScope` job loads the next episode's hoster list asynchronously into `EpisodeStreamCache`; it is canceled and its guard reset when `loadEpisode` changes episodes, and ViewModel clearing cancels it automatically. Master has no `VideoCacheProxy` byte-warming component, so this adaptation warms the existing episode-stream cache rather than downloading video bytes. Commits: `9db16f0dc36e9ebaa74bfcd84347497c930a3f10` (preference), `30422d7d3ecfe065a2fc49fcdfcd1ab6dab57a7c` (75% trigger/cache preload), `2c2e3d5b0b1eb93d0b26f47fd97ee82798e7df17` (episode-change cancellation guard).
- CHUNK 7: DONE — parts A, B1 and C complete. B2 remains explicitly NO TIMEOUT PORT because the reference has no elapsed-time timeout.
- CHUNK 8 PART A: DONE — added `RememberedTracksStore` with audio/subtitle choices keyed by source ID (matching the reference's cross-episode/source scope), bounded to 500 source entries, JSON persistence with atomic temp-file replacement, and stable track identity using name + normalized language (never MPV IDs or list indices). Added `rememberTrackChoices` preference, default true. The stored subtitle `OFF` sentinel is supported for the user's explicit no-subtitle choice. Incognito read/write suppression is wired in Part B/C, not yet active. Commits: `dc14f21e6cf8d529984538b02ba41b62eb3e2eba` (store/model), `6f8cf55c20212fb687df4a10ab6868143b699fe1` (preference).
- CHUNK 8 PART B: DONE — `selectAudio` and `selectSub` persist only explicit user picks; MPV observer/default-track updates do not write. Audio OFF is not remembered; explicit subtitle OFF is persisted via the `OFF` sentinel. Writes are serialized through a process-lifecycle IO channel so closing the player does not cancel a queued choice. Both read/write paths are gated by `rememberTrackChoices` and incognito mode. Commit: `6eafef92c4bb1c287be3fc9818c038d503303a5b`.
- CHUNK 8 PART C: DONE — `onFinishLoadingTracks()` now restores source-wide remembered choices after MPV track discovery and before preferred-track fallback. Matching uses stable name + normalized language identity; subtitle OFF explicitly disables `sid`/`secondary-sid`. Missing/renamed tracks are logged and fall through independently to master's existing preferred/first-track selection. Reads are gated by `rememberTrackChoices`, incognito mode, HTTP source identity, and non-local video URI. Commit: `f030717f4c470cfed77fdefa0a871ae2e91893de`.
- CHUNK 8: DONE — parts A, B and C complete.
- #5 COMPLETE — 8 chunks across 3 documented sessions. No schema or dependency changes.
- NEXT FEATURE: #6 Manga pause/resume (begin only after user review in a new session).

- PRIOR SESSION NOTE: Earlier rough size estimate treated the whole reference PlayerViewModel delta as one port (>500 lines); this session decomposes the verified gaps and does not port the full file.

## 6. Per-item Manga pause/resume
- STATUS: DONE
- SUMMARY: 4 chunks (A, B, C, D) across 4 implementation sessions. Independent pause state and backward-compatible persistence; scheduler gating and cancellation; queue UI and supervised WorkManager lifecycle; focused JVM tests and lifecycle-policy coverage. No RustCoreEngine, schema, dependency, CI, or workflow changes.
- REFERENCE FILES: `DownloadWorkerSupervision.kt`, `MangaDownloadSchedulingPolicy.kt`, `MangaDownloader.kt`, `MangaDownloadJob.kt`, `MangaDownloadStore.kt`, `model/MangaDownload.kt`, and Manga queue UI.
- REFERENCE BEHAVIOR: `MangaDownload.isPaused` is a separate per-item state with `pausedFlow`; it is persisted in `MangaDownloadStore`. The scheduler excludes paused items, cancels an active item when its pause flag changes, and restarts it from QUEUE on resume. The queue UI exposes item-level Pause/Resume.
- MASTER SYMBOL CHECK: Master has the Rust-backed `selectActiveDownloadIndices(sourceIds, statuses, ...)`, but Rust is only the active-index selector; Kotlin still owns queue orchestration and download jobs. The selector consumes status values and can be adapted by projecting paused items to a non-runnable status, without changing the Rust API. Master already has queue-item Pause/Resume menu actions, but currently overloads ERROR as the pause marker; `MangaDownload` has no independent paused state/flow, and the store persists status only.
- ARCHITECTURE ASSESSMENT: PARTIAL / ADAPTABLE. The earlier scheduler-conflict assessment was too broad. Reference source-worker scheduling differs from master's Rust-assisted active-index selection, and master has a simpler WorkManager lifecycle, but neither requires replacing the downloader or RustCoreEngine. Adapt pause signaling and worker supervision around the existing Kotlin queue/job lifecycle. Preserve ERROR as a genuine failure state.
- GAP TABLE:
  | Gap | Type | Est. size |
  |---|---|---:|
  | Independent per-item paused state + observable flow | model | ~20-35 lines |
  | Persist/restore paused flag with backward-compatible default | store | ~15-25 lines |
  | Scheduler gate, active-job cancellation, and selection wake-up | downloader logic | ~55-90 lines |
  | Safe start/resume and WorkManager worker supervision adaptation | lifecycle | ~60-100 lines |
  | Manager/ViewModel/UI wiring; distinguish paused from failed in menu and status presentation | API/UI | ~35-65 lines |
  | Focused scheduling, persistence and supervision tests | tests | ~70-120 lines |
- SCHEMA_CHANGE_NEEDED: no. Existing SharedPreferences queue records can add an optional `isPaused=false` serialized field; old records remain readable.
- DEPENDENCY_NEEDED: no. Existing Kotlin coroutines and WorkManager are sufficient.
- CHUNK PLAN: Part A — model + persisted paused state; Part B — scheduler gating and active-job cancellation; Part C — manager/UI wiring and safe worker supervision; Part D — focused tests and lifecycle audit.
- PART A: DONE — added independent `MangaDownload.isPaused` state backed by a transient `MutableStateFlow` and exposed as `pausedFlow`. Added `isPaused: Boolean = false` to the SharedPreferences JSON queue record, serialized current state and restored it onto each item. Older records without the field decode as false; no migration or schema change.
- PART B: DONE — added live scheduler selection input from every queued item's `pausedFlow`; paused items are projected to ERROR only in the temporary status array passed to RustCoreEngine, leaving their real status and Rust code unchanged. Pause/resume APIs update the independent flag, reset a downloading item to QUEUE, persist the resumable state, and wake the selector. The active-job collector now cancels and joins jobs removed from selection; a paused cancellation has a final safety reset to QUEUE and persists that state. Existing temporary chapter/page files are retained; the next attempt removes unfinished `.tmp` files and reuses completed page files.
- PART C: DONE — manager exposes per-item pause/resume and routes resume through supervised worker start. The existing manga queue row overflow menu now calls the real pause/resume API; paused rows display a dimmed “Paused” suffix, while genuine ERROR rows retain their retry action. Worker startup waits for queue restoration, ignores paused items when deciding whether it can start, and uses a lease-based WorkManager supervisor so resume during worker shutdown is adopted or schedules a replacement. Pausing the final runnable item lets the worker wind down; resume starts it again. Queue membership and terminal-state checks make stale/deleted/completed/failed item actions no-ops. Commits: `d82c9ff6e61d271bf07114c3b6091b848ee02873`, `4657cedb930a1f1ad9fd6b4dc39e1f7fe514b046`.
- PART D: DONE — added 12 focused JVM tests across 3 files for pause-state JSON round-trip and legacy default, scheduler projection/resume eligibility, active-pause cancellation returning to QUEUE, worker lease adoption/release races, stale/deleted/completed/failed action guards, final-item worker wind-down, and completed-page reuse versus temporary-file cleanup. Extracted the pure pause/scheduler/file decisions used by MangaDownloader into `MangaDownloadPausePolicy.kt`; exposed the serialized queue record internally for direct codec tests. Tests not run (no local runner); no device-only tests added.
- #6 FEATURE COMMITS: `6a89d6db2e935b92f0d009844c3532bae9618daa` (Part D tests), `ac40e38d5993225d09a73d93bd7dad66058957f7` (final-item wind-down coverage).
- #6 COMPLETE — 4 chunks (A, B, C, D) across 4 implementation sessions.


## 7. Download queue sorting
- STATUS: DONE
- SUMMARY: Chunks 2, 3 and 4 implemented; Chunk 1 (enum and persisted preference) was already present.
- VERDICT: CHUNKABLE — full adaptation is required: retain master's adapter/header queue architecture while adding the reference's persisted four-mode sort behavior and replacing the old sort option set.
- REFERENCE FILES: `domain/src/main/java/tachiyomi/domain/download/service/DownloadPreferences.kt`, `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadsTab.kt`, Anime/Manga queue ViewModels.
- MASTER ARCHITECTURE: the current queue is grouped by source and rendered through Anime/Manga RecyclerView adapters. Each ViewModel exposes `reorderQueue(selector, reverse)`, which sorts within each source header and persists the flattened order through the download manager. Preserve this structure; do not port the reference's Compose grouped StateFlow architecture.
- GAP TABLE:
  | Gap | Type | Est. size |
  |---|---|---:|
  | `DownloadQueueSort` enum (ADDED_TIME, TITLE, SIZE, PROGRESS) | Model | ~20 lines |
  | `pref_download_queue_sort` preference, default ADDED_TIME | Pref | ~10 lines |
  | ViewModels: apply selected mode to queue emission/reordering (Anime + Manga) | VM | ~40–80 lines each |
  | Replace old sort menu options with the persisted four-mode selector | UI | ~30–60 lines |
  | Remove/retire old upload-date and chapter-number menu paths after selector replacement | Cleanup | ~10–30 lines |
  | Focused sorting/preference behavior tests | Tests | ~50–100 lines |
- EXISTING MODEL/PREFERENCE CHECK: both are already present on master-copy at the assessment base. `DownloadPreferences.kt` defines `DownloadQueueSort { ADDED_TIME, TITLE, SIZE, PROGRESS }` and `downloadQueueSort: Preference<String>` using key `pref_download_queue_sort`, default `ADDED_TIME.name`. The same enum, key and default exist in reference. No duplicate enum, preference or migration should be added.
- CURRENT VIEWMODEL GAP: the current adapter ViewModels do not inject/use `DownloadPreferences` or automatically apply the persisted mode. They expose generic per-header `reorderQueue` helpers only. Reference ViewModels apply the four modes, including Manga SIZE as `pages?.size ?: 0` descending (number of pages in the queued chapter, not bytes); TITLE compares the manga title, PROGRESS compares progress, and ADDED_TIME preserves queue order.
- CURRENT UI GAP: resolved in Chunk 3. `DownloadsTab.kt` now exposes the persisted four-mode selector in the existing app-bar sort dropdown for both Anime and Manga. The selected preference is shown in the submenu heading; choosing ADDED_TIME, TITLE, SIZE or PROGRESS updates `pref_download_queue_sort`. Legacy upload-date and episode/chapter-number paths were removed.
- SCHEMA_CHANGE_NEEDED: no. Existing preference is already persisted; no migration is needed because the same key and default are present.
- DEPENDENCY_NEEDED: no.
- ARCHITECTURE_CONFLICT: none blocking. Retain adapter/header grouping and manager queue persistence; apply each comparator inside each source header and preserve drag/manual reorder behavior.
- ESTIMATE: 3–5 chunks.
- CHUNK PLAN: Chunk 1 — verify/retain the existing enum and persisted preference (already satisfied at the assessment base; no duplicate source change). Chunk 2 — wire persisted four-mode sorting into both ViewModels and queue updates. Chunk 3 — replace the UI sort menus with the four-mode selector. Chunk 4 — focused sorting/preference tests and final manual-reorder regression coverage.
- CHUNK 1: ALREADY PRESENT at base `0c33fbf1`; no code change or feature commit was warranted for duplicate declarations. The enum, preference key and ADDED_TIME default were verified directly.
- CHUNK 2: DONE — injected `DownloadPreferences` into both adapter ViewModels and combined each manager queue flow with `downloadQueueSort.changes()` (seeded from the persisted value). Both queues now sort within their existing source headers and update live when the preference changes. ADDED_TIME preserves manager order; TITLE is lowercase ascending; Manga SIZE is page count descending; Anime SIZE is the last reported transfer content length descending; PROGRESS is percentage descending. Manual drag/move/reorder resets the preference to ADDED_TIME, matching reference behavior. AnimeDownload now retains the reported content length for SIZE sorting; unknown sizes are treated as zero. No UI menu paths were removed. Feature commit: `4e2e1b71c2c793a4188ec331419c228f1d6500b9`; import cleanup: `b21a7cba07ed5b6e13bf0c53128ef7acbcf00a61`.
- CHUNK 2 NOTE: Reference Anime SIZE uses `transfer?.totalBytes ?: 0L`; this older branch has no transfer object, so the existing `ProgressListener.update(bytesRead, contentLength, done)` callback now retains `contentLength` as `totalBytes`, preserving the same meaning without importing the newer transfer model.
- CHUNK 3: DONE — replaced the Anime and Manga legacy upload-date / episode-chapter-number sort menus in `DownloadsTab.kt` with the four persisted modes. The existing app-bar sort dropdown is retained; its submenu heading displays the currently selected localized mode, and each option writes `downloadQueueSort`. Labels reused: `download_sort_added_time`, `download_sort_title`, `download_sort_size`, `download_sort_progress`. Removed the redundant UI-side `LaunchedEffect` reorder path so ViewModel preference observation remains the single live sort source; manual reorder continues to reset ADDED_TIME in the ViewModels. Commits: `cc15d84642942ac99e2771c4edfc25d7d8ea08db` (selector replacement), `0be2be5a41b83b6f685cb4c4cf76c3669d681b75` (obsolete import cleanup). No ViewModel sort logic changed.
- CHUNK 4: DONE — added 8 pure-function comparator tests in `app/src/test/java/eu/kanade/tachiyomi/data/download/DownloadQueueSortHelperTest.kt` for both queue item types, covering ADDED_TIME, TITLE, SIZE (including missing values), PROGRESS, empty/single lists and stable ties.
- CHUNK 4 SCOPE NOTE: Comparator helpers covered by pure unit tests via `DownloadQueueSortHelperTest`. ViewModel StateFlow integration tests and DownloadsTab UI selector tests deliberately not written — no test surface exists for them in master-copy (would need new test infrastructure). Reference has no sort test pattern to mirror. All other coverage is from chunk 2 (live-update + comparator verification by the assessment report) and chunk 3 (UI manual verification).
- ASSESSMENT UPDATE: corrected the earlier one-chunk assessment; full persisted-sort adaptation is 4 chunks.

- TESTS: 8 pure comparator tests via extracted `DownloadQueueSortHelper`.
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

## 10. Downloads Library
- STATUS: PARTIAL — planned implementation complete; 2 infrastructure blockers remain (downloaded-item Cast dispatch and in-app mini-player).
- ASSESSMENT: REFERENCE CONFIRMED — commit `85860370f877d94df105f39841d30c4cce63a84a` contains a complete Downloads Library: catalog screen, per-title detail screen, ViewModel, controllers, batch actions, Anime/Manga discovery adapters, file metadata helpers, presentation components, and navigation routes. The previous skip reason ("missing screen and viewmodel") is superseded and incorrect.
- REFERENCE ENTRY: Downloads queue tab > Anime or Manga app-bar overflow > Downloads Library. The reference routes to `DownloadedTitlesScreen(anime = true/false)`; title cards open `DownloadedTitleScreen(anime, id)`.
- EXISTING MASTER FOUNDATION: `DownloadCatalog`, `DownloadVolume`, `DownloadedTitle`, `DownloadedTitleDetails`, `DownloadedItem`, `DownloadedFiles`, `DownloadedFile`, and `DownloadsState` already exist. Shared helpers already present: `DownloadVisibility`, `DownloadPlayback`, `DownloadStorageUsage`, `DownloadedTitleFilters`, `DownloadedItemFilters`, `DownloadedItemProgress`, `DownloadMediaFormat`, and `LargestDownloads`. Existing low-level file inspection and metadata readers: `DownloadedFiles.kt`, `DownloadedVideoMetadata.kt`, and `MatroskaMetadata.kt`; file/metadata/domain tests also exist.
- EXISTING INFRASTRUCTURE: both `AnimeDownloadCache` / `MangaDownloadCache` and both `AnimeDownloadProvider` / `MangaDownloadProvider` exist. They already index the download root and expose item counts, cache changes, disk checks, refresh, title directories, and valid episode/chapter directory names. They do not expose the reference `awaitIndex()` API; chunk 1 adapts using the cache change stream. The download directory scheme is `<root>/<source>/<title>/<item>`.
- REFERENCE DISCOVERY RULES: include titles with a positive cached download count; resolve the title folder through the matching provider; reconcile each database episode/chapter against the cache and provider's valid directory names. Ignore temporary `*_tmp` entries and unrelated files. Anime recognizes MP4/MKV files and folder-based episodes; Manga recognizes CBZ archives and folder-based chapters. Detailed inspection counts folder contents, finds video/page URIs, page counts and timestamps. Hidden-category titles are excluded; Anime season parent IDs are checked too.
- GAP TABLE:
  | Gap | Type | Est. size |
  |---|---|---:|
  | Shared `DownloadedMedia` contract + `DownloadedAnime` / `DownloadedManga` index/detail adapters; map DB titles to cache/provider folders | Data adapters | ~300–500 lines |
  | Hidden-category query bridge (`getHiddenAnimeIds`, `getHiddenMangaIds`) and Flow adapters | SQL/query + data | ~30–60 lines |
  | `DownloadedTitlesViewModel`: catalog/detail flows, index refresh/error state, storage measurement, metadata/page-count caches, thumbnail access | VM | ~300–450 lines |
  | Thumbnail cache and external-player playlist helper | Media utilities | ~150–250 lines |
  | Catalog screen/controller and catalog presentation (tabs, search, sorting/filtering, grid, storage card/sheet, selection/delete) | UI | ~650–950 lines |
  | Per-title detail screen/controller and detail presentation (hero, synopsis, item rows, filters, metadata, empty/error states) | UI | ~650–950 lines |
  | Row and batch actions (open/play/resume, cast, read/seen, bookmark, selection, delete, missing-file refresh/error handling) | Actions | ~200–350 lines |
  | Navigation wrappers + Downloads queue overflow entry for Anime and Manga | Nav | ~50–100 lines |
  | Focused tests for adapters, file edge cases, actions and integration seams | Tests | ~150–300 lines |
- MODEL GAP: no separate downloaded-video/anime/manga model port is needed. The reference uses `DownloadedTitle`, `DownloadedItem`, `DownloadedTitleDetails`, `DownloadedFile(s)`, and `DownloadCatalog`; those shared models are already present in master-copy.
- SQL / SCHEMA: no new table or schema migration is required. The category table already has its `hidden` flag and the existing `DownloadVisibility` helper already handles hidden IDs/Anime parent IDs. However, the current SQL query files do not expose the reference's `getHiddenAnimeIds` / `getHiddenMangaIds` queries, so add query definitions only; no schema change.
- DEPENDENCIES: no new external dependency identified. Current version catalog already includes Compose, lifecycle/ViewModel, Metro injection, UniFile, archive reader, Coil, coroutines, media APIs, Cast, MockK and JUnit used by the reference feature.
- ARCHITECTURE CONFLICT: moderate, manageable. Reference navigation uses Navigation 3 (`DownloadedTitlesRoute`, `DownloadedTitleRoute`, `AppNavGraph`); master-copy uses Voyager `Screen` / `Navigator` (`eu.kanade.presentation.util.Screen`). Port screen behavior but implement Voyager screen wrappers and push them from the existing `DownloadsTab` Anime/Manga overflow menus. Current queue menus do not yet expose Downloads Library. Preserve the existing cache/provider APIs and adapt rather than replacing the download directory/index architecture.
- REFERENCE COMPONENT DELTA: reference has 78 library/presentation/test files; 23 corresponding files already exist in master-copy, leaving 55 reference paths absent. The missing set is mainly the 38 catalog/detail presentation components, 6 screen/controller/ViewModel files, 6 media adapter/support files, and one external-playlist test. Existing file readers, shared models, domain helpers and their tests should be reused rather than duplicated.
- ESTIMATE: 8 chunks. Chunk boundaries should keep the data layer independently reviewable before UI exposure.
- PROPOSED CHUNK ORDER: (1) Anime/Manga media adapters + hidden-category query bridge; (2) ViewModel catalog/detail flows and folder-size measurement; (3) thumbnail and media metadata integration; (4) catalog screen/controller and catalog components; (5) title-detail screen/controller and detail components; (6) row/batch action integrations (playback, cast, read/seen, bookmark, delete); (7) Voyager navigation wrappers + Anime/Manga queue overflow entry; (8) focused tests, integration review and polish.
- CHUNK 1: DONE — added the shared `DownloadedMedia` contract, Anime/Manga index and detail adapters, and hidden-category ID Flow bridge. Added `getHiddenAnimeIds` / `getHiddenMangaIds` SELECTs only; no schema or migration changes. Adapters reuse existing caches, providers, repositories, status interactors, and file reader. The current cache does not expose the reference `awaitIndex()`; adapters use the cache change stream around `invalidateCache()` instead. No cache/provider/file-reader implementation was modified.
- CHUNK 1 COMMITS: `95689d87cf03f23a5106550e58dacc96a03d11cb` (feature); `3926ad01515cfbb90d6f622f248f86d5a289ca04` (API alignment); `9411b541e1dbdb4354a2f6adf58247e15d287fdc` (Manga on-disk verification); `8b6851f0e83d5a9d0221948f47fcd8ac8fe71d14` (Manga DAO query alignment).
- CHUNK 2: DONE — added `DownloadedTitlesViewModel` with separate Anime/Manga catalog StateFlows, per-title detail StateFlows (bounded three-title LRU), retry/error state, indexing/refresh delegates, and download-volume information. Catalog discovery is driven by the adapters' title flows, which already react to download-cache changes. Folder size is measured through `DownloadedMedia.readFiles(includeDetails = false)`, summing supported standalone files and files within item directories; results are cached by folder URI and download count, and unreadable folders keep an unknown size. Search/sort remain presentation concerns, matching the reference.
- CHUNK 2 COMMIT: `206b57f625aef7734e42f3bf1a7d98b1d67421be` (ViewModel implementation); `106eb9e5013885f2b9dbfb17c72d6a1bf8013cf8` (cleanup and queue record).
- CHUNK 3: DONE — added a bounded disk thumbnail cache for downloaded MP4/MKV videos and CBZ archives, plus ViewModel accessors for cached/generated previews and existing duration/video-metadata readers. Added an external-player intent/playlist utility that preserves content URIs, bridges file URIs through the existing FileProvider, grants read access to every playlist entry, and emits M3U8 duration/title metadata. No screens, Voyager wiring, manifest, provider-path, or existing Coil configuration changes.
- CHUNK 3 COMMIT: `0e1f9c0292f76adb29b70e48c5b38bd54430d628`.
- CHUNK 4 PART A1: DONE — added the Downloads Library Voyager screen and Anime/Manga queue overflow entries. Catalog consumes the existing Anime/Manga StateFlows, loads title covers through Coil, supports title/source search and title/recent/size/count sorting, shows the storage summary, and handles loading/empty/error/retry states. Feature commit: `4a149d13fa294398a5d6f6554dff141fa1bd8e13`; layout fix: `ea6e0820dc80c3ee13bc0c66eb02f5a4cbfa26ba`.
- CHUNK 4 PART A2: DONE — catalog refinements split into A2a–A2d.
- CHUNK 4 PART A2a: DONE — added an In library membership filter and a source dropdown populated from the catalog's distinct sources; both filters are applied through the existing `filterAndSortTitles` helper. Commit: `4f529e506b11bca4619d9b329cca2a47accf053b`; follow-up added the explicit Not in library state: `39db42fa9fc7feff74e6b1f36b5ad30f5b2c98c2`.
- CHUNK 4 PART A2b: DONE — added a horizontal featured-downloads carousel above the storage summary when the search query is blank. It uses the five highest-download-count titles from the current catalog and their existing Coil cover sources. Commit: `d244e35815ac0daa9b11b56b50f07bd86150b7e4`; follow-up import fix: `7fd881aafc721c36db6eddc06a6ddf214b686766`.
- CHUNK 4 PART A2c: DONE — tapping the catalog storage summary opens a dismissable Material 3 bottom sheet. It shows downloads, other used space, free space, storage path, and the largest measured title downloads (reference `largestDownloads` policy: all titles at about 900 MB or more, otherwise the three largest). Reuses catalog folder-size values, `storageUsage`, and `largestDownloads`; no new ViewModel state. Commits: `04e5c827f059ab1708e14d6d706435f7c645198a`; follow-up to use the reference largest-title breakdown: `eec0dabc56e2556ca29979b33b86855ab824e0b6`.
- CHUNK 4 PART A2d: DONE — long-press a title card to enter selection; tap cards/checkboxes to toggle; Back, Cancel, or the top-bar back arrow clears selection. The top bar shows the selected-title count and Delete action; confirmation explicitly warns that files are permanently removed. ViewModel wrappers resolve all downloaded episode/chapter IDs and delegate to the existing adapters/managers for both Anime and Manga. Reference managers delete item directories from disk, remove matching queued downloads, and update cache entries after successful deletion; no trash/catalog-only behavior. ViewModel commit: `31d38eb70b7daf25086ac8fa60bd376831104778`; UI commit: `e4130c4d946290612df063efd3e470eeb346558e`.
- CHUNK 4 PART B1: DONE — added Voyager `DownloadedTitleDetailScreen(anime, titleId)` using the existing `details(anime, id)` StateFlow. The screen renders loading/error/missing-title/empty states, cover/title/source/total bytes/item count, optional synopsis/genres, and downloaded episode/chapter rows with thumbnail, name, file size, duration (Anime), scanlator, and completion/in-progress status. Catalog and featured-card taps now push the detail route; selection-mode taps retain their existing toggle behavior. Row actions and title-level actions remain in PART B2.
- CHUNK 4 PART B2a: DONE — confirmed existing per-row open/play, status toggle, bookmark toggle, and permanent-delete confirmation flows; added the reference per-item Details menu action and metadata bottom sheet. The sheet shows status/bookmark, file name/size/path/format/modified time, Manga page count, and available Anime video/audio codec, bitrate, resolution, frame-rate, and track metadata. Uses the existing `DownloadedFile` model and `videoMetadata()` cache; no schema changes.
- CHUNK 4 PART B2b: DONE — completion and bookmark setters already existed in both media adapters and ViewModel wrappers. The detail StateFlow combines live episode/chapter repository flows, so the UI re-emits updated completion/bookmark state after writes; no new setters or schema changes were needed.
- CHUNK 4 PART B2c: PARTIAL — added title-level Resume/Play-next using the existing `nextItem()` policy, Delete finished/Delete all, and item filters/sort. Completed the remaining feasible batch and internal-playback gaps: selected rows can now be marked unfinished; title action marks every downloaded row unfinished; Anime supports Play selected internally and Play all internally by passing downloaded file URIs to the existing MPV local-file playlist intent. These actions reuse `setFinished()`, disk checks, `PlayerActivity.newFileIntent(queue=...)`, and its existing MPV/Rust-backed local queue; no player queue infrastructure was added. Commits: `9ecd92eec41c073a02acfe47c70ef4926c6a4df0` (batch mark unfinished); `fe68aebd5a689a8e5045cf95f1e9a6efa998cfd1` (internal multi-item queue).
- CHUNK 4 PART B2c BLOCKERS: Cast infrastructure exists (`CastManager`, Google Cast integration, and the existing `DownloadedTitlesViewModel.castDownloads()` resolver), but the current CastManager's media-load path is tied to a `PlayerActivity`/active `PlayerViewModel` and has no callable downloaded-item queue dispatch API for this Voyager detail screen. Do not add a new Cast dispatch framework in this chunk; mark downloaded-item Cast row/batch actions BLOCKED_NEEDS_INFRASTRUCTURE pending a small activity-independent Cast queue entry point. Mini-player infrastructure was not found in the checked player/activity/main-screen paths; PiP and Cast controls are not an in-app mini-player. Mark mini-player activation BLOCKED_NEEDS_INFRASTRUCTURE pending an app-level mini-player overlay/controller.
- CHUNK 4 PART B2c FINAL: PARTIAL — implemented batch Mark unfinished and internal multi-item Anime playback; Cast downloaded-item actions and mini-player remain explicitly blocked for the reasons above.
- #10 FINAL REVIEW: implementation work for the planned chunks is complete; overall status remains PARTIAL because the two explicitly tracked infrastructure blockers are not implemented. No #11 work started; stop for user review.

- ASSESSMENT NOTE: the original gap assessment was read-only; implementation is now proceeding in the documented eight chunks.

## 11. Tracker redesign
- STATUS: READY_FOR_PORT
- VERDICT: CHUNKABLE — master already has the tracker workspace shell, local tracking store/coordinator, provider sync state, and TrackingScreenModel. The reference's missing catalog model and callback integration are bounded additions, not a replacement tracker architecture.
- REFERENCE FILES: `TrackerWorkspace.kt`, `TrackerDiscoverScreen.kt`, `TrackerProviderState.kt`, `ProviderMiniApps.kt`, `TrackingScreenModel.kt`, `data/discover/tracking/TrackerLibraryCoordinator.kt`.
- MASTER BASE: master has `TrackerWorkspace`, `TrackingScreenModel`, `ProviderMiniApps.kt`, `LocalTrackingStore`, `TrackerLibraryCoordinator`, provider capabilities and sync queue/conflict operations. It lacks `TrackerDiscoverScreen.kt` and `TrackerProviderState.kt`; workspace and provider mini-app UI do not expose catalog search/add.
- MINIMUM MODEL/GLUE: (1) add `TrackerCatalogItem` plus `TrackerCatalogSupport` and add-policy metadata in the tracking data layer; (2) add coordinator provider-capability mapping and `searchCatalog` / `addCatalogEntry` dispatch; (3) expose those operations from `TrackingScreenModel`; (4) pass the two suspend callbacks through `TrackerWorkspace` into `ProviderMiniAppRouter` and implement search/select/add UI in `ProviderMiniApps.kt`. The reference also adds the standalone discover screen and provider-state notice, which can be ported after callback plumbing.
- SCHEMA_CHANGE_NEEDED: no new local database schema identified for catalog search/add; catalog results are transient, while added entries use the existing local tracking store and pending-sync model.
- DEPENDENCY_NEEDED: no new external dependency identified.
- ARCHITECTURE_CONFLICT: low-to-moderate. Reuse the existing coordinator and screen model; adapt reference tracker IDs/capabilities to the current master provider set and ensure unsupported providers remain safely disabled. Do not replace existing offline-first tracking or sync/conflict behavior.
- ESTIMATE: 3–4 chunks — catalog model/policy + coordinator dispatch; screen-model wrappers; workspace/mini-app callback + search/add UI; standalone Discover/provider-state UI and focused tests.
- CHUNK PLAN: first chunk should add the catalog item/support models and pure capability/add-policy mapping only; do not change provider behavior until the mapping is reviewed.
- ASSESSMENT ONLY: no code changed; implementation waits for user review of APK result.

## Session queue summary
- DONE: 8 (#1, #2, #3, #4, #5, #6, #7, #8)
- PARTIAL: 1 (#10)
- READY_FOR_PORT: 1 (#11)
- DEFERRED: 0
- SKIPPED_FOR_NOW: 1 (#9)
- Session 2: #4, #5, #6 intentionally not retried; #7, #9, #10 and #11 initially skipped for architecture/size/dependency gaps.
- Parallel-branch reassessment: #7 is adapter-compatible and now IN_PROGRESS for the full persisted four-mode sort adaptation (3–5 chunks); #10 has a complete reference screen/ViewModel but needs 6–8 integration chunks; #11 needs bounded catalog models/coordinator/screen-model callbacks and 3–4 chunks. #10 and #11 remain READY_FOR_PORT; #9 remains skipped.
- Session 3: #4 pagination policy and paged data APIs completed; SQLDelight schema verified unchanged.
- Session 4: #4 Anime/Manga ViewModel pagination generation and stale-response protection completed.
- Session 5: #4 persisted grouping/collapse preferences and ViewModel state completed; date grouping added in both ViewModels. #5 and #6 remain deferred.
- Session 6: #4 collapsed-group headers and conditional item rendering in both History screens.
- Session 7: shared ContinueWatching row, per-type item derivation and top-of-list insertion completed.
- #5 assessment session: verified existing local URI resume persistence; identified helper/state/lifecycle gaps.
- #5 implementation session: Chunk 1 serialized episode progress saver integrated; no schema/dependency changes.
- #5 completion session: Chunk 8 Part C restored remembered audio/subtitle choices before defaults; #5 marked DONE. #6 intentionally left untouched for user review.
- #6 assessment session: re-read reference and master at 3aff92e1. Corrected the earlier over-broad Rust scheduler conflict: Rust only selects active queue indices; a per-item pause state can be adapted in Kotlin without a scheduler rewrite. Marked #6 IN_PROGRESS with a four-part gap plan; no code changed.
- #6 Part A session: added independent per-item paused state/flow and backward-compatible SharedPreferences JSON persistence. Scheduler, manager, UI and worker lifecycle unchanged.
- #6 Part B session: added scheduler pause gating, active-job cancellation/join, QUEUE restoration and partial-page reuse.
- #6 Part C session: completed manager/UI wiring and lease-based WorkManager supervision; final automatic-start supervision fix committed as `4657cedb`.
- #6 Part D session: added 12 focused JVM tests in 3 files, including final-item worker wind-down; #6 marked DONE. Tests not run.
