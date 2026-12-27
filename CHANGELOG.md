# Changelog

All notable changes to this project will be documented in this file.

The format is a modified version of [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
- `Added` - for new features.
- `Changed` - for changes in existing functionality.
- `Improved` - for enhancement or optimization in existing functionality.
- `Removed` - for now removed features.
- `Fixed` - for any bug fixes.
- `Other` - for technical stuff.

## [Unreleased]

### Fixed
- Home-screen CastManager instances now release discovery callbacks, session listeners, jobs, and multicast locks when their Compose owner is disposed.
- Discover cache files now use crash-safe atomic replacement, and cache clearing is serialized with writes so interrupted saves cannot leave truncated JSON behind.
- Linked tracker metadata and Anime/Manga catalogue score fallbacks continue to tolerate adapter stub errors while propagating coroutine cancellation correctly.
- Hikka, MangaBaka and Trakt account imports now isolate adapter stub failures per provider instead of aborting the complete import.
- Discover's Airing "My library" loader now ignores stale completions and cannot clear a replacement request's job state.
- Discover's full refresh now cancels superseded feed and airing requests and starts fresh requests after cache preload completes.
- Home and Discover refreshes now reject stale airing/tracker cache completions, and tracker-library imports propagate cancellation through best-effort status/score mapping.
- Discover cache operations now propagate coroutine cancellation instead of swallowing it as a cache miss or best-effort failure.
- Discover cache size is now calculated on IO instead of during Settings > Data composition, avoiding a recursive filesystem walk on the main thread.
- TrackingScreenModel now uses the AppGraph-provided Context, and DiscoverCacheStore/DiscoverPreferences are app-scoped Metro bindings so the tracker screen can be constructed.
- Discover cache directory creation is deferred from service construction to IO-dispatched cache writes, avoiding filesystem work during Home ViewModel creation.
- Discover's cache-first recommendations and airing loads are no longer cancelled and restarted by duplicate screen-entry requests; only the personalized rail is explicitly loaded by the screen.
- Changing the Use MPV user files preference now triggers an IO-backed refresh immediately; a forced refresh requested during an active copy is queued instead of being silently discarded.
- Fixed release Kotlin compilation blockers in Application startup, Manga screen scope, tracker persistence callback typing, SyncYomi cancellation handling, Simkl parsing, Home feed helper typing, and player integration imports.
- Manga History reset, restore, cleanup, purge and upsert operations now await their SQLDelight async writes instead of silently dropping unawaited database operations.
- Completed Anime and Manga downloads no longer expose Resume after a pause/completion race, and downloader entry points reject attempts to requeue completed items.
- Superseded tracker feed and detail requests now propagate coroutine cancellation instead of publishing empty or stale fallback results. Tracker API Result fallbacks also rethrow cancellation failures.
- Anime and Manga History now discard pagination responses from superseded search/sort generations, reset appended pages when the query changes, and rethrow canceled page loads; Anime History repository mutations also preserve coroutine cancellation.
- Tracker sync now keeps Anime and Manga delayed progress in separate preference queues.
- Anime tracker progress now follows Manga retry behavior: failed online refresh/update writes are queued for delayed retry, while coroutine cancellation is propagated without scheduling a retry. Legacy shared entries are migrated only when the track ID belongs to exactly one media database, and successful sync cleanup cannot erase newer queued progress.
- The player now handles external VIEW/SEND/SEND_MULTIPLE media intents, retains persistable document read grants, and validates stream URLs, subtitles, playlist entries, and request headers before playback. Starting a network stream now cancels pending Anime episode/hoster transitions and pauses the previous item, preventing late hoster results from replacing the requested stream. Stream handoffs also clear the prior playback-start marker before the new URI can receive a saved resume position.
- Local video Recents now retains SAF-picked files that are not indexed by MediaStore, including when the library is otherwise empty; Recents and saved playlists remain visible without MediaStore permission.

### Fixed
- Saved network connections now refresh the encrypted backup before primary writes and mark it authoritative during fallback recovery, preventing stale primary or backup snapshots from replacing newer data; malformed primary JSON also falls back while a valid empty primary list preserves intentional deletion.
- Generic linked Anime/Manga tracker updates now map planning, paused, dropped, and repeating states only when the provider exposes those native statuses; unsupported states become permanent sync failures instead of silently retaining the previous provider status.


### Fixed
- Tracker sync conflict detection now includes remote start/finish date edits; keeping local refreshes the date baseline, accepting remote applies dates locally and rebases other provider queues/conflicts, and the conflict card shows differing dates.


### Added
- Tracker provider Home: rename the active-title feed to “In progress” and sort it alphabetically instead of presenting the most recently synced title as a continue-watching/reading recommendation.

- Tracker provider Discover: search the active provider's real anime/manga catalogue, inspect available metadata, and add titles through that provider's existing bind API before recording the confirmed link locally.
- Tracker provider Discover: gate catalogue search and account-add actions by verified adapter capabilities; Trakt remains searchable but cannot expose a fake add-to-library action, and server adapters without catalogue APIs remain explicitly unsupported.
- Tracker provider Home: add Recently changed (based on local modification time), Top rated (when scores exist), and Recently completed sections from imported provider-account data; remove the oversized AniList hero surface.
- Tracker provider workspaces: add in-context decrement, increment, and mark-complete actions to linked-title details; use the local entry's unit total when provider metadata omits it.

- Tracker: surface connected, disconnected, empty, cached-offline, and sync-error states in provider workspaces; preserve cached lists when a provider is disconnected.

- Added SQL-backed History pagination for Anime and Manga chronological views. The list loads 200 entries per page as the user scrolls; inline search is applied in the database query so matches beyond the first page can be found.
- Added opt-in 30/60/90-day History auto-cleanup for Anime and Manga. Enabling requires an explicit confirmation; cleanup runs when the corresponding History screen opens, removes active history rows older than the selected retention window, and permanently purges previously deleted rows once they exceed that same retention window.
- Added a database-backed Recently deleted recovery area for manually removed Anime and Manga History entries. Restoring an entry clears its deleted marker and returns it to the active History list; downloaded media and Library membership are untouched.
- Added SQL-aggregated weekly/monthly History insights: Anime episode counts with clearly labelled estimated episode runtime, and Manga chapter counts with recorded reading duration. The summary scrolls away with the History list.

- Added a persisted Anime/Manga History row-tap preference: open entry details (default) or resume the latest episode/chapter. The explicit Resume action remains available in the row action sheet.

- Add persisted Day / Week / Month grouping to Anime and Manga History, with period-aware section selection.

- Library: play/read card icons now use the loaded thumbnail's vibrant/dominant palette color with a luminance-based black/white glyph; missing or failed covers retain the theme primary-container color.

- Browse/Sources: search by name/language, sort menu with persistence, section counts, collapsible sections.
- Download queue: queue settings dialog for retry count, notification visibility, and queue sorting; the Download settings screen exposes concurrency, speed limit, Wi-Fi-only, auto-delete-after-read, and read-ahead preferences. Anime queue retry and retry-with-another-video actions; Anime/Manga queue-wide pause/resume; notification gating, persistent sorting, and confirmed clear controls.
- Network Stream: Local Network connections (SMB/FTP/WebDAV) with encrypted credentials, connection manager, remote folder browsing, and direct playback via mpv URL schemes.
- More → Play Video File: Blacklist selection action — exclude selected videos from the library; manage the blacklist from the More menu.
- More → Play Video File: Play selection action — play one or more selected local videos as a queue in library order.
- More → Play Video File: local playback now restores saved positions when resume playback is enabled, saves progress periodically and on pause/playlist changes, and removes stale resume points when a video completes.
- More → Play Video File: Info selection action — view file details for the first selected local video.
- More → Play Video File: Share selection action — share one or more selected local videos via Android's share sheet.
- Appearance settings: new Blur intensity slider controlling backdrop blur strength in Frosted Glass mode (0–32 dp, default 16).

- Player: add an explicit local-file intent that packages a content URI and optional playlist through the shared player request envelope for direct playback.
- Player: add an accessible hold-for-2× button that temporarily applies double speed and restores the exact previous speed on release or cancellation; the expanded/compact speed indicator follows the persisted display preference, and the speed HUD can lock/unlock horizontal speed gestures.

- **SAF file sharing**: Add selected-file sharing through Android Sharesheet, including multi-file streams, provider MIME resolution, and temporary read grants. Folders are excluded from file sharing.

- **Anime4K shader foundation for the MPV player**: Added an internal Anime4K shader catalog/manager and all 22 catalog-required GLSL assets for CNN restoration/upscaling, denoise/deblur, highlight clamping, downscale preprocessing, darken, and thin passes, with the upstream MIT license. Catalog initialization now rejects missing/duplicate assets and invalid preset references. The manager can compose/apply shader chains to an MPV handle, but it is not yet wired to player settings or the playback lifecycle; there is no user-facing preset control. Actual rendering remains dependent on renderer/device support.
- **Provider storyboard seek previews**: Load source-provided tile metadata, prefetch the first two tiles, fetch additional tiles on demand while seeking, crop the matching tile, and retain a small three-entry bitmap cache. Superseded tile-fetch jobs are cancelled; the last rendered preview remains visible while a replacement tile is unavailable. This path uses provider storyboard tiles rather than extracting frames from the playing video.
- **Tracker synchronization recovery**: Added provider-level recovery for failed syncs, queued-edit visibility, actionable conflict resolution, remote conflict detection, conflict refresh/clearing, and Trakt watchlist import.

- **mpvEx M3 Expressive Player UI Port**: Completely overhauled the video player HUD to match the Material 3 Expressive design from [mpvEx](https://github.com/marlboro-advance/mpvEx).
  - `ControlsSurface` circular/pill button system with optional frosted glass background (`LocalHidePlayerButtonsBackground`)
  - `ControlsGroup` for automatic spacing of related circular controls
  - `FilledControlsButton` for high-emphasis primary actions
  - Animated squiggly / standard / thick `MpvExSeekbar` with Canvas-drawn wavy sine-wave, A-B loop gold markers, chapter dots, and detached vertical pill thumb
  - `SeekbarWithTimers` wiring new seekbar with Monospace `VideoTimer`
  
  - Gesture speed overlay: the existing `SpeedSlider` appears during horizontal speed adjustment and displays the current playback-speed value.
  
  
  - Monospace title pill + `basicMarquee` chapter pill in `CurrentChapter` and `TopLeftPlayerControls`
  - Circular back button in `TopLeftPlayerControls`
  - Decoder badge pill + quick-cycle tap in `TopRightPlayerControls`
  - Autoplay switch + Cast/Audio/Subtitle/Quality/More as individual circular buttons in `TopRightPlayerControls`
  - 56dp Prev/Next + 64dp Play/Pause circular buttons with `CircularProgressIndicator` loading state in `MiddlePlayerControls`
  - Scrollable bottom-left row: Lock, ScreenRotation, Speed pill, Repeat, A-B text pill, CurrentChapter
  - Frame Navigation expandable pill (`−1f | Camera | +1f`) in `BottomRightPlayerControls`
  - Slim 10dp rounded `BrightnessSlider` / `VolumeSlider` with `ControlsSurface` card wrapper
  - `SeekbarStyle` preference (`Wavy` / `Standard` / `Thick`) in `PlayerPreferences`
  - `hidePlayerButtonsBackground` ("Minimal HUD") preference in Player Settings, applied to shared player button surfaces
  - `MoreSheet` exposes a sleep-timer action with a Material time-picker/time-input dialog and start/cancel controls
  

- **Unified Frosted Glass & Spring Design System (`DS`)**: Added core `DS` tokens, specular glass surface modifiers (`glassSurface`, `glassIsland`, `glassBento`, `glassPill`, `playerFrostedGlass`), and shared-`MutableInteractionSource` bouncy press helpers (`bouncyPress`, `bouncyClickable`, `bouncyCombinedClickable`) inside `presentation-core` and re-exported in `:app`.
- **Frosted Dialogs (`AppAlertDialog`)**: Added a shared dialog wrapper using the bento radius, raised design-system surface, and dialog elevation; adopted by Browse source dialogs, History removal confirmations, Library entry-removal confirmation, and Updates deletion confirmation.
- **Native Rust Core Engine (`rust/animetail_core` & `RustCoreEngine`)**: Added Rust-backed title canonicalization, fuzzy relevance ranking, natural sorting, entry filtering, video aspect/gesture/A-B loop math, and storage path sanitization; the Android build packages `libanimetail_rust.so` for `arm64-v8a`. Kotlin parity helpers are used by host-JVM unit tests; Android startup requires the native library.





- Added settings to hide episode and chapter timestamps when extensions provide bad data



### Fixed
- Tracker catalogue discovery now respects each provider adapter's Anime/Manga support; unsupported media types no longer expose search or Add controls that would fail on selection.
- Anime downloads now remain in QUEUE when pausing the whole queue or the last runnable item; pause no longer marks interrupted transfers as failed, restored ERROR rows cannot be paused again as if active, and failed Anime/Manga rows cannot be resumed as if paused.
- Downloads: keep a real Manga transfer failure in ERROR when it races with an item pause; only a canceled paused transfer returns to QUEUE.
- Network Stream saved-connection fallback writes now clear stale primary values before activation, add/edit/delete UI state changes only after persistence succeeds, and diagnostic URLs redact sensitive query/fragment parameters as well as user-info; FTP credentials, paths, and remote filenames reject control characters before command construction.
- Player: prevent overlapping pointer/accessibility hold starts from replacing the original playback speed restored when the 2× hold ends.
- Download queue rows now expose per-item Pause/Resume for Anime and Manga; pause state survives app restarts, pausing one item leaves unrelated downloads running, and Manga rows display the paused state.
- Browse Sources sorting now changes visible section order (name, language, or a dedicated pinned-first section); search trims surrounding whitespace, and Anime/Manga/category collapse keys remain isolated while persisting through the shared preference.
- History: Anime/Manga latest-per-entity history selection now orders by timestamp and then chapter/episode ID, and recently deleted lists use deterministic ID tie-breakers; automatic cleanup also purges recently deleted records older than the selected retention period, while restore continues to preserve the original read/watch timestamp.
- Network Stream credentials are redacted from MPV logs, player errors, and diagnostic string representations; failed saved-password decryption now requires explicit re-entry or anonymous mode before a connection can be overwritten. SMB/FTP/WebDAV hosts and URI path/user-info components are validated and encoded.
- Fixed preference migration replay and key-collision handling: preserve current destinations, use deterministic first-writer behavior for colliding legacy keys, leave identity mappings untouched, retain legacy data for incompatible values/types, and commit removed-sort resets together.
- Fixed Manga chapter rows ignoring the persisted Show chapter timestamps setting; disabling it now hides only the timestamp while retaining progress and scanlator metadata.
- Fixed the player decoder badge wiring: show the active decoder in TopRightPlayerControls and cycle through Auto Copy, Auto, SW, HW, and HW+ on tap; long-press still opens More.
- Fixed SAF multi-file sharing MIME resolution: if any provider returns an unknown/blank MIME type, use `*/*` instead of narrowing the Sharesheet to the remaining known file types.
- Fixed SAF sharing to reuse the resolved MIME type when building ClipData; providers that throw during MIME lookup now reliably fall back to `*/*` without a second resolver query. The MediaStore multi-select share action now uses the same ClipData/read-grant path as SAF browsing.
- Fixed stale storyboard seek previews when switching videos: clear prior tile metadata/bitmap state, atomically reject late metadata/tile/bitmap publications with a fresh selection token (including A→B→A reuse of the same Video instance), and synchronize the three-entry bitmap cache across IO and UI access.
- Fixed a delayed storyboard metadata load capturing a newer video's shared selection token after waiting for playback readiness; each load now retains the token returned by its own video selection, so stale metadata cannot attach to a later selection.
- Fixed Network Stream's duplicated nested screen/form by consolidating it into one layout while retaining the local-file picker, stream headers/subtitles, reset action, and saved SMB/FTP/WebDAV connection browser.
- Fixed the Network Stream local-file picker requesting broad media/storage permissions before launching Android's OpenDocument SAF picker; the selected content URI already grants the app access.
- Improved Network Stream on phones by stacking the Reset action above the full-width saved SMB/FTP/WebDAV connection browser instead of constraining both in one horizontal row.
- Fixed Anime and Manga History paged search to include source-ID matches in the SQL predicates, so matching entries beyond the first 200 results remain discoverable.

### Other
- Tracker: added a provider-by-provider rebuild research and architecture baseline covering the seven core destinations, independent provider workspaces, API capability boundaries, offline-first contracts and implementation phases.

- Earlier iterations added a manual-only test APK workflow, recursive release APK artifact discovery, and Gradle compiler memory tuning. These changes were superseded when GitHub Actions workflows were removed; none of those CI jobs currently exist.

- T1 (EPUB metadata → Rust) is complete; this repository currently has no GitHub Actions workflows, so formatting and compilation are not automatically gated.

- Translations update from Hosted Weblate ([#3141](https://github.com/mihonapp/mihon/pull/3141), [#3222](https://github.com/mihonapp/mihon/pull/3222))
- Update aboutLibraries to v14.0.1
- Update kotlinx.serialization to v1.11.0
- Update moko.resources to v0.26.3
- Update Compose BOM to v2026.04.00
- Update Firebase BOM to v34.12.0


Imported upstream and prior-fork history (19 upstream-attributed entries plus one prior Animetail fork PR; these are inherited history, not new Animetail implementation claims):

- Add Category filtering for the Updates tab ([@MajorTanya](https://github.com/MajorTanya)) ([#3589](https://github.com/mihonapp/mihon/pull/3589))
- Add Category filtering for the Upcoming calendar ([@MajorTanya](https://github.com/MajorTanya)) ([#3607](https://github.com/mihonapp/mihon/pull/3607))
- Add Tokyo Night Theme ([@xMohnad](https://github.com/xMohnad)) ([#3502](https://github.com/mihonapp/mihon/pull/3502))
- Add support for `tachiyomix` 1.6 extensions ([@AntsyLich](https://github.com/AntsyLich))
- Add support for `tachiyomix` extension index format ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Add vertical chapter navigator for long strip mode ([@AntsyLich](https://github.com/AntsyLich)) ([#3377](https://github.com/mihonapp/mihon/pull/3377))
- Add option to open app settings from system settings ([@JFronny](https://github.com/JFronny)) ([#3180](https://github.com/mihonapp/mihon/pull/3180))
- MPV: Implement MpvConfig for file management and custom button setup ([#375](https://github.com/Dark25/animetail2/pull/375))
- Add dedicated "Support Us" screen ([@AntsyLich](https://github.com/AntsyLich)) ([#3200](https://github.com/mihonapp/mihon/pull/3200))
- One time popup asking for donation from long time users ([@AntsyLich](https://github.com/AntsyLich)) ([#3203](https://github.com/mihonapp/mihon/pull/3203))
- Added a description for the horizontal seek gesture setting ([@kenkoro](https://github.com/kenkoro)) ([#2224](https://github.com/aniyomiorg/aniyomi/pull/2224))
- Automatically remove downloads on Suwayomi after reading, configurable via extension settings ([@cpiber](https://github.com/cpiber)) ([#2673](https://github.com/mihonapp/mihon/pull/2673))
- Display author & artist name in MAL search results ([@MajorTanya](https://github.com/MajorTanya)) ([#2833](https://github.com/mihonapp/mihon/pull/2833))
- Add filter options to Updates tab ([@MajorTanya](https://github.com/MajorTanya)) ([#2851](https://github.com/mihonapp/mihon/pull/2851))
- Add bookmarked chapters to chapter download options ([@NarwhalHorns](https://github.com/NarwhalHorns)) ([#2891](https://github.com/mihonapp/mihon/pull/2891))
- Add `src:` prefix to search the library by source ID ([@MajorTanya](https://github.com/MajorTanya)) ([#2927](https://github.com/mihonapp/mihon/pull/2927))
  - Add `src:local` as a way to search for Local Source entries ([@MajorTanya](https://github.com/MajorTanya)) ([#2928](https://github.com/mihonapp/mihon/pull/2928))
- Add support for new parameters from ext lib 16 ([@quickdesh](https://github.com/quickdesh)) ([#1982](https://github.com/aniyomiorg/aniyomi/pull/1982))
- Add player settings to the main settings screen ([@jmir1](https://github.com/jmir1)) ([#2081](https://github.com/aniyomiorg/aniyomi/pull/2081))
- Add seasons support ([@Secozzi](https://github.com/Secozzi)) ([#2095](https://github.com/aniyomiorg/aniyomi/pull/2095))


### Improved
- Home navigation reuses its resolved preferences and visible-tab list, avoiding duplicate preference collection and tab filtering.
- Home feed candidate assembly now uses one capacity-sized list while preserving source order and the full recommendation pool.
- Home feed Manga history mapping now indexes library entries once instead of scanning the full library for every history row, keeping large-library refresh work linear.
- Anime and Manga entry details: restore the original Animetail information-header layout, spacing, typography, cover backdrop, metadata density, tag presentation, and unclipped title/metadata while retaining Aniyomi Plus source, notes, tracking, playback, and chapter/episode actions.
- Anime and Manga detail supporting components: restore original section-header insets, cover corner shape and click treatment, missing-item spacing, and related-title row density. Keep Aniyomi Plus artwork callbacks, source-specific actions, and related-item enhancements.
- Anime episode and Manga chapter rows: restore original list-row insets, interaction treatment, metadata spacing and typography while retaining Aniyomi Plus watch-progress, download indicators, swipe actions, selection, filler/bookmark and file-size features.

- Anime and Manga entry details: restore the original 128 dp adaptive episode grid, source-page description collapse default, and detail content spacing without changing existing list, download, progress, or selection behavior.

- Library: restore the original Animetail Anime/Manga card presentation, including cover proportions, title overlays, badges, grid spacing, and list rows while retaining cover-derived Play/Read action colors.
- Library: restore the original three-dot overflow dropdown with clearly separated library/category refresh, sync, and random-entry actions.
- Library: keep the original filter/sort/display/group settings workflow; category tabs retain drag reordering with the original full-width selected indicator.
- Library: restore the original full-width top app bar layout on Anime and Manga screens instead of the fork's extra header wrapper and unused folding-header logic.
- Library: standardize the Anime/Manga mode pill with white icons and labels in both states; the active option retains its animated selected surface and stronger typography.
- Navigation: FloatingIslandNavigationBar uses white icon/label content in both states and a restrained translucent white selected indicator; the Home screen's Material 3 standard bar retains theme-derived content colors.

- **Local media format detection**: Move deterministic directory, ZIP/CBZ, RAR/CBR, and EPUB classification into the Rust core. Kotlin retains filesystem probing and archive access; legacy 7z/CB7/TAR/CBT archive support remains intact, and unknown extensions gain ZIP/RAR signature detection. Kotlin compile coverage is tracked in [Issue #11](https://github.com/osphvdhwj/Animetail/issues/11).
- **EPUB metadata extraction**: Move package XML metadata selection and ISO-8601 date normalization into the Rust core. Kotlin retains EPUB package discovery/XML serialization and applies the returned fields; absent optional metadata no longer interrupts import.

- **SAF file browser rows**: Port MPV Extended's compact, wrapping metadata-chip treatment to document-tree list rows and extract a shared file-row component. Valid zero-byte files retain their size label; unavailable sizes remain omitted.

- **Local media sort menu**: Extract the browser sort control and visibly mark the currently active ordering, following MPV Extended's explicit active-choice treatment while retaining Animetail's persisted sort preference.

- **Recently played video cards**: Port MPV Extended's italic, tertiary-colored title treatment to local video list and grid cards, driven by Animetail's existing playback history without introducing a second tracking store.

- **Local media browser app bar**: Centralize title resolution for selection, nested folders, playlists, and primary destinations so the header always reflects the active browser context.

- **Local media folder cards**: Add compact duration badges over folder preview thumbnails in grid and list modes, following MPV Extended's folder-card information hierarchy.

- **Local media playback progress**: Move resume progress from card footers onto thumbnail edges, matching MPV Extended's compact preview treatment. Apply the shared selection marker to MediaStore and SAF list thumbnails as well as grid cards.

- **Local media card selection feedback**: Add a subtle primary-color preview scrim and outline when a video or SAF item is selected, with shared sizing and spacing tokens for status markers.

- **Local media grid cards**: Use wrapping metadata chips in video tiles and a shared status-marker component across video and SAF cards; selection consistently takes priority over folder decoration.

- **Local media browser metadata presentation**: Replace dense inline metadata strings with compact, wrapping chips across MediaStore list/grid cards and SAF file cards. Remove a duplicated date-added label from list rows.

- **Video browser metadata**: Port MPV Extended-style optional date-added metadata into Animetail list and grid cards, controlled by a persisted local-media setting. Missing or invalid MediaStore timestamps are omitted.

- **SAF grid density**: Add an in-browser column-count control for grid mode, cycling through one to five columns and persisting the choice through the existing local-media preference. Apply the same density to Files, Home folders, and the video library.

- **SAF file details**: Show aggregate file/folder counts, known total size, unavailable size count, combined MIME types, and latest modification time alongside the selected item details.

- **SAF folder creation and rename**: Route document-tree mutations through the dedicated operations layer and validate trimmed display names, reserved dot names, path separators, control characters, and content-provider URIs before requesting provider changes.

- **MPV Extended-style browser sorting**: Added A–Z/Z–A name ordering and both date directions to the MediaStore library and SAF document listings. Unknown timestamps remain last in reverse date modes, folders stay grouped ahead of files, and the selected order persists through the existing local-media sort preference.

- **MPV Extended-style browser navigation**: Rounded the primary Home/Recents/Playlists/Files navigation surface and added hierarchical system-back handling. Back now clears active selection first, then unwinds folder, playlist, or SAF directory navigation before leaving the browser.

- **MPV Extended-style bulk selection**: Added select-all and invert-selection actions to the local media selection toolbar. Both operate on the currently visible folder/search scope while preserving selections outside that scope; select-all is disabled when the visible set is already selected.

- **SAF breadcrumb navigation**: Replaced plain-text path links with compact selected chips and middle-path collapsing, keeping the storage root and current folder reachable on deep paths.

- **Local video list redesign**: Reworked list entries into compact, landscape-thumbnail rows with clearer selection feedback and consolidated duration, size, resolution, folder, and resume metadata.

- **Local video grid redesign**: Replaced oversized poster cards with compact, density-aware tiles; moved duration onto the preview, tightened metadata, and clarified selection feedback.

- **SAF file-type filtering**: Replaced the hidden type dropdown with persistent, horizontally scrollable filter chips; changing a filter still clears stale selections and respects operation locking.

- **Local media folder browsing**: Unified folder grid/list rows and added aggregate video count, total size, and combined duration metadata with overflow-safe totals.

- **Local media frontend polish**: Added a one-tap clear-selection action, actionable search-empty state, filled selected navigation icons, clearer playlist availability, and compact playlist rows with dedicated play and overflow actions.

- **Local media browser frontend foundation**: Replaced the icon-only bulk toolbar with labelled, horizontally scrollable actions; centralized the Home/Recents/Playlists/Files navigation; standardized the library empty state and added a playlist section header. Rename is shown only for a single MediaStore item.

- **SAF partial delete recovery**: Keep items that the storage provider failed to delete selected after refresh, making failed deletions easy to identify and retry without reselecting the entire batch.

- **SAF folder destination validation**: Use the document provider's child-document relationship check to block copying or moving a folder into its own descendant, retaining a document-ID fallback for providers that do not implement the check.
- **SAF folder copy/move selection**: Folder entries can now be selected as operation sources alongside files when a separate destination folder is selected; provider support determines whether folder copying is available.
- **SAF file details**: The details dialog now scrolls for large selections and shows the containing folder, URI, unavailable metadata states, and an explicit notice when a selection exceeds the 20-item display limit.
- **SAF browser filtered empty states**: Explain whether search, type filtering, or both removed all visible results, and provide a one-tap clear-filters action.
- **SAF operation state consistency**: Disable folder navigation, type-filter changes, storage-root switching, and refresh while a document-provider mutation is active; keep active rename/create dialogs from being dismissed mid-operation.
- **SAF single-item operations responsiveness**: Run folder creation and item renaming through the IO dispatcher, prevent overlapping document-provider mutations, and keep playback/navigation blocked only while the operation is active.
- **SAF file operations responsiveness**: Run document-provider copy and move batches on the IO dispatcher, check cancellation between items, reject self/descendant destinations, and show in-progress feedback without blocking browser navigation.
- **SAF operation exclusivity**: Prevent overlapping copy/move batches and block file selection or playback while a batch is running, avoiding stale selections and competing document-provider mutations.
- **SAF bulk deletion responsiveness**: Execute multi-item document-provider deletion on the IO dispatcher, check cancellation between items, and report partial success without blocking the browser.

- **SAF file sorting and metadata**: Keep folders alphabetically grouped before files, place entries with unavailable size/date metadata after known values, and show consistent file type and modified-date details in Grid and List views.

- **Local media browser SAF thumbnails**: Respect the existing thumbnail-display preference in SAF Grid/List, propagate coroutine cancellation during thumbnail decoding, and reject recycled bitmap cache entries to prevent stale previews.

- **Whole-App UI Consistency Overhaul**:
  - Updated `AdaptiveSheet` (mobile top-24dp sheet with drag handle and internal navigation-bar padding), `TabbedDialog`, `TabbedScreen`, `AppBar`, `DropdownMenu`, `Chip`, `SectionCard`, `Pill`, `CollapsibleBox`, `ActionButton`, `Button`, `AppFloatingActionButton`, `SpeedDialFab`, and `EntryBottomActionMenu`.
  - Redesigned the morphing `FloatingIslandNavigationBar`, streamlined `MoreScreen`, cleaned up `AnimeHistoryItem` / `MangaHistoryItem`, and refreshed `LibraryMediaSwitcher`, `LibraryTabs`, `LibraryBadges`, `ItemCover`, and `AnimeCover`.
  - Overhauled **Discover** (`TrackingTab`, `DailyALDiscoverComponents`), **Video Player HUD** (`PlayerControls`, `TopLeft/TopRight/Middle/BottomLeft/BottomRightPlayerControls`, `SeekBar`, `CurrentChapter`, `ExpandableCard`, `OutlinedNumericChooser`), and **Manga Reader** (`ReaderAppBars`, `BottomReaderBar`, `ChapterNavigator`, `GeneralSettingsPage`, `ColorFilterPage`) with frosted surfaces and spring motion.
  - Grouped Settings items visually per `PreferenceGroup` while preserving flat `LazyColumn` virtualization and search highlight scrolling; unified Bento Stats margins/cards, `StorageScreenContent`, `OnboardingScreen`, `UniversalTrackerSyncDashboard`, `AnimeInfoHeader`/`MangaInfoHeader`, and `download_item.xml`.
  - Enabled scrollable Browse tabs (`Sources` / `Extensions`) with full non-truncated labels.

- Show updates and upcoming filter icon as active for categories ([@Secozzi](https://github.com/Secozzi)) ([#3772](https://github.com/mihonapp/mihon/pull/3772))
- Show scores in MangaUpdates search results (and authors for `id:` prefix searches) ([@MajorTanya](https://github.com/MajorTanya)) ([#3795](https://github.com/mihonapp/mihon/pull/3795))
- Remove whitespace from MAL and MB `id:` prefix search inputs before searching ([@MajorTanya](https://github.com/MajorTanya)) ([#3793](https://github.com/mihonapp/mihon/pull/3793))
- Show a helpful error message for expired AniList credentials ([@MajorTanya](https://github.com/MajorTanya)) ([#3888](https://github.com/mihonapp/mihon/pull/3888))

- Spoof `Sec-CH-UA` client hints in WebView to match the user agent ([@AntsyLich](https://github.com/AntsyLich)) ([#3678](https://github.com/mihonapp/mihon/pull/3678))

- Library search ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#3554](https://github.com/mihonapp/mihon/pull/3554))
  - Support logical operators (`&&`, `||`, `-`), implicit `AND` separators, and nested expressions with `()`
  - Add comparison operators (`>`, `>=`, `<`, `<=`, `=`) for `id`, `added`, `fetchinterval` / `fi`, `nextupdate` / `nu`, `unread`, `read`, and `total` (Uses `yyyy-MM-dd` dates for `added` and `nextupdate`)
  - Support field-specific prefixes (`title`, `author`, `artist`, `description` / `desc`, `genre` / `tag`, `source` / `src`, `source_id` / `src_id`, `notes` / `note`, `language` / `lang`) and empty field matching (`""`, `''`)
- Always use Private installer to update privately installed extensions ([@MajorTanya](https://github.com/MajorTanya)) ([#3614](https://github.com/mihonapp/mihon/pull/3614))

- Show usernames in Tracking settings ([@MajorTanya](https://github.com/MajorTanya)) ([#3533](https://github.com/mihonapp/mihon/pull/3533))

- Batch database operations during backup restore for improved performance ([@Lolle2000la](https://github.com/Lolle2000la)) ([#3267](https://github.com/mihonapp/mihon/pull/3267))

- Allow options in mpv.conf to override options set by `AniyomiMPVView` ([@Secozzi](https://github.com/Secozzi)) ([#151](https://github.com/quickdesh/Animiru/pull/151))

## [v0.16.2] - 2024-01-28

- Make `last_modified_at` field in database be `0` on insert ([@kaiserbh](https://github.com/kaiserbh)) ([#113](https://github.com/mihonapp/mihon/pull/113))
- Remove usage of `.not()` where possible in code ([@AntsyLich](https://github.com/AntsyLich)) ([`3940740`](https://github.com/mihonapp/mihon/commit/39407407f282dbb7fa972b12053c26b3e3bd66d8))
- Use type-safe project accessors ([@theolm](https://github.com/theolm)) ([#194](https://github.com/mihonapp/mihon/pull/194))
- Legacy tracker model properties now has the same type as the domain ones ([@AntsyLich](https://github.com/AntsyLich)) ([#245](https://github.com/mihonapp/mihon/pull/245))

## [v0.16.1] - 2024-01-18

### Known limitations
- Appearance blur: same-window app overlays (sheets, alert dialogs, dialogs and anchored dropdown menus) sample the activity's Haze source. TooltipBox popups remain separate by design; native reader pages and MPV SurfaceView/video layers are not Compose sources, and third-party/system windows remain outside the app overlay host.

- MainActivity now keeps Home content behind the splash/loading screen until the SQLDelight database driver has fully opened and completed any schema migration, preventing a first-frame race against a still-opening database.
- App and Anime/Manga extension update checks now keep extension-store refresh, network fetch, JSON/Protobuf parsing and database work on IO; cancellation propagates through refresh transactions and the Compose update check.
- Home feed library/history queries now collect on IO, while expensive media classification, source lookup, title matching and Rust recommendation ranking run on Default with latest-generation state publication; stale calculations are cancelled and cannot overwrite newer results.
- MainActivity no longer eagerly injects all caches, extension managers and interactors at launch; dependencies resolve from AppGraph on first use while the database open check remains before Compose content.
- Manga and Anime startup widget subscriptions now query update data on IO and switch to Main only for Glance widget updates, avoiding database query work on the UI thread.
- Anime and Manga update widgets now refresh independently; a failure in one Glance layout no longer prevents its sibling layout from updating.
- MPV configuration copying now marks the session complete only after all files are copied successfully; failures are logged and remain retryable without cancelling the long-lived copy scope.
- Returning from an external player no longer blocks MainActivity with runBlocking; saved Anime/Episode identity is restored asynchronously before progress is applied, and partial or invalid saved state cannot update a stale episode.
- MPV configuration copies now serialize scheduling across concurrent Activity/settings callers, preventing overlapping forced and automatic copies; failed or cancelled copies remain eligible for retry.
- Startup now reports fully drawn after the first Compose content frame; the Macrobenchmark target package was corrected and named App, Activity, graph-injection, database and first-content trace spans were added for cold/warm/hot profiling.
- MainActivity now installs the system splash before injecting its app-wide managers and caches, avoiding a blank launch frame while startup dependencies initialize.
- Anime cover fetches now wait off the main thread for source-manager initialization before selecting source-specific clients and headers, preventing early cover requests from falling back to the generic client while extensions are still loading.
- Anime database startup now checks for missing memo columns and library views before repairing them; schema upgrades still force-refresh view definitions, while normal opens skip redundant DDL. Column additions and dependent view replacement now share one transaction, so an interrupted repair cannot leave stale views that future opens mistake for a completed migration.
- Application startup now resolves caches, source/extension managers, image networking and widget managers lazily; widget managers are first constructed in the background startup task instead of eager main-thread field injection.

## [v0.20.4] - 2026-08-05

- Fixed some dates being wrongly shown as "Today" or otherwise closer in time ([@MajorTanya](https://github.com/MajorTanya)) ([#3696](https://github.com/mihonapp/mihon/pull/3696))
- Swapped keyEvent listeners for left and right keyboard arrow keys as they were swapped in the code causing the opposite of the desired behavior([@alphastark](https://github.com/alphastark)) ([#2219](https://github.com/aniyomiorg/aniyomi/pull/2219))
- Fix some malformed translated strings that made the player quit when Aniskip was enabled ([@686udjie](https://github.com/686udjie)) ([#2217](https://github.com/aniyomiorg/aniyomi/pull/2217))

## [v0.20.3] - 2026-08-04

- Fixed extension installation with shizuku installer ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#3676](https://github.com/mihonapp/mihon/pull/3676))
- Fixed `X-Requested-With` spoofing leaking to unrelated callers ([@AntsyLich](https://github.com/AntsyLich)) ([#3678](https://github.com/mihonapp/mihon/pull/3678))
- Fixed reader loading indefinitely in some scenarios ([@AntsyLich](https://github.com/AntsyLich)) ([#3686](https://github.com/mihonapp/mihon/pull/3686))
- Fixed MyAnimeList error for list entries with partial start/finish reading dates by setting those dates to either Jan 1st or 1st of the month ([@MajorTanya](https://github.com/MajorTanya)) ([#3573](https://github.com/mihonapp/mihon/pull/3573))

## [v0.20.2] - 2026-08-01

- Fixed app bars remaining visible after changing pages by tapping in the paged reader after using the chapter navigator slider ([@AntsyLich](https://github.com/AntsyLich)) ([#3567](https://github.com/mihonapp/mihon/pull/3567))
- Fixed MangaBaka User Agent string ([@MajorTanya](https://github.com/MajorTanya)) ([#3578](https://github.com/mihonapp/mihon/pull/3578))
- Fixed extension installation with shizuku installer ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#3630](https://github.com/mihonapp/mihon/pull/3630))
- Fixed backup restore dropping library entries when the backup contains duplicate chapters ([@na-ji](https://github.com/na-ji)) ([#3667](https://github.com/mihonapp/mihon/pull/3667))
- [Hikka](https://hikka.io/) tracker support ([@Lorg0n](https://github.com/Lorg0n)) ([#1386](https://github.com/mihonapp/mihon/pull/1386))
  - Fix Hikka not defaulting to "Plan to Read" for unread titles ([@MajorTanya](https://github.com/MajorTanya)) ([#3534](https://github.com/mihonapp/mihon/pull/3534))
  - Fix Hikka search throwing error due to unclosed response ([@MajorTanya](https://github.com/MajorTanya)) ([#3548](https://github.com/mihonapp/mihon/pull/3548))
- Add support for [MangaBaka](https://mangabaka.org) tracker ([@MajorTanya](https://github.com/MajorTanya)) ([#3047](https://github.com/mihonapp/mihon/pull/3047))
- Support resumable image downloads if supported by source ([@xMohnad](https://github.com/xMohnad)) ([#3167](https://github.com/mihonapp/mihon/pull/3167))
  - Fix HTTP Error 416 not being handled properly ([@AntsyLich](https://github.com/AntsyLich)) ([#3563](https://github.com/mihonapp/mihon/pull/3563))
- Display authors and description in Shikimori search results ([@MajorTanya](https://github.com/MajorTanya)) ([#3499](https://github.com/mihonapp/mihon/pull/3499))
- Invalidate download cache after backup restore ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3096](https://github.com/mihonapp/mihon/pull/3096))
- Add support for `tachiyomix` 1.6 extensions ([@AntsyLich](https://github.com/AntsyLich))
- Add support for `tachiyomix` extension index format ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Added a description for the horizontal seek gesture setting ([@kenkoro](https://github.com/kenkoro)) ([#2224](https://github.com/aniyomiorg/aniyomi/pull/2224))
- Added an http server for use in extensions ([@Secozzi](https://github.com/Secozzi)) ([#2348](https://github.com/aniyomiorg/aniyomi/pull/2348))
- Added support for thumbnail preview when seeking ([@Secozzi](https://github.com/Secozzi)) ([#2343](https://github.com/aniyomiorg/aniyomi/pull/2343))
- Add torrent streaming support ([@Secozzi](https://github.com/Secozzi)) ([#2346](https://github.com/aniyomiorg/aniyomi/pull/2346))
- Add vertical chapter navigator for long strip mode ([@AntsyLich](https://github.com/AntsyLich)) ([#3377](https://github.com/mihonapp/mihon/pull/3377))
- Add setting to control vertical chapter navigator height ([@AntsyLich](https://github.com/AntsyLich)) ([#3528](https://github.com/mihonapp/mihon/pull/3528))
- Add option to set which readers use vertical chapter navigator ([@AntsyLich](https://github.com/AntsyLich)) ([#3528](https://github.com/mihonapp/mihon/pull/3528))

- Fix Shikimori tracking not working ([@MajorTanya](https://github.com/MajorTanya)) ([#3497](https://github.com/mihonapp/mihon/pull/3497))
- Fix crash trying to select text in notes screen ([@AntsyLich](https://github.com/AntsyLich)) ([#3516](https://github.com/mihonapp/mihon/pull/3516))
- Fix crash when putting app in background ([@AntsyLich](https://github.com/AntsyLich)) ([#3523](https://github.com/mihonapp/mihon/pull/3523))
- Fixed player crash when running out of available videos ([@Secozzi](https://github.com/Secozzi)) ([#150](https://github.com/quickdesh/Animiru/pull/150))
- Swapped keyEvent listeners for left and right keyboard arrow keys as they were swapped in the code causing the opposite of the desired behavior([@alphastark](https://github.com/alphastark)) ([#2219](https://github.com/aniyomiorg/aniyomi/issues/2219))
- Fix some malformed translated strings that made the player quit when Aniskip was enabled ([@686udjie](https://github.com/686udjie)) ([#2217](https://github.com/aniyomiorg/aniyomi/pull/2217))
- Fix support for non-system SAF providers ([@AntsyLich](https://github.com/AntsyLich)) ([#3530](https://github.com/mihonapp/mihon/pull/3530))
- Fix chapter's `memo` field not being updated for existing chapters ([@cuong-tran](https://github.com/cuong-tran)) ([#3538](https://github.com/mihonapp/mihon/pull/3538))
- Fix app not reading `tachiyomix.extensionLib` extension metadata ([@AntsyLich](https://github.com/AntsyLich)) ([#3545](https://github.com/mihonapp/mihon/pull/3545), [#3559](https://github.com/mihonapp/mihon/pull/3559))
- Fix reader navigator slider steps not updating after changing chapter ([@AntsyLich](https://github.com/AntsyLich)) ([#3549](https://github.com/mihonapp/mihon/pull/3549))

## [v0.20.0] - 2026-06-27

- Add missing `outlineVariant` color to Nord theme ([@CompileConnected](https://github.com/CompileConnected)) ([#3184](https://github.com/mihonapp/mihon/pull/3184))
- Continue reading button missing when unread filter is off ([@AntsyLich](https://github.com/AntsyLich)) ([#3382](https://github.com/mihonapp/mihon/pull/3382))

- Fix AniList user list item fetch erroring ([@AntsyLich](https://github.com/AntsyLich)) ([#3220](https://github.com/mihonapp/mihon/pull/3220))
- Fix app trying to split long strip when not needed ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3121](https://github.com/mihonapp/mihon/pull/3121))
- Fix regression with installing/updating extensions ([@AntsyLich](https://github.com/AntsyLich))

- Fix app crashing when trying to add extension repo with existing signature ([@AntsyLich](https://github.com/AntsyLich)) ([`cb0e329`](https://github.com/mihonapp/mihon/commit/cb0e329))
- Potentially fix 'database is locked' crash ([@AntsyLich](https://github.com/AntsyLich)) ([`f8e82b9`](https://github.com/mihonapp/mihon/commit/f8e82b9))
- Fix occasional crash when mass installing/uninstalling extension using `PackageManager` ([@AntsyLich](https://github.com/AntsyLich)) ([`42daa3f`](https://github.com/mihonapp/mihon/commit/42daa3f))
- Fix app crash on startup on some Android TV ([@AntsyLich](https://github.com/AntsyLich)) ([`b40f1d3`](https://github.com/mihonapp/mihon/commit/b40f1d3))

## [v0.19.9.0] - 2026-04-12

- Show informative error when trying to add unapproved titles to list on MAL ([@MajorTanya](https://github.com/MajorTanya)) ([#3155](https://github.com/mihonapp/mihon/pull/3155))
- Show AniList publishing type based on country of origin ([@zweimach](https://github.com/zweimach)) ([#3100](https://github.com/mihonapp/mihon/pull/3100))

- Minimize memory usage by reducing in-memory cover cache size ([@Lolle2000la](https://github.com/Lolle2000la)) ([#2266](https://github.com/mihonapp/mihon/pull/2266))
- Optimize MAL search queries ([@MajorTanya](https://github.com/MajorTanya)) ([#2832](https://github.com/mihonapp/mihon/pull/2832))
- Reword download reindexing message to avoid confusion ([@MajorTanya](https://github.com/MajorTanya)) ([#2874](https://github.com/mihonapp/mihon/pull/2874))
- Rework internals for better performance ([@Lolle2000la](https://github.com/Lolle2000la)) ([#2955](https://github.com/mihonapp/mihon/pull/2955))
- Optimize tracked library filter ([@NarwhalHorns](https://github.com/NarwhalHorns)) ([#2977](https://github.com/mihonapp/mihon/pull/2977))
- Make volume gesture the same sensitivity as brightness ([@jmir1](https://github.com/jmir1))
- Utilize tracker for library duplicate detection ([@NarwhalHorns](https://github.com/NarwhalHorns)) ([#2977](https://github.com/mihonapp/mihon/pull/2978))

- Show "Now" instead of "0 minutes ago" ([@Secozzi](https://github.com/Secozzi)) ([#1715](https://github.com/aniyomiorg/aniyomi/pull/1715))
- Add headers when using 1dm as external player ([@Secozzi](https://github.com/Secozzi)) ([#2032](https://github.com/aniyomiorg/aniyomi/pull/2032))
- feat: add navbar preferences for updates, history, and label visibility ([#189](https://github.com/aniyomiorg/aniyomi/pull/1674))
- feat: implement repository hide/show functionality
- feat: add support for repository icon extensions

- Hide the skip intro button if the skipped amount == 0 ([@abdallahmehiz](https://github.com/abdallahmehiz)) ([#1598](https://github.com/aniyomiorg/aniyomi/pull/1598))

- Reader performance
  - Avoid unnecessary copying when processing reader image ([@FooIbar](https://github.com/FooIbar)) ([#691](https://github.com/mihonapp/mihon/pull/691))
  - Significantly improve performance when loading extremely long images in long strip mode ([@FooIbar](https://github.com/FooIbar)) ([#692](https://github.com/mihonapp/mihon/pull/692))
  - Use `Bitmap.Config.HARDWARE` if possible to improve image loading speed ([@wwww-wwww](https://github.com/wwww-wwww)) ([#687](https://github.com/mihonapp/mihon/pull/687))
  - Improve preloading in long strip mode ([@FooIbar](https://github.com/FooIbar)) ([#1076](https://github.com/mihonapp/mihon/pull/1076))
- Performance when looking up specific files ([@raxod502](https://github.com/raxod502)) ([#728](https://github.com/mihonapp/mihon/pull/728))
- Chapter number parsing ([@Naputt1](https://github.com/Naputt1)) ([`6a80305`](https://github.com/mihonapp/mihon/commit/6a80305d6c572da6c08c0c69f5c25ff26ecf7383))
- Error message on restoring if backup decoding fails ([@vetleledaal](https://github.com/vetleledaal)) ([#1056](https://github.com/mihonapp/mihon/pull/1056))

### Removed
- Remove the unused Diegopyl `torrentserver-aniyomi` dependency; retain the Secozzi TorrServer implementation.
- Remove the unused Conscrypt Android dependency and its native debug-symbol packaging entry; rely on the platform TLS provider.

- Legacy download folder names no longer supported ([@AntsyLich](https://github.com/AntsyLich)) ([`e55e5f6`](https://github.com/mihonapp/mihon/commit/e55e5f6f64f872475d370d6ce0c186e2601776e4))
- Remove legacy broken source and history backup ([@AntsyLich](https://github.com/AntsyLich)) ([`518abf0`](https://github.com/mihonapp/mihon/commit/518abf032ccb9bb45d197927be2a5faca4167d29))
- Remove more unnecessary permissions from Firebase dependency ([@AntsyLich](https://github.com/AntsyLich)) ([`02af9b1`](https://github.com/mihonapp/mihon/commit/02af9b1acf9f590d29560bc3fc90d206e8e6e1af))
  - Fix mishap in `02af9b1` ([@AntsyLich](https://github.com/AntsyLich)) ([`f22767d`](https://github.com/mihonapp/mihon/commit/f22767d863a0fa001f93f24092cd5ade87350502))

### Fixed
- Fixed player HUD preferences so the persisted Wavy/Standard/Thick seekbar style and hide-player-button-background setting are applied to the rendered controls.
- Fixed sort-direction migration so missing stored Manga/Anime counterparts do not block conversion, and invalid legacy or serialized direction tokens are normalized without overwriting absent preferences.
- Keep Anime/Manga entry and Downloads notification/shortcut payload destinations when their top-level tab is hidden; give the History launcher shortcut a unique ID and route Anime-only search intents to the Anime deep-link activity.
- Grouped notification dismissal now serializes app-owned Anime/Manga group posts with action-driven child/summary removal, rechecks active notifications, and preserves summaries when a child was already auto-cancelled but other children remain.
- Airing notifications now remove only legacy untagged alerts from the dedicated Airing channel and old modulo-ID range; new full-ID tagged alerts are preserved, and denied/disabled posting leaves episodes eligible for retry after permission or channel access is restored.
- Hidden Browse extension shortcuts now return to the Home tab before opening the standalone Anime or Manga extension list, so Back returns to the selected top-level tab.
- Existing Anime and Manga library sort preferences are repaired to valid serializer values, including direction and Anime-specific aliases.
- Legacy sort direction, reader orientation, chapter/episode preference types, and player orientation migrations now preserve already-converted values and commit each conversion atomically so interrupted migration batches can safely replay.
- Tri-state filters, player enum settings, and subtitle ASS override migrations now preserve existing destination preferences, skip absent legacy values instead of resetting defaults, and convert/remove legacy keys atomically.
- Player preference migration now converts legacy numeric settings once and safely migrates valid tracking-queue positions without reprocessing Float values or failing on malformed entries.
- External extension repository URL migration is idempotent and leaves already-normalized raw GitHub URLs unchanged.
- Extension repository migration retains URLs whose database upsert fails and rethrows cancellation so interrupted migrations can safely resume.
- Library sorting: migrate Anime/Manga sort types and direction together in one durable preference write, using the current serializer format and preserving values on repeat execution.
- Search intents: route generic Android/Google search and shared text through one Anime-capable resolver, preserve explicit Manga type, and handle repeated deep-link intents; keep the Manga extension-search action distinct.
- Notifications: remove a child notification together with its group summary only when it is the last child, preserve other group members, use the Anime summary ID for Anime download actions, and keep media-specific and backup-share PendingIntents distinct by entry/item or source URI.
- Notifications: dismiss notification IDs based on extra presence rather than a non-negative sentinel, preserving negative hash-derived IDs.
- Navigation: open the requested Anime or Manga extensions list from shortcuts and update notifications even when Browse is hidden, without exposing the hidden tab.
- Localization: deduplicate base string resources and give Cast quality actions and Cast-specific load errors distinct labels.
- Navigation: resolve incoming tab events against the currently visible tabs and avoid dispatching search/extension results to hidden tabs.
- Migrate legacy navigation settings in one durable SharedPreferences transaction while preserving modern preferences that are already set.
- Classify the segmented pill switcher, home-feed segmented controls, and wheel-picker selection as CONTROL blur surfaces so the Controls preference governs their frosted treatment.
- Classify the navigation rail as a NAVIGATION blur surface so its treatment follows the Navigation preference.
- Accessibility: move focus into in-window overlays, restore the previous focus target when nested overlays close, and expose pane titles to assistive technology.
- Appearance: apply the Controls blur toggle to both platform and in-window dropdown menu surfaces.
- Navigation: adapt the floating pill to dense tab counts, scroll when 48 dp tab hit targets do not fit, preserve 48 dp touch targets, and prevent an empty navigation bar from drawing a full-width selected indicator.
- Backups: report incomplete-backup cleanup failures when a storage provider returns false instead of throwing, while preserving validated backups.
- Navigation: wire Anime, Manga, Browse, and Tracking visibility preferences to their bottom-bar tabs, fall back to a visible tab when the active destination is hidden, and use localized style/density labels without duplicate settings.
- Downloads: reject reads from closed relay streams, preserve zero-length InputStream reads, restore interruption during network retries, validate parallel-range configuration, avoid offset overflow, and report executor shutdown as an I/O failure.
- Casting: reject truncated source streams when seeking to a requested byte range instead of returning a partial response with an incorrect advertised length.
- Local file operations: persist an interrupted journal state when WorkManager stops a copy before retrying, so recovery UI does not leave a cancelled worker appearing active.
- Manga downloads: apply speed-limit preference changes to active page streams immediately, not only to pages started after the setting changes.
- Widgets: propagate lifecycle cancellation from Anime/Manga Glance widget updates instead of logging it as a recoverable widget failure.
- Torrent service: enter foreground before starting native work and stop the service/notification with a cleared API port when native startup or tracker initialization fails.
- Appearance/navigation: apply the NAVIGATION blur category to the standard Home bottom bar as well as the floating pill, keep its content colors theme-derived, and show the navigation blur toggle only with the other Frosted Glass controls.
- Navigation: connect the persisted standard/floating bottom-bar and density preferences to Home, expose them in Appearance settings, and use theme-aware on-surface contrast for the floating pill.
- Appearance: observe app-theme and AMOLED preferences in the shared theme so palette and pure-black changes apply immediately without relying on an unrelated recomposition or Activity recreation.
- Player/casting: route player, direct-cast, and DLNA ComposeView/activity roots through the shared in-window overlay host so dialogs and sheets remain inside their owning window.
- Downloads: require exact Content-Range start/end/total metadata before splitting MP4 responses into parallel byte ranges; fall back to sequential reads when the initial range metadata is incomplete.
- Backups: keep a newly validated automatic backup if rotation or timestamp bookkeeping fails; incomplete files are deleted only before validation succeeds.
- Backup/sync: propagate coroutine cancellation through Google Drive backup upload, sync, and deletion instead of converting canceled operations into ordinary failures; keep restore cancellation intact if its notification fails.
- Services: always call the Android lifecycle superclass for Anime/Manga extension installers, clear stale source-server ports on teardown, and isolate server-stop failures so final-lease and local-server cleanup can complete.
- WorkManager: propagate cancellation from nested Anime/Manga library and metadata operations and OP/ED file resolution instead of recording cancellation as a recoverable per-item error.
- Backup progress: always clear backup/restore banner state even if progress-notification cancellation throws.
- Airing notifications: do not persist an episode as notified when Android notification permission or app notifications are disabled, so granting permission within the airing window can still show it.
- Tracking: retry delayed Anime/Manga tracking updates when a provider or database operation throws, while still propagating WorkManager cancellation.
- Library updates: propagate WorkManager cancellation from Anime/Manga library and metadata updates instead of reporting canceled work as successful; progress state cleanup survives notification cleanup failures.
- Startup: isolate Manga/Anime widget initialization, sync-on-start scheduling, and airing notifications so one failed startup task does not skip the others; preserve coroutine cancellation.
- Sync: clear the in-app syncing state even if progress-notification cleanup fails, without masking worker cancellation.
- Torrent server: cancel an in-flight startup before stopping, stop the native server if startup is canceled after it begins, and release the server/port when the Android service is destroyed.
- Downloads: clarify that the shared speed-limit setting applies to Manga chapter downloads only; it does not limit Anime MP4/HLS streams.
- UI overlays: install the in-window overlay host at both Activity and ComposeView content roots so migrated dialogs, sheets, and dropdown menus use the shared Haze-backed overlay instead of silently falling back to platform windows.
- Downloads: cancel the currently active MP4 byte-range request when FFmpeg closes its relay stream, not only queued range requests.
- Downloads: remove the unused duplicate multi-thread MP4 preference; the existing Download ahead over several connections setting already controls validated parallel byte-range MP4 reads and HLS read-ahead.
- Backup: retain existing automatic recovery files until the replacement backup is written and validated; prune older files only after success.
- Backup: propagate WorkManager cancellation from backup creation, cloud mirroring, and restore instead of reporting canceled work as completed or ordinary failure.
- Sync: preserve WorkManager cancellation instead of converting a stopped sync into a failure result; keep syncing-state cleanup in `finally`.
- Torrent server: serialize start/stop operations and cancel service-owned coroutines when the Android service is destroyed.
- Manga downloads: automatically restart network-held queues when the required network returns, and apply page-concurrency preference changes to active source workers without waiting for a manual restart.
- Casting/torrent: document stream ownership at the upload boundary, avoid double-closing ContentResolver streams, and stop before network upload if cancellation occurred while reading the torrent.
- Sources: replace Anime/Manga persisted stub-source caches as atomic snapshots so deleted database rows disappear without a transient empty cache or stale metadata.
- Downloads: add the shared Queue settings dialog to Anime/Manga queues (including empty queues) for retry count, notification visibility, and persisted Added time/Title/Size/Progress sorting; retry count preserves the prior three-retry default, and the notifications toggle also gates automatic-completion summaries.
- Tracker sync: propagate cancellation from MangaBaka detail lookups instead of persisting placeholder metadata for a canceled provider request.
- Local files: once a multi-item SAF delete/move/copy is confirmed and started, finish the approved batch despite the screen coroutine being canceled, preventing silent partial operations; individual provider failures remain reported per item.
- Sources: await Anime/Manga stub-source persistence and rename work inside the latest extension emission, so collectLatest cancellation cannot leave detached stale registration jobs racing newer metadata.
- Extensions: serialize Anime/Manga catalog refresh requests, reset refresh indicators in finally, and propagate cancellation through extension loading and store checks.
- Player/casting: guard mpv property callbacks and source-server lease acquisition by playback identity, invalidate pending loads on final exit, close the event channel with its ViewModel, and propagate torrent readiness cancellation.
- Casting: close a tracked local-file stream when range skipping or response construction fails, so a failed request cannot keep the local server marked busy indefinitely.
- Casting: fail local-file casting when the phone has no cast-reachable LAN address instead of sending the receiver an unusable loopback URL.
- Downloads: release idle source-folder lock entries after the last reader/writer exits, preventing the per-source lock map from growing across removed or replaced sources.
- History: preserve original read/watch timestamps during per-series bulk soft-delete and avoid overwriting already-deleted restore metadata on repeated deletion.
- History: show weekly time usage with the episode/chapter count and hide weekly or monthly summary lines when that period has no entries.
- Downloads: make Anime cache invalidation wait for any active scan and cache-file initialization before forcing a replacement scan; canceled scans no longer mark stale indexes fresh.
- Backup restore: rethrow cancellation from individual Anime/Manga entry restores instead of recording it as a recoverable item failure or retrying a canceled batch.
- Tracking: propagate tracker API cancellation from Anime/Manga progress updates instead of swallowing it as an ordinary failed update or queuing a retry.
- Player: serialize audio-language preference writes and ignore stale asynchronous results, preventing a delayed selection from a previous anime or superseded track from overwriting the active audio target.
- Downloads: cache initialization and persistence now propagate coroutine cancellation without deleting a valid persisted index as if it were corrupt or swallowing a cancelled cache-write job.
- Downloads: centralize monitor-protected cache index reads, in-place mutations, and atomic replacements in a reusable index wrapper with concurrent access regression coverage.
- History: preserve the original read/watch timestamp and Manga read-duration when restoring Recently deleted entries; new schema columns retain pre-deletion timestamps, while existing rows fall back to their deletion time.
- Downloads: invalidate Anime/Manga download indexes after source-folder renames (including a failed second step of a case-only rename), so cached UniFile paths cannot keep pointing at the old directory.
- Downloads: retry persisted pending deletions independently of current auto-delete exclusions/bookmark settings, and cover snapshot retention, partial acknowledgement, and concurrent additions with Anime/Manga regression tests.
- Downloads: synchronize synchronous Anime/Manga cache lookups with index mutations, preventing map/set iteration and lookup races while preserving the asynchronous cache refresh path.
- Downloads: coordinate Anime and Manga source-folder renames with active downloads, deletions, and per-entry renames using stable source-ID read/write locks; same-source downloads remain concurrent while source mutations wait for active workers.
- History: write SAF JSON/CSV exports off the main thread and report unavailable destinations or write failures instead of silently dropping the export.
- History: persist collapsed date-group state independently for Anime and Manga across app restarts.
- History: add a compact Continue watching row for the five most recent in-progress Anime and Manga entries, with one-tap resume and Anime progress indication.
- History: make per-series delete undo restore every entry, including history beyond the visible page; preserve Manga read-duration data when restoring individual or bulk deletions.
- History: enable safe, configurable swipe actions by default (swipe right toggles Library membership; swipe left removes the entry), while preserving existing user overrides and long-press selection.
- Downloads: release idle Manga chapter-lock entries after the final holder or waiter exits, preventing memory growth as chapters are downloaded over time.
- Downloads: take Anime and Manga disk-cache snapshots under the same mutex as index mutations, preventing concurrent map/set changes from corrupting or crashing cache serialization.
- Downloads: release idle Anime episode-lock entries after the final holder or waiter exits, preventing memory growth as episodes are downloaded over time.
- Downloads: keep Anime and Manga download-cache entries when their backing directory or empty source-folder deletion fails, and log the filesystem failure instead of reporting a successful cleanup.
- Downloads: retain pending Anime and Manga deletion records until filesystem cleanup completes; await cleanup, acknowledge only successful deletions, and retry missing-source or failed-deletion entries on a later run.
- Security: remove the Trakt OAuth client secret from tracked Kotlin source, load it from local Gradle configuration, and document the APK/history exposure limitations.
- Tracking: ignore unsupported score selections instead of converting an unknown score index into a negative rating for Anime and Manga trackers.
- Tracking: propagate coroutine cancellation from Anime and Manga tracker registration and remote updates instead of swallowing cancellation as an ordinary provider failure.
- Player: stop local-file casting with a clear error when the LAN HTTP server never becomes reachable, rather than handing the receiver a URL that cannot load; cover the readiness check with socket tests.
- Network Stream: validate custom HTTP header names and values with OkHttp when parsing input, so malformed headers are rejected with a line-specific error before player setup.
- Player: discard queued mpv events and asynchronous video/torrent loads when their playback is no longer current, preventing a slow earlier selection from replacing a newer one.
- Player: cancel an in-flight episode transition when a newer episode is selected, preventing overlapping hoster lookups from racing over shared player state.
- Backup: add regression coverage for round-tripping Anime and Manga entries together through the streaming writer and reader.
- Backup restore: propagate coroutine cancellation from extension-store restoration and post-restore cache invalidation instead of reporting a canceled restore as completed.
- Downloads: propagate coroutine cancellation from manga page-URL resolution instead of marking a canceled page as a normal page error.
- Downloads: propagate coroutine cancellation from Manga download-folder lookup during chapter rename instead of treating cancellation as a missing folder.
- Downloads: serialize Manga chapter download, deletion, and rename filesystem operations; skip a queued chapter if deletion removes it before its worker starts.
- Downloads: serialize Anime episode download, deletion, and rename filesystem operations; skip a queued episode if deletion removes it before its worker starts.
- Downloads: propagate coroutine cancellation from Anime and Manga download-directory creation instead of wrapping cancellation as an invalid storage location.

- Tracker screen model now uses the AndroidX ViewModel coroutine scope and current AniList user score-format field; restored missing tracker ID constants and AniList Discover DTO definitions. Added authenticated AniList GraphQL operations for profile stats, user lists, activity, catalogue filters, media details, progress updates, and list-entry deletion.

- Build: handle the optional shared Haze state safely when attaching the navigator backdrop source, fixing the Kotlin type mismatch.

- Local Video: save and restore folder/video sort selections through a Compose Saver, preventing crashes when the screen state is saved.

- Build: split the Tracker product shell into smaller Compose functions to prevent Kotlin backend heap exhaustion during release compilation.
- Build: repaired Kotlin compile failures in filter propagation, browse source imports, category drag-handle scope import, duplicate AppBar shape import, navigation padding overload, and player queue accessibility labels.
- Navigation: restored Library tab tap / double-tap (reselect) in bottom nav bar.
- Tracker > AniList: Stage 1 edit/delete dialogs moved to in-window overlays (blur-compatible).
- Tracker > AniList: Stage 2 dialogs moved to in-window overlays (blur-compatible) and Anime/Manga selector switched to shared pill switcher.
- UI: rounded adaptive sheet tops with gesture-bar clearance; unified Library Filter, Sort, Display and Group tabs with a 40–80% height range and scrolling; standardized overflow menu surfaces and compact neutral items.
- Entry Details: fixed episode/chapter filtering by passing downloadedOnly from UI state instead of reading global preference inside domain filter (fixes 0 episodes when Downloaded only is active).
- Entry Details: fixed cover-theme surface/text contrast and title/author wrapping for Anime and Manga; chapter titles now constrain to available row width.
- History: persist Anime progress/history only after the current playback emits MPV_EVENT_PLAYBACK_RESTART, and record local content/file URIs once per started playback; opening a file or a failed launch no longer counts as played.

- History: smoother swipe settling when switching between Anime and Manga.
- Library: fixed top bar layout, padding, and status-bar insets in Ungroup mode.
- Navigation: floating pill now truly floats above gesture bar (WindowInsets consumption fixed), removed outer black strip, and fixed bottom content padding.
- Accessibility: player zoom/pan buttons now expose screen-reader labels.
- Accessibility: player zoom/pan now has accessible controls alongside the gesture-only path.
- Accessibility: brightness and volume sliders expose adjustable progress semantics to screen readers.
- Accessibility: player seekbar now exposes adjustable progress semantics to screen readers.
- Accessibility: player queue rows expose proper checkbox selection semantics and accessible Move up / Move down reorder actions.
- Accessibility: LocalVideo playlist edit rows expose proper checkbox semantics and state.
- Accessibility: plus/minus RepeatingIconButton controls expose increase/decrease labels to screen readers.
- Accessibility: collapsed FloatingIslandNavigationBar items retain their content description.
- Accessibility: shared checkbox and radio settings rows expose proper semantics and state.
- Player: accessible labels on previous/next episode and play/pause controls.

- **Local media selection scope**: Make app-bar Select all and Invert actions respect the active folder and search query, matching the selection bar and preserving selections outside the visible scope.

- **SAF size sorting**: Keep provider-reported zero-byte files in known-size ordering while placing files with unavailable size metadata after known values.

- **SAF unknown file sizes**: Preserve whether a document provider actually supplied a valid size, so unavailable sizes are not incorrectly reported as zero-byte files in aggregate or per-item details.

- **SAF delete and folder-cycle validation**: Validate the full delete batch before touching storage, reject duplicate or non-content source URIs consistently, and use path-segment-aware fallback checks when a document provider cannot determine folder ancestry.

- **SAF file-operation preflight**: Reject duplicate or invalid source URIs before starting a copy/move batch, centralize request validation, and use path-boundary checks for folder-cycle fallback detection so similarly prefixed sibling folders are not mistaken for descendants.

- **Recents ordering**: The Recents destination and its Home shortcut now always sort by last-played time, independent of the library's selected sort mode. Library and playlist sorting continue to honor the user's chosen order.

- **Legacy SAF move recovery safety**: Migrate an old pending move only when its completed-copy journal exactly matches every source; incomplete or malformed records are downgraded to interrupted so originals are never offered for deletion without verified copies.

- **SAF completion journal integrity**: A source can be marked complete only when its final destination name matches the name already reserved in the operation journal; repeated completion remains idempotent without allowing the recorded name to drift.

- **SAF batch filename reservations**: Include other sources' journaled reservations when choosing names and reject case-insensitive reservation collisions or attempts to silently change an existing source reservation. Provider-assigned names are checked transactionally before being persisted.

- **SAF destination replacement state guard**: Permit destination changes only for operations blocked by a storage-permission failure, preventing active or terminal journal entries from being redirected.

- **SAF operation state transitions**: Validate journal state changes against the operation lifecycle, allowing retries and move approval outcomes while preventing completed or declined operations from regressing to active states.

- **SAF worker input validation**: Preserve source URI entries through WorkManager enqueue and reject null, blank, malformed, non-content, or duplicate sources before creating a journal or touching destination storage.

- **SAF destination-change recovery**: When a permission-blocked operation is redirected to a different folder, clear destination-specific completion markers and reserved names atomically so every source is copied into the new destination. Regranting access to the same folder retains completed work.

- **SAF retry journal validation**: Reject retry records with blank/duplicate source rows, mismatched totals, invalid completed counts, or malformed URIs instead of silently filtering corrupt journal entries.

- **SAF destination filename bounds**: Keep collision-suffixed copy names within the 240-character provider limit, preserve extensions where possible, and avoid truncating UTF-16 surrogate pairs.

- **SAF clipboard URI validation**: Reject a paste when any saved clipboard URI cannot be parsed instead of silently omitting that source and potentially clearing a partially invalid move clipboard.

- **SAF partial move retry**: Remove successfully moved items from the move clipboard after a partial batch, leaving only failed items queued so retrying does not target items that already moved.

- **Tracker sync edge cases**: Preserve sync preferences during library refresh, avoid retry loops for disconnected tracker accounts, and correct conflict collection scope during provider imports.

- Fixed extension crashes when opening extension apps (`AbstractMethodError` / catalogue source compatibility).
- Fixed `RootInstaller` extension installation via `su -c` and main-thread toast dispatch.
- Fixed broken `bouncyPress` touch interception and unstable `item.hashCode()` keys in `AnimeExtensionsScreen` & `MangaExtensionsScreen`.
- Fixed `TrackingScreenModel` to track `airingJob` / `currentJob` and rethrow `CancellationException` cleanly on rapid query/day switches.
- Fixed empty-category `-1` tab index edge case in `LibraryTabs` and missing vertical dividers in `StorageFootprintCard`.
- Added related entries support ([@quickdesh](https://github.com/quickdesh)) ([#2378](https://github.com/aniyomiorg/aniyomi/pull/2378))
- Added a description for the horizontal seek gesture setting ([@kenkoro](https://github.com/kenkoro)) ([#2224](https://github.com/aniyomiorg/aniyomi/pull/2224))
- Added an http server for use in extensions ([@Secozzi](https://github.com/Secozzi)) ([#2348](https://github.com/aniyomiorg/aniyomi/pull/2348), [#2368](https://github.com/aniyomiorg/aniyomi/pull/2368))
- Added support for thumbnail preview when seeking ([@Secozzi](https://github.com/Secozzi)) ([#2343](https://github.com/aniyomiorg/aniyomi/pull/2343))
- Add torrent streaming support ([@Secozzi](https://github.com/Secozzi)) ([#2346](https://github.com/aniyomiorg/aniyomi/pull/2346))
- Add `id:` prefix search to remaining trackers (AniList, Bangumi, Kitsu, MangaUpdates, Shikimori, and Hikka) ([@MajorTanya](https://github.com/MajorTanya)) ([#3776](https://github.com/mihonapp/mihon/pull/3776))
  - Allow `id:` to search for slugs on Kitsu ([@MajorTanya](https://github.com/MajorTanya)) ([#3792](https://github.com/mihonapp/mihon/pull/3792))
- Add support for using the user's chosen rating system for Kitsu ([@MajorTanya](https://github.com/MajorTanya)) ([#3818](https://github.com/mihonapp/mihon/pull/3818))
- Add support for the Year, Month, and Day fields in ComicInfo.xml files for chapter dating ([@MajorTanya](https://github.com/MajorTanya)) ([#3967](https://github.com/mihonapp/mihon/pull/3967))
- Add refresh buttons to trackers in Settings to update displayed usernames (all trackers) & rating systems (where supported) ([@MajorTanya](https://github.com/MajorTanya)) ([#3828](https://github.com/mihonapp/mihon/pull/3828))

- Fixed app and extension update check running again on configuration change ([@AntsyLich](https://github.com/AntsyLich)) ([#3708](https://github.com/mihonapp/mihon/pull/3708))
- Fixed MangaBaka user start/finish dates drifting in negative offset timezones ([@MajorTanya](https://github.com/MajorTanya)) ([#3711](https://github.com/mihonapp/mihon/pull/3711))
- Fixed MangaBaka scores being wrong when score step size was set to > 1 ([@MajorTanya](https://github.com/MajorTanya)) ([#3740](https://github.com/mihonapp/mihon/pull/3740))
- Fixed default category and manga sometimes not getting their category set when restoring a backup ([@Secozzi](https://github.com/Secozzi)) ([#3891](https://github.com/mihonapp/mihon/pull/3891))
- Fixed AniList rate limit ([@MajorTanya](https://github.com/MajorTanya)) ([#3942](https://github.com/mihonapp/mihon/pull/3942))
- Fixed library search when clicking source name in manga info screen ([@choppeh](https://github.com/choppeh)) ([#4002](https://github.com/mihonapp/mihon/pull/4002))
- Fixed entries being incorrectly marked as duplicates when tracked with some trackers ([@Secozzi](https://github.com/Secozzi)) ([#4008](https://github.com/mihonapp/mihon/pull/4008))

## [v0.19.7] - 2026-03-23
Same as v0.19.6

## [v0.19.6] - 2026-03-23

- Merge from mihon until 0.16.5 ([@Secozzi](https://github.com/Secozzi)) ([#1663](https://github.com/aniyomiorg/aniyomi/pull/1663))
  - Merge until latest mihon commits ([@Secozzi](https://github.com/Secozzi)) ([#1693](https://github.com/aniyomiorg/aniyomi/pull/1693))
  - Merge until latest mihon commits (v0.17.0) ([@Secozzi](https://github.com/Secozzi)) ([#1804](https://github.com/aniyomiorg/aniyomi/pull/1804))
  - Merge until latest mihon commits (v0.18.0) ([@Secozzi](https://github.com/Secozzi)) ([#1863](https://github.com/aniyomiorg/aniyomi/pull/1863))
- Remove ACRA crash report analytics ([@jmir1](https://github.com/jmir1)) ([`d3c6a15`](https://github.com/aniyomiorg/aniyomi/commit/d3c6a159d82ca239c10e8f5822c3b2046c5545f2), [`5ae35c8`](https://github.com/aniyomiorg/aniyomi/commit/5ae35c891b90ae927200185641240280effaf667))

## [v0.19.5] - 2026-03-20

- Fix performance regression introduced in v0.19.4 ([@AntsyLich](https://github.com/AntsyLich)) ([#3082](https://github.com/mihonapp/mihon/pull/3082))
- Fix duplicate key crash in duplicate detection ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3040](https://github.com/mihonapp/mihon/pull/3040))
- Fix MangaUpdates HTTP 4XX errors ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3021](https://github.com/mihonapp/mihon/pull/3021))
- Fix WebView JavaScript dialogs popup after screen is closed ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3041](https://github.com/mihonapp/mihon/pull/3041))
- Fix extension actions disappearing after installing and uninstalling in same session ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3049](https://github.com/mihonapp/mihon/pull/3049))

## [v0.19.4] - 2026-02-25

- Fix reader tap zones triggering after scrolling is stopped by tapping ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#2680](https://github.com/mihonapp/mihon/pull/2680))
- Fix shizuku installer not updating installed extensions ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#2697](https://github.com/mihonapp/mihon/pull/2697))
- Fix mass migration not using the same search queries as individual migration ([@AntsyLich](https://github.com/AntsyLich)) ([#2736](https://github.com/mihonapp/mihon/pull/2736))
- Fix reader not saving read duration when changing chapter ([@AntsyLich](https://github.com/AntsyLich), [@KotlinHero](https://github.com/KotlinHero)) ([#2784](https://github.com/mihonapp/mihon/pull/2784))
- Fix pre-1970 upload date display in chapter list ([@MajorTanya](https://github.com/MajorTanya)) ([#2779](https://github.com/mihonapp/mihon/pull/2779))
- Fix crash when trying to install/update extensions while shizuku is not running ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#2837](https://github.com/mihonapp/mihon/pull/2837))
- Fix Add Repo input not taking up the full dialog width ([@cuong-tran](https://github.com/cuong-tran)) ([#2816](https://github.com/mihonapp/mihon/pull/2816))
- Fix migration's selected sources order not preserved ([@AntsyLich](https://github.com/AntsyLich)) ([#2773](https://github.com/mihonapp/mihon/pull/2993))
- Fix migration dialog not showing for consecutive prompts from the same screen ([@AntsyLich](https://github.com/AntsyLich)) ([#2773](https://github.com/mihonapp/mihon/pull/2994))
- Swapped keyEvent listeners for left and right keyboard arrow keys as they were swapped in the code causing the opposite of the desired behavior([@alphastark](https://github.com/alphastark)) ([#2219](https://github.com/aniyomiorg/aniyomi/pull/2219))
- Fix some malformed translated strings that made the player quit when Aniskip was enabled ([@686udjie](https://github.com/686udjie)) ([#2217](https://github.com/aniyomiorg/aniyomi/pull/2217))
- Fix extension install/update stuck at pending ([@AntsyLich](https://github.com/AntsyLich)) ([#3000](https://github.com/mihonapp/mihon/pull/3000))
- Fix crash when downloading multiple chapters with Arabic locale ([@MajorTanya](https://github.com/MajorTanya)) ([#2676](https://github.com/mihonapp/mihon/pull/2676))

## [v0.18.1.2] - 2025-10-28

- Fix Hosters feature detection (again) ([@hollowshiroyuki](https://github.com/hollowshiroyuki)) ([#2216](https://github.com/aniyomiorg/aniyomi/pull/2216))

## [v0.18.1.1] - 2025-10-26

- Fix source Seasons/Hosters feature detection ([@hollowshiroyuki](https://github.com/hollowshiroyuki)) ([#2195](https://github.com/aniyomiorg/aniyomi/pull/2195))
- Fix shared download cache messing up downloaded episodes detection ([@choppeh](https://github.com/choppeh)) ([#2184](https://github.com/aniyomiorg/aniyomi/pull/2184))
- Fix Shikimori anime tracking ([@danya140](https://github.com/danya140)) ([#2205](https://github.com/aniyomiorg/aniyomi/pull/2205))

## [v0.18.1.0] - 2025-10-02

- Fix list view resetting scroll upon exiting child ([@quickdesh](https://github.com/quickdesh)) ([#1982](https://github.com/aniyomiorg/aniyomi/pull/1982))
- Fix episode number parsing ([@Secozzi](https://github.com/Secozzi)) ([#2096](https://github.com/aniyomiorg/aniyomi/pull/2096))
- Fix tracking menu not opening on add to library ([@Secozzi](https://github.com/Secozzi)) ([#2098](https://github.com/aniyomiorg/aniyomi/pull/2098))
- Fix stop/continue anime download button ([@Secozzi](https://github.com/Secozzi)) ([#2099](https://github.com/aniyomiorg/aniyomi/pull/2099))
- Fix creating/restoring backups between mihon and aniyomi ([@Secozzi](https://github.com/Secozzi)) ([#2117](https://github.com/aniyomiorg/aniyomi/pull/2117))

- Fix crash on migration ([@Secozzi](https://github.com/Secozzi)) ([#2079](https://github.com/aniyomiorg/aniyomi/pull/2079))

## [v0.18.0.1] - 2025-07-06

- Set mpv's media-title property ([@Secozzi](https://github.com/Secozzi)) ([#1672](https://github.com/aniyomiorg/aniyomi/pull/1672))
- Add mpvKt to external players ([@Secozzi](https://github.com/Secozzi)) ([#1674](https://github.com/aniyomiorg/aniyomi/pull/1674))
- Add video filters ([@abdallahmehiz](https://github.com/abdallahmehiz)) ([#1698](https://github.com/aniyomiorg/aniyomi/pull/1698))
- Show hours and minutes in relative time strings ([@jmir1](https://github.com/jmir1)) ([`1f3be7b`](https://github.com/aniyomiorg/aniyomi/commit/1f3be7b523136039b3b60213f2cee7959a9367d7))
  - Fix some issues with relative date calculations ([@jmir1](https://github.com/jmir1)) ([`03e1ecd`](https://github.com/aniyomiorg/aniyomi/commit/03e1ecd75edd2ea15dc8732ffeab32c6af26b202))
- Add better auto sub select ([@Secozzi](https://github.com/Secozzi)) ([#1706](https://github.com/aniyomiorg/aniyomi/pull/1706))
- Copy the file location when using ext downloader ([@quickdesh](https://github.com/quickdesh)) ([#1758](https://github.com/aniyomiorg/aniyomi/pull/1758))
- Replace player with mpvKt ([@Secozzi](https://github.com/Secozzi)) ([#1834](https://github.com/aniyomiorg/aniyomi/pull/1834), [#1855](https://github.com/aniyomiorg/aniyomi/pull/1855), [#1859](https://github.com/aniyomiorg/aniyomi/pull/1859), [#1860](https://github.com/aniyomiorg/aniyomi/pull/1860))
  - Move player preferences to separate section ([@Secozzi](https://github.com/Secozzi)) ([#1819](https://github.com/aniyomiorg/aniyomi/pull/1819))
- Implement video hosters ([@Secozzi](https://github.com/Secozzi)) ([#1892](https://github.com/aniyomiorg/aniyomi/pull/1892))
- Add size slider for the "List Display" Mode ([@MavikBow](https://github.com/MavikBow)) ([#1906](https://github.com/aniyomiorg/aniyomi/pull/1906))
  - Make the default list a set size and make browse list scale ([@MavikBow](https://github.com/MavikBow)) ([#1914](https://github.com/aniyomiorg/aniyomi/pull/1914))
- Allow negative brightness values (dimming) ([@jmir1](https://github.com/jmir1)) ([#1915](https://github.com/aniyomiorg/aniyomi/pull/1915))
- Add new lua functions for custom buttons ([@Secozzi](https://github.com/Secozzi)) ([#1980](https://github.com/aniyomiorg/aniyomi/pull/1980))
- Use timestamps provided by extensions ([@Secozzi](https://github.com/Secozzi)) ([#1983](https://github.com/aniyomiorg/aniyomi/pull/1983))
- Add titles to player sheets + consistency with More sheet ([@quickdesh](https://github.com/quickdesh)) ([#2015](https://github.com/aniyomiorg/aniyomi/pull/2015))
- Add script & script-opts editor to player settings ([@Secozzi](https://github.com/Secozzi)) ([#2019](https://github.com/aniyomiorg/aniyomi/pull/2019))
- feat: Get manga and Anime info from tracker ([#188](https://github.com/aniyomiorg/aniyomi/pull/1674))

- Option to disable reader zoom out ([@Splintorien](https://github.com/Splintorien)) ([#302](https://github.com/mihonapp/mihon/pull/302))
- Source name and tracker urls to app generated `ComicInfo.xml` file ([@Shamicen](https://github.com/Shamicen)) ([#459](https://github.com/mihonapp/mihon/pull/459))
- Option to migrate in Duplicate entry dialog ([@sirlag](https://github.com/sirlag)) ([#492](https://github.com/mihonapp/mihon/pull/492))
- Upcoming screen to visualize expected update dates ([@sirlag](https://github.com/sirlag)) ([#420](https://github.com/mihonapp/mihon/pull/420))
  - Only show upcoming updates in the future ([@sirlag](https://github.com/sirlag)) ([#606](https://github.com/mihonapp/mihon/pull/606))
  - Add Quantity Badge to Upcoming Screen ([@Animeboynz](https://github.com/Animeboynz), [@AntsyLich](https://github.com/AntsyLich)) ([#1250](https://github.com/mihonapp/mihon/pull/1250))
- Crash screen error message to the top of the crash log generated from that screen ([@FooIbar](https://github.com/FooIbar)) ([#742](https://github.com/mihonapp/mihon/pull/742))
- Support for 7Zip and RAR5 archives ([@FooIbar](https://github.com/FooIbar)) ([#949](https://github.com/mihonapp/mihon/pull/949))
- Extra configuration options to e-ink page flashes ([@sirlag](https://github.com/sirlag)) ([#625](https://github.com/mihonapp/mihon/pull/625))
- 8-bit+ AVIF image support ([@WerctFourth](https://github.com/WerctFourth)) ([#971](https://github.com/mihonapp/mihon/pull/971))
- Smart update dialog message when no predicted released date exists ([@Animeboynz](https://github.com/Animeboynz)) ([#977](https://github.com/mihonapp/mihon/pull/977))
- Option to copy reader panel to clipboard ([@Animeboynz](https://github.com/Animeboynz)) ([#1003](https://github.com/mihonapp/mihon/pull/1003))
- Copy Tracker URL option to tracker sheet ([@mm12](https://github.com/mm12)) ([#1101](https://github.com/mihonapp/mihon/pull/1101))
- A button to exclude all scanlators in exclude scanlators dialog ([@AntsyLich](https://github.com/AntsyLich)) ([`84b2164`](https://github.com/mihonapp/mihon/commit/84b2164787a795f3fd757c325cbfb6ef660ac3a3))
- Open in browser option to reader menu ([@mm12](https://github.com/mm12)) ([#1110](https://github.com/mihonapp/mihon/pull/1110))
  - Reorder reader menu overflow items ([@AntsyLich](https://github.com/AntsyLich)) ([`788235f`](https://github.com/mihonapp/mihon/commit/788235feeca241228eac0561339dd07b5ea0b77d))
- Option to skip downloading duplicate read chapters ([@shabnix](https://github.com/shabnix)) ([#1125](https://github.com/mihonapp/mihon/pull/1125))
- Add confirmation dialog when adding repo via URI ([@Animeboynz](https://github.com/Animeboynz)) ([#1158](https://github.com/mihonapp/mihon/pull/1158))
- Add "show entry" action to download notifications ([@mm12](https://github.com/mm12), [@AntsyLich](https://github.com/AntsyLich)) ([#1159](https://github.com/mihonapp/mihon/pull/1159))
- Option to update trackers when chapter marked as read ([@Animeboynz](https://github.com/Animeboynz), [@AntsyLich](https://github.com/AntsyLich)) ([#1177](https://github.com/mihonapp/mihon/pull/1177), [#1365](https://github.com/mihonapp/mihon/pull/1365), [#1374](https://github.com/mihonapp/mihon/pull/1374))
- Toast to restart app when User-Agent is changed ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#1204](https://github.com/mihonapp/mihon/pull/1204))
- Added more profile compilation status (p) ([`c8bb78d`](https://github.com/mihonapp/mihon/commit/c8bb78d91afc2824baaca999f0095559c49d1306))
- Add option to opt out of Analytics and Crashlytics ([@Animeboynz](https://github.com/Animeboynz)) ([#1237](https://github.com/mihonapp/mihon/pull/1237))
  - Rework Firebase setup ([@AntsyLich](https://github.com/AntsyLich)) ([`15e3f28`](https://github.com/mihonapp/mihon/commit/15e3f28aa36bec3c31f212c572ab57ce960ead182f7ca))
- Added random library sort ([@jackhamilton](https://github.com/jackhamilton)) ([#1317](https://github.com/mihonapp/mihon/pull/1317))
  - Make sure random library sort is at the bottom ([@AntsyLich](https://github.com/AntsyLich)) ([`2e2c8d3`](https://github.com/mihonapp/mihon/commit/2e2c8d36c1e23bf274c7c19f1242e14b0c7afbc1))
- Confirmation dialog when removing privately installed extensions ([@Animeboynz](https://github.com/Animeboynz), [@AntsyLich](https://github.com/AntsyLich)) ([#1320](https://github.com/mihonapp/mihon/pull/1320))
- Option to backup non-library read entries ([@Animeboynz](https://github.com/Animeboynz), [@jobobby04](https://github.com/jobobby04), [@AntsyLich](https://github.com/AntsyLich)) ([#1324](https://github.com/mihonapp/mihon/pull/1324))

- Relative date for up to a week in the future ([@sirlag](https://github.com/sirlag)) ([#415](https://github.com/mihonapp/mihon/pull/415))
- Advance setting to install custom color profiles ([@wwww-wwww](https://github.com/wwww-wwww)) ([#523](https://github.com/mihonapp/mihon/pull/523))

- Copy extension debug info when clicking logo or name in the extension details screen ([@MajorTanya](https://github.com/MajorTanya)) ([#271](https://github.com/mihonapp/mihon/pull/271))

### Changed
- Development documentation: remove obsolete GitHub Actions/CI and automatic APK-release instructions; document manual-only verification and release policy, mark the old APK build plan superseded, and ignore local signing credentials and keystore files.

- Player: persist the final episode position and history from the process lifecycle scope during `onCleared`, because the ViewModel scope is already canceled at that point.
- Player: handle unavailable local torrent content URIs without a null-pointer crash and close the opened stream after upload.
- Player: resolve incognito mode for each loaded anime instead of caching the first source's privacy state for the ViewModel lifetime; remove blocking repository calls from player initialization and propagate cancellation correctly.
- Downloads: restore persisted Anime/Manga queue entries with their suspending repository APIs instead of nesting `runBlocking` inside suspend restoration.
- Downloads: use the app's supervised application coroutine scope for Anime download-manager background work, so one failed cleanup operation cannot permanently cancel later manager tasks.
- Downloads: move Manga's Start now lookup off the caller thread and apply queue mutations on Main, avoiding a blocking database lookup and duplicate queue insertion races.
- Tracker documentation: align the rebuild research capability summary with the actual MyAnimeList, Kitsu, Shikimori, Bangumi, Simkl, MangaBaka, Hikka and partial Trakt import implementations; clarify AniList's current import limitation.
- Tracker: surface local-library read failures in the tracker sync report instead of letting the initial library load crash the screen; correct the documented full-import provider list.
- Backup: report a missing content stream as a recoverable invalid-backup error instead of crashing with a null-pointer exception.
- Tracker: preserve provider records with distinct remote IDs even when titles collide, fall back to local database IDs when remote IDs are absent, rebase other provider queues when accepting a remote conflict, and surface corrupt local snapshots instead of silently resetting the library. Reconcile account-import and sync capability documentation with implemented adapters.
- Library UI: preserve conditional sync actions in the overflow menu, fix callback nullability, and reconcile source-tab/extension search IDs with their current APIs.
- Profile/settings: correct the profile ViewModel constructor, evaluate tablet layout during composition, and restore the settings search icon import.
- Player: restore local-file playback through the network-stream player path, including playlist navigation, and migrate the local-video browser/settings routes to Navigation3.
- Stats/feed: migrate the profile stats model and tab off Voyager, and use the ViewModel coroutine scope for feed loading.
- Library: align next-unread/next-unseen selection with the current download-manager filter contract, restore ordered unseen-episode selection, and clear secret-library selection/dialog state when relocking.
- Build: reconcile Settings and Browse navigation with the current Navigation3 routes; repair duplicate SyncYomi helpers, library category state, and anime/manga download-cache declarations; align extension search with the current loaded/not-loaded extension models.
- Tracker: fix duplicate TrackerManager provider declarations and initialize the Comick provider.
- Support: remove Discord-only community links; keep the app free of Discord integrations.
- Build compatibility: sync current navigation, settings, and resource definitions with Animetail; retain Aniyomi Plus-only Network Stream, Tracker, and local media strings.
- Build: restore malformed core screens from the exact imported Animetail source snapshot, strip Discord-only hooks, and repair the custom Kitsu, tracker-dialog, network-stream, and player-button syntax.
- Reader: use the shared `AppAlertDialog` wrapper so reader help and loading dialogs follow the app's in-window overlay implementation when a host is available.
- Build: restore ReaderActivity from the matching Animetail source, remove malformed duplicated Compose declarations, and retain the in-window AlertDialog wrapper without reintroducing Discord.
- Build: update Metro to 1.6.1 for the latest Kotlin compiler-plugin fixes and remove a duplicate Kitsu API client declaration that blocked clean compilation.
- Build: repair the reader app-bar Compose block and restore the draggable-card foreground color resource required by download layouts.

- Fixed SQLDelight adapters for deleted history timestamps and safely handled nullable history-duration aggregates during compilation.
- Build: align batch category creation with the current NewCategory repository contract and use Compose Material icon vectors supported by presentation-core.
- Build: restore the complete insets-aware Scaffold and valid tab layout, add Compose Material and Material Symbols dependencies, and repair lazy-list imports.
- Build: restore missing category imports and the legacy storage URI migration helper needed by the domain layer.
- Database: reconcile manga history queries and views with the normalized `manga`/`chapter` schema, retain history read-duration and pagination APIs, add soft-delete timestamps with migration 48, and remove obsolete legacy category SQL and drop its unused table in migration 48.
- Database: map Anime history soft-delete timestamps as `Date` so repository reset operations match generated SQLDelight parameter types.
- Build: upgrade the image decoder to API version 18 required by animated-page and HDR decoding calls.
- Database: add the missing nullable `animehistory.deleted_at` column to the AnimeDatabase schema and migration 150, enabling soft-delete history queries.
- Build: correct the Injekt JitPack coordinate and use Compose Grid 2.0.0, which matches the current `com.cheonjaeung.compose.grid` group; fixes dependency resolution for release variants.
- Build configuration: restore upstream variant metadata providers and the ApplicationVariant buildConfigField adapter while preserving Aniyomi Plus signing and package configuration.
- Build logic: keep the upstream provider-based commit metadata extensions and remove the duplicate legacy commit-count/SHA extensions; retain the fork's build-time helper import.
- Build configuration: restore upstream version aliases for AndroidX Window and Apollo dependencies so imported version-catalog entries resolve during Gradle configuration.
- Upstream import follow-up: restore all 37 fork-side modify/delete decisions from the pre-import parent, including fork-deleted Discord integration files and fork-modified download, cache, cast, and navigation code.
- Imported compatible upstream source changes through Animetail Preview r10106 (source commit 7bee7f1), retaining fork-side conflict resolutions.
- Tracker provider Home: keep In progress and planned entries alphabetically ordered, stop treating provider sync time as a recent-title recommendation, and base Recently changed on local modification time. Recently completed now requires a completed provider status.
- Tracker provider Home: add focused tests for alphabetical ordering, local-change recency, completed-state filtering, and provider-score ranking.
- History: expose accessible custom actions for Open details, Resume, Library membership, mark watched/read, and remove from history on each history row. These provide non-swipe alternatives for assistive-technology users while preserving the existing row click and long-press behavior. Source-level implementation; verification pending.
- History: add JSON and CSV export for Anime and Manga history through Android's Storage Access Framework. Users choose the destination; JSON includes schema version and media type. Exported fields are limited to history IDs, title, episode/chapter details, source ID, timestamp, and completion state. Source-level implementation; compile/runtime verification pending.
- History: add a session-only per-source filter to the Anime and Manga History overflow menu. It offers All sources and the sources present in the current history result, and composes with time, completion, and text-search filters. Source-level implementation; compile/runtime verification pending.
- History: capture each date group's immutable key in its sticky-header content lambda so collapse state and counts remain associated with the correct section during lazy composition. Source-level correction; runtime verification pending.
- History: fix the collapsed-group rendering scope so the active date key is declared in the lazy-list builder, not the group-count calculation. Add explicit Foundation opt-in for the date header's combined click/long-click handling. Source-level correction; compilation remains unverified.
- History: date headers now support a transient swipe-left reveal of the absolute date and swipe-right dismissal; tapping collapses/expands the group and long-press selects the date group. Source-level implementation; compile/runtime verification pending.
- History: add persisted collapsible Day/Week/Month groups to Anime and Manga History; collapsed headers show the number of visible entries. Source-level implementation; compile/runtime verification pending.
- History: repair missing Day/Week/Month grouping-state and setter parameters between the Anime/Manga screen wrappers and their content composables; the grouping menu is now wired through the screen boundary. Source-level fix; compile/runtime verification pending.
- History: give Anime and Manga tabs independent saveable lazy-list states so scroll position and sticky-date context can be restored when returning to each tab. Source-level implementation; runtime verification pending.
- History: fix the date-header selection callback in both Anime and Manga History so tapping a date selects the correct date group.
- History: ensure inline search respects the Hide completed filter in both Anime and Manga tabs.
- History: add a persisted Relative/Absolute date display toggle; absolute dates use dd/MM/yy formatting.
- History: add a persisted Hide completed entries toggle for Anime/Manga history, based on the watched/read state of individual history entries.
- History: add In progress and Completed quick filters based on the watched/read state of each history episode/chapter, alongside existing time and Library filters.
- History: add inline session-only search from the History overflow menu; filter by Anime/Manga title, episode/chapter name, source name, or source ID, with the existing no-results state.
- Library: add a separate non-destructive Remove from Library action for selected Anime/Manga, with a 4-second Undo. It changes only Library membership and leaves downloads, local files, entry metadata, and history untouched.
- History: bulk favorite results now report skipped Anime/Manga entries (duplicates, missing entries, failed updates, or manual category selection required); Undo appears only when at least one change succeeded.
- History: bulk Anime/Manga favorite changes now run as one operation and show one aggregate Undo action restoring each item's previous Library membership. Duplicate matches and entries requiring manual category selection are skipped.
- History: show a 4-second Undo snackbar when a swipe changes an entry's Library membership; restore its previous favorite state when Undo is selected.
- History: add a Library-style bulk-selection action bar for Anime and Manga with select all, favorite toggle, mark watched/read, bulk delete, selected count, and Done/clear-selection action.
- History: replace per-row favorite/delete buttons with swipe-right favorite and swipe-left delete; keep long-press selection and shorten the existing Undo snackbar to 4 seconds.
- Navigation: show every label when bottom-bar labels are enabled, retain only the selected label when disabled, and keep Icons Only strictly icon-only.
- Navigation: shared appearance-aware navigation surfaces use the NAVIGATION blur category; FloatingIslandGlassPill uses that surface, while HomeScreen's Material 3 NavigationBar retains its theme-derived container and content colors.
- Navigation: apply the standard bar's rounded top shape to the Material surface itself as well as its appearance layer, preventing rectangular surface bleed at the corners.
- Menus: route app-bar and Library overflow items through the shared Animetail dropdown-item component.
- Sorting: standardize local-media sort choices on the shared checked menu-item presentation while retaining all existing sort orders.
- Standardize app-bar overflow menus and shared dropdown sizing/item presentation to match original Animetail; preserve existing menu actions and custom workflows.
- Route the Library overflow menu through the shared Animetail-style dropdown component.
- Restore the original Animetail three-dot overflow menu presentation on Anime and Manga detail screens while preserving all Aniyomi Plus actions.

- Build: fix Tracker/History/Library compile errors by restoring missing Compose unit imports, making the history date label composable, using an explicit Hide completed toggle callback, and replacing unavailable MaterialSymbols imports with existing Compose Material icons.

- Downloads Library: add typed title/file/catalog/state models, tested filtering/sorting/playback/storage rules, downloaded-file indexing, video and Matroska metadata extraction, and local Anime/Manga adapters backed by the existing download caches and repositories. Connect the adapters to the Anime/Manga Library screens and expose both from the corresponding Download Queue app bars, including when the queue is empty. Titles assigned to hidden categories are excluded using the fork's existing hidden-category flag; casting and device verification remain pending.

- Reader: add a setting to hide the auto-scroll/retry tools; auto-scroll stops while the control is hidden so it cannot continue without a visible stop action.

- Player/Tracker: update remote tracker progress only once when an episode first crosses the watched threshold; switching to another episode re-arms completion without duplicate requests from later playback ticks.

- SyncYomi: identify each sync request with the stable device ID, device name, Aniyomi Plus app name and app version on both downloads and uploads.

- Sync: trigger app-start sync on the first process start and app-resume sync only on subsequent foreground resumes; do not start an app-start sync when the app stops. Preserve independent Anime seen/open trigger preferences when saving sync settings.

- Tracker: replace the global seven-destination shell with Home, Library, Discover, and Profile; move Services, Sync center, Statistics, and Settings under Profile.
- Tracker provider workspaces: add the same four primary destinations, provider-scoped Anime/Manga selection, page-aware Search/Sort/overflow actions, provider-specific Library status filters and linked-title detail dialogs. Home surfaces real in-progress/planned entries and local sync activity; Profile contains separate Statistics, Settings, Sync activity and Sync queue subpages.
- AniList: add provider-specific Home, Library, Discover, and Profile pages; retain real AniList catalogue search/add, list editing, statistics, and airing schedule data. Profile contains separate Statistics and Settings subpages, and the shared toolbar routes Discover search to the real catalogue endpoint.

- UI: formalize original Animetail as the single app-wide design language; Tracker provider workspaces now consume shared Animetail spacing, shape, and semantic surface tokens instead of defining a separate visual system. This is a progressive migration, not a claim that every legacy screen has already been converted.
- Tracker provider workspaces: replace oversized tinted headers and filter chips with compact provider identity, live connection/sync metadata, and a native horizontally scrollable section tab bar while preserving each provider's existing sections and backend actions.
- Tracker: replace the filter-chip page switcher with a native scrollable section tab bar and refine the Overview into a compact dashboard for local library totals, connected services, offline-first sync status, conflicts, and import actions.

- Download queue: restore the transfer/active state contract shared by the anime downloader and queue UI, and add the missing per-source concurrency preference consumed by the manga downloader.

- History: 3-dot overflow menu replaces clean button (filter / favorite-only / clear-all); total-entry count removed; cards compressed; date strip stays pinned below the filters and updates on scroll.
- Add `history_favorite_only` and `history_clear_all` for the History overflow menu.
- Tracker > AniList Stage 3: stats block (mean score, totals, status distribution, score histogram), airing schedule section, last-sync timestamp, inline error retry, not-logged-in CTA.
- Tracker > AniList: workspace list/edit sheet plus remote AniList search and add-to-list flow with status selection; results identify entries already in the local AniList list.
- Tracker: replaced the mixed Discover destination with a dedicated seven-section application shell, provider directory, and local-library statistics.

- Popup migration: dialogs, sheets, and menus moved to in-window overlays so Haze blur applies to them; remaining platform-window popups keep translucent fallback.
- Appearance: renamed Frost Glass to Blur; enabled category-gated Haze on in-window navigation bars, AppBar/Library/Browse/LocalVideo top bars and strips, shared cards/pills/buttons and player controls; Reader/LocalVideo surfaces use the matching top-bar/control categories, with translucent fallback where native media layers cannot provide a Compose backdrop; added advanced quality, tint opacity and per-category controls. AUTO caps blur intensity at 10 dp below a 192 MB memory class.
- Appearance: provide a shared Haze state through TachiyomiTheme and install InWindowOverlayRoot at Activity/ComposeView content roots; Local Video uses a transparent Scaffold while MainActivity retains its themed root Scaffold background.

- UI: migrated shared AdaptiveSheet, AppAlertDialog, Dialog/BasicAlertDialog wrappers and shared DropdownMenu to in-window overlays; activity roots now place the overlay host after a full-root Haze source. Dialog and menu public call signatures remain compatible for migrated call sites.
- Entry Details: boxed info, action, description, character, related, episode and chapter sections with `entryDetailsSection()` using the centralized corner token; inactive actions now use neutral on-surface-variant colors.
- Browse/Sources: neutral flat source rows, neutral group headers, removed card gaps, neutral tab/pill styling.
- Download queue: compact flat neutral header, removed divider, SegmentedPillSwitcher tabs, standard empty state.
- Local Video Browser: expanded Sort & View Options dialog with separate folder/video sorting, asc/desc, Album/Tree view mode, List/Grid layout, independent 1–10 grid columns for folders and videos, and per-mode selectable metadata fields; Details dialog shows codec/resolution/size/duration when available.
- Navigation: standard bottom nav bar restyled to match the Play Video File nav bar with 28.dp curved top corners.
- History: flat cardless rows, single-line ellipsized titles, always-visible Favorite and Delete actions, and progress bars along thumbnail bottoms (shared by Anime and Manga).
- Settings → Library: category settings (Default category, global update categories) moved into the Categories screen; entry renamed to "Categories".
- Library: category tabs can be long-pressed and dragged to reorder; order persists via the same reorder path as Edit Categories; pager stays synced to the viewed category; pinned first category cannot be moved.
- Categories: added multi-select mode with action bar (rename single, bulk delete with bulk confirm, select all) inside category tabs; Default and uncategorized categories pinned; fixed reorder overscroll bounds.
- Categories: merged Edit Anime/Manga Categories into one Edit Categories entry with Anime/Manga pill switcher; removed category colors and row indicator; clamped category reorder indices.
- Settings → Appearance: removed Live Theme Preview; removed Liquid Glass appearance mode; replaced Global material style with Frost Glass toggle; blur slider shown only when Frost Glass is enabled; migrated saved Liquid Glass to Frost Glass.
- UI: normalized app-wide typography, settings rows, group headers, surfaces, and floating nav bar to a compact flat neutral style (accent reserved for interactive/selected states).
- More → Settings → Player: main Player settings list now uses the standard shared settings UI (PreferenceScreen, PreferenceGroup headers, standard app bar) matching other settings pages.
- More: Network Stream entry moved from the More tab into the Play Video File overflow menu (mpvEx-style grouping). Network Stream functionality itself is unchanged.
- Performance: player caches sized by device memory class, event channel bounded, resume-position persistence throttled and event-driven.
- Performance: throttled player position UI updates, gated seekbar wave animation on control visibility, debounced LocalVideo ON_RESUME rescan, and moved playlist preference reads off the composition path.
- Motion: reader app bars and player bottom-right controls now use shared DS.Motion specs.
- More → Play Video File: selection action bar moved from bottom to top app bar (mpvEx style).
- More → Play Video File: sort control now opens a dedicated dialog instead of a dropdown menu.
- More → Play Video File: metadata chips in grid card show only in single-column mode, matching mpvEx behavior.
- Appearance: Blur mode uses the Haze backdrop when its NAVIGATION/TOP_BAR/CARD/CONTROL category is enabled and a source is available; Standard mode keeps normal theme surfaces, and surfaces without an active Haze effect retain their configured tinted background.
- More → Play Video File: empty, loading, and permission-required states aligned with mpvEx layout; state actions and behavior preserved.
- More → Play Video File: video thumbnail container and shape aligned with the shared design system (appearance-aware surface, 12dp radius).
- More → Play Video File: video grid card container, shape, selection tint, duration/progress overlays, and title/metadata hierarchy aligned with mpvEx grid card; playback and click handlers preserved.
- More → Play Video File: video list row container, shape, selection tint, thumbnail sizing, overlays, and title/metadata hierarchy aligned with mpvEx list row; playback and click handlers preserved.

- **Download and playback settings surfaces**: Refreshed the Download Queue, Storage, and Play Video pages while keeping them within the app's shared visual language.
- **Native build setup**: Configure the Rust core for the `aarch64-linux-android` target before the native library build. The JDK 21 APK workflow was part of the historical CI setup and is no longer present.

- Update default user agent to Chrome 149 ([@AntsyLich](https://github.com/AntsyLich)) ([#3678](https://github.com/mihonapp/mihon/pull/3678))

- Detect Shizuku with permission check ([@Small-Ku](https://github.com/Small-Ku)) ([#3565](https://github.com/mihonapp/mihon/pull/3565))

- Change all reference of extension repo to extension store ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Change the term "Obsolete" to "Orphaned" for extensions ([@AntsyLich](https://github.com/AntsyLich)) ([#3383](https://github.com/mihonapp/mihon/pull/3383))
- Don't use GMS to detect if GMS is available ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3525](https://github.com/mihonapp/mihon/pull/3525))

- Change the term "extension repo" to "extension store" ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Change the term "Obsolete" to "Orphaned" for extensions ([@AntsyLich](https://github.com/AntsyLich)) ([#3383](https://github.com/mihonapp/mihon/pull/3383))
- Remove text limit of manga notes ([@AntsyLich](https://github.com/AntsyLich)) ([#3410](https://github.com/mihonapp/mihon/pull/3410))
- Tweak Catppuccin color scheme for clarity ([@xenitane](https://github.com/xenitane)) ([#3436](https://github.com/mihonapp/mihon/pull/3436))
- Update app shortcuts to use app icon color scheme ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#2835](https://github.com/mihonapp/mihon/pull/2835))

- Don't prompt users to enable Google Play services if disabled or unavailable ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3152](https://github.com/mihonapp/mihon/pull/3152))
- Make "Support Us" more prominent in More screen ([@AntsyLich](https://github.com/AntsyLich)) ([#3196](https://github.com/mihonapp/mihon/pull/3196))

- Retry in reader now redownloads image ([@AntsyLich](https://github.com/AntsyLich)) ([#3089](https://github.com/mihonapp/mihon/pull/3089))

- Update tracker icons ([@AntsyLich](https://github.com/AntsyLich)) ([#2773](https://github.com/mihonapp/mihon/pull/2773))
- Add a small increment to chapter number before comparison to fix progress sync issues for Suwayomi ([@cpiber](https://github.com/cpiber)) ([#2657](https://github.com/mihonapp/mihon/pull/2675))
- Add all pages of adjacent chapters in the UI instead of only the first or last three ([@AntsyLich](https://github.com/AntsyLich)) ([#2995](https://github.com/mihonapp/mihon/pull/2995))
- Going back now first clears search query on browse extension tab ([@cuong-tran](https://github.com/cuong-tran)) ([#2906](https://github.com/mihonapp/mihon/pull/2906))
- Automatic library updates now run even when connected to a VPN ([@AntsyLich](https://github.com/AntsyLich)) ([#2773](https://github.com/mihonapp/mihon/pull/2773))

- Read archive files from memory instead of temporarily extracting to internal storage ([@FooIbar](https://github.com/FooIbar)) ([#326](https://github.com/mihonapp/mihon/pull/326))
  - Fix dual page split ([@FooIbar](https://github.com/FooIbar)) ([#485](https://github.com/mihonapp/mihon/pull/485))
- Bump default user agent ([@AntsyLich](https://github.com/AntsyLich)) ([`8160b47`](https://github.com/mihonapp/mihon/commit/8160b47ff5fbbd9b32caeb462b5be881fabd3449))
- Wait for sources to be initialized before performing source related tasks ([@jobobby04](https://github.com/jobobby04)) ([`a08e03f`](https://github.com/mihonapp/mihon/commit/a08e03f5cbf3f4e6be1de35f97ef8ebb26a1210e))
- Duplicate entry dialog UI ([@sirlag](https://github.com/sirlag)) ([#492](https://github.com/mihonapp/mihon/pull/492))
- Extension trust system
  - Store extension repo details from `repo.json` in database ([@sirlag](https://github.com/sirlag)) ([#506](https://github.com/mihonapp/mihon/pull/506))
    - Fix extension repo migration not triggering ([@AntsyLich](https://github.com/AntsyLich)) ([`9672ea8`](https://github.com/mihonapp/mihon/commit/9672ea8b1b06f464800e310c96e060ead182f7ca))
    - Refactor the ExtensionRepoService to use DTOs ([@MajorTanya](https://github.com/MajorTanya)) ([#573](https://github.com/mihonapp/mihon/pull/573))
    - Fix extension repo name is used to construct URL instead of baseUrl ([@MajorTanya](https://github.com/MajorTanya)) ([#572](https://github.com/mihonapp/mihon/pull/572))
    - Fix crash with `TypeReference` issue when creating extension repo ([@AntsyLich](https://github.com/AntsyLich)) ([#574](https://github.com/mihonapp/mihon/pull/574), [`e020ae5`](https://github.com/mihonapp/mihon/commit/e020ae5ed558e80742ef0ad8bfa0f69af0959d5a))
      - Fix mishap in [`e020ae5`](https://github.com/mihonapp/mihon/commit/e020ae5ed558e80742ef0ad8bfa0f69af0959d5a) ([@AntsyLich](https://github.com/AntsyLich)) ([`6965e59`](https://github.com/mihonapp/mihon/commit/6965e59a643c67a2bf81b3c69ec70268e5da5797))
    - Backup and Restore ([@Animeboynz](https://github.com/Animeboynz)) ([#1057](https://github.com/mihonapp/mihon/pull/1057))
  - Trust extension by repo ([@AntsyLich](https://github.com/AntsyLich)) ([#570](https://github.com/mihonapp/mihon/pull/570))
- From M2 ripple to M3 ([@FooIbar](https://github.com/FooIbar)) ([#675](https://github.com/mihonapp/mihon/pull/675))
- Increased continue reading button size ([@AntsyLich](https://github.com/AntsyLich), [@Animeboynz](https://github.com/Animeboynz)) ([`e17f70f`](https://github.com/mihonapp/mihon/commit/e17f70f7226ea031fc1f962c9dfea3e404ba53ad))
- Global search "Has result" choice is now sticky ([@AntsyLich](https://github.com/AntsyLich)) ([`5a61ca5`](https://github.com/mihonapp/mihon/commit/5a61ca5535fe0d9e8e7bcb9e665ba2f9cb0cf649))
- Make category backup/restore not dependant on library backup ([@AntsyLich](https://github.com/AntsyLich)) ([`56fb4f6`](https://github.com/mihonapp/mihon/commit/56fb4f62a152e87a71892aa68c78cac51a2c8596))
- Rename backup restore error log file ([@AntsyLich](https://github.com/AntsyLich)) ([`2858ef8`](https://github.com/mihonapp/mihon/commit/2858ef835fec8d7278b1d0cad1b5664104d1e4b0))
- Keyboard type in add extension repo dialog ([@xbjfk](https://github.com/xbjfk)) ([#764](https://github.com/mihonapp/mihon/pull/764))
- Adjust collapse/open animation on manga description ([@AntsyLich](https://github.com/AntsyLich), [@ivaniskandar](https://github.com/ivaniskandar)) ([`1c16fc7`](https://github.com/mihonapp/mihon/commit/1c16fc79c2ac4c4be30308fed84ffb371dab5902))
- Kitsu domain to `kitsu.app` ([@MajorTanya](https://github.com/MajorTanya)) ([#1106](https://github.com/mihonapp/mihon/pull/1106))
- Respect privacy settings in extension update notification ([@Animeboynz](https://github.com/Animeboynz)) ([#1156](https://github.com/mihonapp/mihon/pull/1156))
- Hide keyboard when a Tracker SearchResultItem is clicked ([@Animeboynz](https://github.com/Animeboynz)) ([#1168](https://github.com/mihonapp/mihon/pull/1168))
- Enable 'Split Tall Images' by default ([@Smol-Ame](https://github.com/Smol-Ame)) ([#1185](https://github.com/mihonapp/mihon/pull/1185))
- Ignore "intent://" urls on webview ([@bapeey](https://github.com/bapeey)) ([#1193](https://github.com/mihonapp/mihon/pull/1193))
- Make reader chapter navigator slightly wider on small screens (p) ([#1202](https://github.com/mihonapp/mihon/pull/1202))
- Re-enable fetching chapters list for entries with licenced status ([@Animeboynz](https://github.com/Animeboynz)) ([#1230](https://github.com/mihonapp/mihon/pull/1230))
- Change casing for Extention Repos String ([@Animeboynz](https://github.com/Animeboynz)) ([#1248](https://github.com/mihonapp/mihon/pull/1248))
- Retain remote last chapter read if it's higher than the local one for EnhancedTracker ([@brewkunz](https://github.com/brewkunz)) ([#1301](https://github.com/mihonapp/mihon/pull/1301))
- Adjust expandable fab animation (p) ([`eb6092b`](https://github.com/mihonapp/mihon/commit/eb6092bd0cfa09694985a8bafdd8bbf2815190a1))
- "Invalidate downloads index" to "Reindex downloads" ([@AntsyLich](https://github.com/AntsyLich)) ([`d2afbfe`](https://github.com/mihonapp/mihon/commit/d2afbfe4ede283076aae40633c79c3f90b4390e7))

- Permanently enable 32-bit color mode ([@wwww-wwww](https://github.com/wwww-wwww)) ([#523](https://github.com/mihonapp/mihon/pull/523))

- Don't include custom user agent for MAL (circumvents MAL block) ([@AntsyLich](https://github.com/AntsyLich)) ([`085ad8d`](https://github.com/mihonapp/mihon/commit/085ad8d44637c375a8ed24aba3a6f75f5b0cc9ee))

## [v0.18.0.0] - 2025-07-05

- Fix enhanced tracking for jellyfin ([@Secozzi](https://github.com/Secozzi)) ([#1656](https://github.com/aniyomiorg/aniyomi/pull/1656), [#1658](https://github.com/aniyomiorg/aniyomi/pull/1658))
- Use different status strings for anime trackers ([@jmir1](https://github.com/jmir1)) ([`74b32a3`](https://github.com/aniyomiorg/aniyomi/commit/74b32a3a0b323ed2f6f7929e131dcb4901e7bf9b))
- Fix Shikimori tracking for anime ([@jmir1](https://github.com/jmir1)) ([`58817c7`](https://github.com/aniyomiorg/aniyomi/commit/58817c724e2808072ff273329cee261d12084927))
- Group updates by date and not time ([@jmir1](https://github.com/jmir1)) ([`c83ebf3`](https://github.com/aniyomiorg/aniyomi/commit/c83ebf322f48d41ca1ad0105262160ecb7cde991))
- Fix airing time not showing ([@Secozzi](https://github.com/Secozzi)) ([#1720](https://github.com/aniyomiorg/aniyomi/pull/1720))
- Don't invalidate anime downloads on startup ([@Secozzi](https://github.com/Secozzi)) ([#1753](https://github.com/aniyomiorg/aniyomi/pull/1753))
- Fix hidden categories getting reset after delete/reorder ([@cuong-tran](https://github.com/cuong-tran)) ([#1780](https://github.com/aniyomiorg/aniyomi/pull/1780))
- Fix episode progress not being saved and duplicate tracks ([@perokhe](https://github.com/perokhe)) ([#1784](https://github.com/aniyomiorg/aniyomi/pull/1784), [#1785](https://github.com/aniyomiorg/aniyomi/pull/1785))
- Fix subtitle select not matching two letter language codes ([@Secozzi](https://github.com/Secozzi)) ([#1805](https://github.com/aniyomiorg/aniyomi/pull/1805))
- Fix potential intent extra npe ([@quickdesh](https://github.com/quickdesh)) ([#1816](https://github.com/aniyomiorg/aniyomi/pull/1816))
- Fix history date header duplication ([@quickdesh](https://github.com/quickdesh)) ([#1817](https://github.com/aniyomiorg/aniyomi/pull/1817))
- Fix migrations not getting context correctly ([@Secozzi](https://github.com/Secozzi)) ([#1820](https://github.com/aniyomiorg/aniyomi/pull/1820))
- Fix various issues due to replacing the player with mpvKt
  - Fix gesture seeking not seeking to start and end ([@perokhe](https://github.com/perokhe)) ([#1865](https://github.com/aniyomiorg/aniyomi/pull/1865))
  - Fix crash when opening player settings in tablet ui ([@Secozzi](https://github.com/Secozzi)) ([#1868](https://github.com/aniyomiorg/aniyomi/pull/1868))
  - Fix episode list in player not respecting filters & crash when exiting while stuff is loading ([@Secozzi](https://github.com/Secozzi)) ([#1869](https://github.com/aniyomiorg/aniyomi/pull/1869))
  - Fix episode being marked as seen at start ([@perokhe](https://github.com/perokhe)) ([#1871](https://github.com/aniyomiorg/aniyomi/pull/1871))
  - Fix player not being paused when loading tracks after changing quality ([@Secozzi](https://github.com/Secozzi)) ([#1878](https://github.com/aniyomiorg/aniyomi/pull/1878))
  - Fix lag when toggling player ui ([@Secozzi](https://github.com/Secozzi)) ([#1887](https://github.com/aniyomiorg/aniyomi/pull/1887))
  - Fix audio selection not working on external audio tracks ([@Secozzi](https://github.com/Secozzi)) ([#1901](https://github.com/aniyomiorg/aniyomi/pull/1901))
  - Reset "hide player controls time" when pressing custom button ([@Secozzi](https://github.com/Secozzi)) ([#1902](https://github.com/aniyomiorg/aniyomi/pull/1902))
  - Don't unpause on share and save ([@Secozzi](https://github.com/Secozzi)) ([#1905](https://github.com/aniyomiorg/aniyomi/pull/1905))
  - Fix player pausing with gesture seek ([@perokhe](https://github.com/perokhe)) ([#1916](https://github.com/aniyomiorg/aniyomi/pull/1916))
  - Fix potential npe issues with mpv-lib ([@Secozzi](https://github.com/Secozzi)) ([#1921](https://github.com/aniyomiorg/aniyomi/pull/1921))
  - Dismiss chapter sheet on chapter select ([@Secozzi](https://github.com/Secozzi)) ([#1976](https://github.com/aniyomiorg/aniyomi/pull/1976))
  - Fix some issues caused by [`10e28cc`](https://github.com/aniyomiorg/aniyomi/commit/10e28cc4092758cf38d27cc14aadf539698738f2) ([@Secozzi](https://github.com/Secozzi)) ([#1981](https://github.com/aniyomiorg/aniyomi/pull/1981))
  - Fix npe issue caused in player controls ([@Secozzi](https://github.com/Secozzi)) ([#1986](https://github.com/aniyomiorg/aniyomi/pull/1986))
- Replace some manga strings with respective anime strings ([@perokhe](https://github.com/perokhe)) ([#1864](https://github.com/aniyomiorg/aniyomi/pull/1864))
- Open correct tab from extension update notifications ([@jmir1](https://github.com/jmir1)) ([`161471d`](https://github.com/aniyomiorg/aniyomi/commit/161471d94a2350c0c983eeeccd3b7ac0dc66d429))
- Fix sub-auto not loading all external subtitle files ([@perokhe](https://github.com/perokhe)) ([#1866](https://github.com/aniyomiorg/aniyomi/pull/1866))
- Fix `ALSearchItem.format` nullability ([@Secozzi](https://github.com/Secozzi)) ([#1910](https://github.com/aniyomiorg/aniyomi/pull/1910))
- Don't format mpv preferences ([@Secozzi](https://github.com/Secozzi)) ([#1939](https://github.com/aniyomiorg/aniyomi/pull/1939))
- Prevent crash on app death when watching in external player ([@Secozzi](https://github.com/Secozzi)) ([#1945](https://github.com/aniyomiorg/aniyomi/pull/1945))
- Don't run unnecessary stuff when exiting the player ([@Secozzi](https://github.com/Secozzi)) ([#1961](https://github.com/aniyomiorg/aniyomi/pull/1961))
- Fix some downloader issues ([@Secozzi](https://github.com/Secozzi)) ([#1964](https://github.com/aniyomiorg/aniyomi/pull/1964))
  - Fix downloader not working for certain types of tracks & duration sometimes not being logged ([@Secozzi](https://github.com/Secozzi)) ([#2001](https://github.com/aniyomiorg/aniyomi/pull/2001))
- Fix some issues with intro skip length ([@jmir1](https://github.com/jmir1)) ([`72cac57`](https://github.com/aniyomiorg/aniyomi/commit/72cac57d8e66366cbc0f3106eb351c82250c460b), [`25dd3ea`](https://github.com/aniyomiorg/aniyomi/commit/25dd3ea69fb217de7b0485c29e4a9b970737fd45))
- Force clipboard to use UI thread when copying path for external players ([@quickdesh](https://github.com/quickdesh)) ([#1994](https://github.com/aniyomiorg/aniyomi/pull/1994))
- Use application directory for storing files used by mpv ([@Secozzi](https://github.com/Secozzi)) ([#1995](https://github.com/aniyomiorg/aniyomi/pull/1995))
- Update backup warning string (follow Mihon) ([@cuong-tran](https://github.com/cuong-tran)) ([#2012](https://github.com/aniyomiorg/aniyomi/pull/2012))
- Fix issues with episode deletion & more ([@quickdesh](https://github.com/quickdesh)) ([#2017](https://github.com/aniyomiorg/aniyomi/pull/2017))
- Fix vertical slider width issues and shift boost volume value to slider ([@quickdesh](https://github.com/quickdesh)) ([#2018](https://github.com/aniyomiorg/aniyomi/pull/2018))
- Fix MyAnimeList login ([@choppeh](https://github.com/choppeh)) ([#2035](https://github.com/aniyomiorg/aniyomi/pull/2035))
- Call sort methods for videos and hosters ([@cuong-tran](https://github.com/cuong-tran)) ([#2058](https://github.com/aniyomiorg/aniyomi/pull/2058))
- Invalidate preferred languages in settings ([@Secozzi](https://github.com/Secozzi)) ([#2075](https://github.com/aniyomiorg/aniyomi/pull/2075))
- Fix crash when using sort by airing time ([@quickdesh](https://github.com/quickdesh)) ([#2076](https://github.com/aniyomiorg/aniyomi/pull/2076))

- Fix extensions disappearing due to errors with the ClassLoader ([@jmir1](https://github.com/jmir1)) ([`959f84a`](https://github.com/aniyomiorg/aniyomi/commit/959f84ab41859f90c458c076d83d363ae086e47f))

## [v0.17.0] - 2024-10-26

- Code cleanup
  - Minor refactor of theming when expressions ([@MajorTanya](https://github.com/MajorTanya)) ([#396](https://github.com/mihonapp/mihon/pull/396))
  - Inside `WorkerInfoScreen` ([@AntsyLich](https://github.com/AntsyLich)) ([`5aec8f8`](https://github.com/mihonapp/mihon/commit/5aec8f8018236a38106483da08f9cbc28261ac9b))
  - Inside `ChapterDownloadIndicator`, `MangaChapterListItem` ([@AntsyLich](https://github.com/AntsyLich)) ([`b7e091d`](https://github.com/mihonapp/mihon/commit/b7e091d5d039e00cababc7daf555280df6cf9c03))
  - MangaCoverFetcher ([@ivaniskandar](https://github.com/ivaniskandar)) ([`1365695`](https://github.com/mihonapp/mihon/commit/13656959ae0606736f6ca9eb62699dc23e467c2f))
- Cleanup `LibraryScreenModel` `LibraryMap.applySort` and some more ([@AntsyLich](https://github.com/AntsyLich)) ([`2beb89d`](https://github.com/mihonapp/mihon/commit/2beb89d53163a6d288f8acdebe0f5d26fea8ab3e))
- Address `overridePendingTransition` deprecation ([@MajorTanya](https://github.com/MajorTanya)) ([#410](https://github.com/mihonapp/mihon/pull/410))
- Prioritize extension classes and files over app ([@beer-psi](https://github.com/beer-psi)) ([#433](https://github.com/mihonapp/mihon/pull/433))
- Use compose pager implementation ([@ivaniskandar](https://github.com/ivaniskandar)) ([`84984ef`](https://github.com/mihonapp/mihon/commit/84984ef7e1d7242924120cd2f171cb9dd75bc916))
- Switch to coil3 from coil2 ([@ivaniskandar](https://github.com/ivaniskandar)) ([`f72b6e4`](https://github.com/mihonapp/mihon/commit/f72b6e4d7c1f2f93d705402e4d80c94160bef54d))
  - Fix GIF not playing ([@jobobby04](https://github.com/jobobby04)) ([`59bedb3`](https://github.com/mihonapp/mihon/commit/59bedb33ff59ad5db1df2e93567a2266fb63eacc))
- Accommodate db for sync support ([@kaiserbh](https://github.com/kaiserbh)) ([#450](https://github.com/mihonapp/mihon/pull/450))
- Fix webtoon last visible item position calculation ([@FooIbar](https://github.com/FooIbar)) ([#562](https://github.com/mihonapp/mihon/pull/562))
- Migrate from `com.google.accompanist:accompanist-webview` to `io.github.kevinnzou:compose-webview` ([@sirlag](https://github.com/sirlag)) ([#569](https://github.com/mihonapp/mihon/pull/569))
- Rewrite migrations ([@ghostbear](https://github.com/ghostbear)) ([#577](https://github.com/mihonapp/mihon/pull/577))
  - Further improve migration ([@ghostbear](https://github.com/ghostbear)) ([#588](https://github.com/mihonapp/mihon/pull/588))
  - Fix migrations not running ([@ghostbear](https://github.com/ghostbear)) ([#604](https://github.com/mihonapp/mihon/pull/604))
  - Fix MigratorTest after updating to Kotlin 2 ([@cuong-tran](https://github.com/cuong-tran)) ([#896](https://github.com/mihonapp/mihon/pull/896))
  - Add MigratorTest to build script ([@cuong-tran](https://github.com/cuong-tran)) ([#896](https://github.com/mihonapp/mihon/pull/896))
  - Fix UI freeze after migration ([@AntsyLich](https://github.com/AntsyLich)) ([`3f1d28c`](https://github.com/mihonapp/mihon/commit/3f1d28c3833e6b868152149ed02b3fb8c54eccef))
  - Fix some migrations never running ([@MajorTanya](https://github.com/MajorTanya), [@AntsyLich](https://github.com/AntsyLich)) ([#1114](https://github.com/mihonapp/mihon/pull/1114))
- Add ProGuard rule to keep `mihon` namespace classes ([@MajorTanya](https://github.com/MajorTanya)) ([#605](https://github.com/mihonapp/mihon/pull/605))
- Use gradle plugins to share build configuration instead of subprojects ([@AntsyLich](https://github.com/AntsyLich)) ([`e448e40`](https://github.com/mihonapp/mihon/commit/e448e40406e8d9916120a278e42829a6f1b25a7a))
- Remove dependency on compose material 2 components ([@AntsyLich](https://github.com/AntsyLich)) ([`fb94230`](https://github.com/mihonapp/mihon/commit/fb9423028eb017c110cb805f2d0601e5b02e50f9))
- Upload PR build artifacts to GitHub ([@FooIbar](https://github.com/FooIbar)) ([#941](https://github.com/mihonapp/mihon/pull/941))
- Refactor archive support with libarchive ([@FooIbar](https://github.com/FooIbar)) ([#949](https://github.com/mihonapp/mihon/pull/949))
  - Add safeguard to prevent ArchiveInputStream from being closed twice ([@null2264](https://github.com/null2264)) ([#967](https://github.com/mihonapp/mihon/pull/967))
  - Move archive related code to :core:archive ([@AntsyLich](https://github.com/AntsyLich)) ([`bd7b354`](https://github.com/mihonapp/mihon/commit/bd7b35419861df6d426d6ec0a188391910d0f615))
- Replace detekt with ktlint via spotless ([@AntsyLich](https://github.com/AntsyLich)) ([#1130](https://github.com/mihonapp/mihon/pull/1130), [#1136](https://github.com/mihonapp/mihon/pull/1136), [#1138](https://github.com/mihonapp/mihon/pull/1138))
  - Refrain from running spotless on weblate files ([@AntsyLich](https://github.com/AntsyLich)) ([`32d2c2a`](https://github.com/mihonapp/mihon/commit/32d2c2ac1bc224cbda2f09a4023d7d120ea0e954))
- Use feature flags in compose compiler plugin ([@AntsyLich](https://github.com/AntsyLich)) ([`8f9a325`](https://github.com/mihonapp/mihon/commit/8f9a325895bb7b94c2ec92dd969094fc30b3b5e2))
- PagerPageHolder: lazy init loading indicator ([@AntsyLich](https://github.com/AntsyLich), [@ivaniskandar](https://github.com/ivaniskandar)) ([`a45eb5e`](https://github.com/mihonapp/mihon/commit/a45eb5e5288159dbbbbb5f92140ce0dd32a8f3ab))
- Collect MangaScreen state with lifecycle ([@AntsyLich](https://github.com/AntsyLich), [@ivaniskandar](https://github.com/ivaniskandar)) ([`03eb756`](https://github.com/mihonapp/mihon/commit/03eb756ecba0692d88d3a76254afc4c157fa225b))
- Add stable marker to Manga data class ([@AntsyLich](https://github.com/AntsyLich), [@ivaniskandar](https://github.com/ivaniskandar)) ([`03eb756`](https://github.com/mihonapp/mihon/commit/03eb756ecba0692d88d3a76254afc4c157fa225b))
- Use DTOs to parse tracking API responses ([@MajorTanya](https://github.com/MajorTanya)) ([#1103](https://github.com/mihonapp/mihon/pull/1103))
  - Fix Kitsu ratingTwenty being typed as String ([@MajorTanya](https://github.com/MajorTanya)) ([#1191](https://github.com/mihonapp/mihon/pull/1191))
  - Fix Kitsu `synopsis` nullability ([@MajorTanya](https://github.com/MajorTanya)) ([#1233](https://github.com/mihonapp/mihon/pull/1233))
  - Fix AniList `ALSearchItem.status` nullibility ([@Secozzi](https://github.com/Secozzi)) ([#1297](https://github.com/mihonapp/mihon/pull/1297))
- Migrate some classpaths to gradle plugins ([@AntsyLich](https://github.com/AntsyLich)) ([`fc1c804`](https://github.com/mihonapp/mihon/commit/fc1c804bfda1d76c0399bbb6214e75b3def951cc))
- Add crashlytics to standard builds ([@AntsyLich](https://github.com/AntsyLich)) ([`3c611b9`](https://github.com/mihonapp/mihon/commit/3c611b95fb79e5ac972019b76c7b24f46a3087fd))
- Switch to stable compose ([@AntsyLich](https://github.com/AntsyLich)) ([`2baffa6`](https://github.com/mihonapp/mihon/commit/2baffa62cade1abd978d5fd03151b47fc87fd31e))
- Switch from inorichi injekt to kohesive Injekt ([@AntsyLich](https://github.com/AntsyLich)) ([#1205](https://github.com/mihonapp/mihon/pull/1205))
  - Use custom injekt register with inorichi patch ([@AntsyLich](https://github.com/AntsyLich)) ([`83fd474`](https://github.com/mihonapp/mihon/commit/83fd4746eda1b99f35292b0c2211e606a421b3eb))
- Use TextFieldState in BasicTextField where applicable (p) ([#1201](https://github.com/mihonapp/mihon/pull/1201))
- Bump NDK version ([@AntsyLich](https://github.com/AntsyLich)) ([#1203](https://github.com/mihonapp/mihon/pull/1203))
- Move firebase permission removal to standard flavor ([@AntsyLich](https://github.com/AntsyLich)) ([`be671b4`](https://github.com/mihonapp/mihon/commit/be671b42cefd70180644e01bb065a18cb7701bf9))
- Adjust distinct checker in WidgetManager and run on default dispatcher (p) ([`9b8ab6a`](https://github.com/mihonapp/mihon/commit/9b8ab6acc25a5f99c9c5eebf9cc250975931c57c))
- Update resources exclusion rules (p) ([`481cfed`](https://github.com/mihonapp/mihon/commit/481cfedf08576cecfbb35616837bd8f627d8f959))
- Bump compile sdk to 35 (p) ([`37419cd`](https://github.com/mihonapp/mihon/commit/37419cdc26c2b5c4f8583fc2ba439b08fab42856))
- ChapterNavigator: dispatch page change only when needed (p) ([`f84d9a0`](https://github.com/mihonapp/mihon/commit/f84d9a08b4af768b1e9920c43cc445c86f5427fc))
- Remove usage of deprecated accompanist SystemUiController ([@AntsyLich](https://github.com/AntsyLich)) ([`2ba3f06`](https://github.com/mihonapp/mihon/commit/2ba3f0612c08c7021fed2f6d96cd538da2f34a13))
- Run PR check when base strings are changed ([@AntsyLich](https://github.com/AntsyLich)) ([`4051f18`](https://github.com/mihonapp/mihon/commit/4051f180a2e36e8a2cde6c55f0bea7952fdc4704))
  - Fix PR build check ([@AntsyLich](https://github.com/AntsyLich)) ([`9503082`](https://github.com/mihonapp/mihon/commit/9503082d44b5bd868ee1bfc42741dc978d1d9047))
- Cleanup .gitignore files ([@AntsyLich](https://github.com/AntsyLich)) ([`afa5002`](https://github.com/mihonapp/mihon/commit/afa50029882655af8d5eea40aed7644fce4564d8))
- Pass uncaught exception to default handler in GlobalExceptionHandler (so it's reported to crashlytics) ([@AntsyLich](https://github.com/AntsyLich)) ([`f3a2f56`](https://github.com/mihonapp/mihon/commit/f3a2f566c8a09ab862758ae69b43da2a2cd8f1db))

## [v0.16.4.3] - 2024-07-01

- Merge from mihon until mihon 0.16.2 ([@Secozzi](https://github.com/Secozzi)) ([#1578](https://github.com/aniyomiorg/aniyomi/pull/1578))
  - Merge from mihon until 0.16.4 ([@Secozzi](https://github.com/Secozzi)) ([#1601](https://github.com/aniyomiorg/aniyomi/pull/1601))
## [v0.16.4.2] - 2024-07-01

- Hotfix to eliminate all proguard issues causing errors and crashes ([@jmir1](https://github.com/jmir1)) ([`a8cd723`](https://github.com/aniyomiorg/aniyomi/commit/a8cd7233dfdf26c98ff86b1871a7ac5774379b5e), [`a7644c2`](https://github.com/aniyomiorg/aniyomi/commit/a7644c268153fc0b9f10c27202591f960c6f6384), [`5045fa1`](https://github.com/aniyomiorg/aniyomi/commit/5045fa18ce5a1faa2130f1a33609e43d8453f078))

## [v0.16.4.1] - 2024-07-01

- Hotfix release to address errors with extensions ([@jmir1](https://github.com/jmir1)) ([`98d2528`](https://github.com/aniyomiorg/aniyomi/commit/98d252866e17beba7d9a4d094797e23c05ead6c1))

## [v0.16.4.0] - 2024-07-01

- Fix pip not broadcasting intent in A14+ ([@quickdesh](https://github.com/quickdesh)) ([#1603](https://github.com/aniyomiorg/aniyomi/pull/1603))
- Fix advanced player settings crash in android ≤ 10 ([@perokhe](https://github.com/perokhe)) ([#1627](https://github.com/aniyomiorg/aniyomi/pull/1627))

- Extracting `ComicInfo.xml` from local source archives ([@FooIbar](https://github.com/FooIbar)) ([#325](https://github.com/mihonapp/mihon/pull/325))
- Chapter download indicator ([@ivaniskandar](https://github.com/ivaniskandar)) ([`d8b9a9f`](https://github.com/mihonapp/mihon/commit/d8b9a9f593911569ff2bceb49b4f020978d0d2e1))
- Issues with shizuku in a multi user setup ([@Redjard](https://github.com/Redjard)) ([#494](https://github.com/mihonapp/mihon/pull/494))
- Fix reader page image not being decoded until it's visible ([@FooIbar](https://github.com/FooIbar)) ([#563](https://github.com/mihonapp/mihon/pull/563))
- Reader chapter progress slider visuals ([@FooIbar](https://github.com/FooIbar)) ([#674](https://github.com/mihonapp/mihon/pull/674))
- Extension being marked as not installed instead of untrusted after updating with private installer ([@AntsyLich](https://github.com/AntsyLich)) ([`2114514`](https://github.com/mihonapp/mihon/commit/21145144cdf550aa775047603e06e261951ebc42))
- Extension update counter not updating due to extension being marked as untrusted ([@AntsyLich](https://github.com/AntsyLich)) ([`2114514`](https://github.com/mihonapp/mihon/commit/21145144cdf550aa775047603e06e261951ebc42))
- `Key "extension-XXX-YYY" was already used` crash ([@AntsyLich](https://github.com/AntsyLich)) ([`2114514`](https://github.com/mihonapp/mihon/commit/21145144cdf550aa775047603e06e261951ebc42))
- Navigation layout tap zones shifting after zooming out in webtoon readers ([@FooIbar](https://github.com/FooIbar)) ([#767](https://github.com/mihonapp/mihon/pull/767))
- Some extension not loading due to missing classes ([@AwkwardPeak7](https://github.com/AwkwardPeak7)) ([#783](https://github.com/mihonapp/mihon/pull/783))
- Theme colors in accordance to upstream changes ([@CrepeTF](https://github.com/CrepeTF), [@AntsyLich](https://github.com/AntsyLich)) ([#766](https://github.com/mihonapp/mihon/pull/766), [#963](https://github.com/mihonapp/mihon/pull/963), [#976](https://github.com/mihonapp/mihon/pull/976), [9a34ace](https://github.com/mihonapp/mihon/commit/9a34ace09c66274e6c2b3f9446058a0fa99d4bd0))
- Crash when requesting folder access on non-conforming devices ([@mainrs](https://github.com/mainrs)) ([#726](https://github.com/mihonapp/mihon/pull/726))
- Fix unexpected skips in strong skipping mode ([@FooIbar](https://github.com/FooIbar)) ([#940](https://github.com/mihonapp/mihon/pull/940))
- Bugged color for Date/Scanlator in chapter list for read chapters ([@ivaniskandar](https://github.com/ivaniskandar)) ([`15d9992`](https://github.com/mihonapp/mihon/commit/15d999229fcce865001d5fa77d0163e8e6e1af))
- Categories having same `order` after restoring backup ([@Cologler](https://github.com/Cologler)) ([`119bcbf`](https://github.com/mihonapp/mihon/commit/119bcbf8ed2415664922ea77fadf0da1165d1732))
- Filter by "Tracking" temporarily stuck after signing out of tracker ([@AntsyLich](https://github.com/AntsyLich)) ([#987](https://github.com/mihonapp/mihon/pull/987))
  - Fix login prompts despite being logged in to trackers in Manga screen ([@AntsyLich](https://github.com/AntsyLich)) ([`cbcd8bd`](https://github.com/mihonapp/mihon/commit/cbcd8bd6682023f728568f2b44da26124618aed7))
- JXL image downloading and loading ([@FooIbar](https://github.com/FooIbar)) ([#993](https://github.com/mihonapp/mihon/pull/993))
- Crash when using `%` in category name ([@Animeboynz](https://github.com/Animeboynz), [@FooIbar](https://github.com/FooIbar)) ([#1030](https://github.com/mihonapp/mihon/pull/1030))
- Fix item disappearing when fast scrolling ([@cuong-tran](https://github.com/cuong-tran)) ([#1035](https://github.com/mihonapp/mihon/pull/1035))
- Library is backed up while being disabled ([@AntsyLich](https://github.com/AntsyLich)) ([`56fb4f6`](https://github.com/mihonapp/mihon/commit/56fb4f62a152e87a71892aa68c78cac51a2c8596))
- Crash on list with only sticky header ([@cuong-tran](https://github.com/cuong-tran)) ([#1083](https://github.com/mihonapp/mihon/pull/1083))
- Crash when trying to clear cookies of some source ([@FooIbar](https://github.com/FooIbar)) ([#1084](https://github.com/mihonapp/mihon/pull/1084))
- MAL search results not showing start dates ([@MajorTanya](https://github.com/MajorTanya)) ([#1098](https://github.com/mihonapp/mihon/pull/1098))
- Android SDK 35 API collision ([@AntsyLich](https://github.com/AntsyLich)) ([`fdb9617`](https://github.com/mihonapp/mihon/commit/fdb96179c6373eb0a8e7d6daea671a315d5ce5f0))
- Manga next update calculation when considering custom fetch interval ([@cuong-tran](https://github.com/cuong-tran)) ([#1206](https://github.com/mihonapp/mihon/pull/1206))
- WheelPicker Manual Input ([@Animeboynz](https://github.com/Animeboynz)) ([#1209](https://github.com/mihonapp/mihon/pull/1209))
- EnhancedTracker not auto binding when adding manga to library ([@brewkunz](https://github.com/brewkunz)) ([#1298](https://github.com/mihonapp/mihon/pull/1298))
- Step count in settings slider ([@abdurisaq](https://github.com/abdurisaq)) ([#1356](https://github.com/mihonapp/mihon/pull/1356))
- Freezing in some screens due to blocking call ([@cuong-tran](https://github.com/cuong-tran)) ([#1364](https://github.com/mihonapp/mihon/pull/1364))
- Crash when removing non-existent tracked entry from tracker ([@cuong-tran](https://github.com/cuong-tran)) ([#1380](https://github.com/mihonapp/mihon/pull/1380))

- Wrong dates in Updates and History tab due to time zone issues ([@sirlag](https://github.com/sirlag)) ([#402](https://github.com/mihonapp/mihon/pull/402))
  - Fix extra date header introduced by parent PR ([@sirlag](https://github.com/sirlag)) ([#415](https://github.com/mihonapp/mihon/pull/415))
  - Fix build time in about screen displayed in UTC ([@AntsyLich](https://github.com/AntsyLich)) ([`aed53d3`](https://github.com/mihonapp/mihon/commit/aed53d3bdc85ce0e899fbb90b9f9cad0f1b86480))
- App infinitely retries tracker update instead of failing after 3 tries ([@MajorTanya](https://github.com/MajorTanya)) ([#411](https://github.com/mihonapp/mihon/pull/411))
- Crash on Pixel devices (was introduced due to compose update) ([@AntsyLich](https://github.com/AntsyLich)) ([`ab06720`](https://github.com/mihonapp/mihon/commit/ab067209661eceefc04c65f6bdbfcaa8a1264651))
- Crash when opening some heif/heic images ([@az4521](https://github.com/az4521)) ([#466](https://github.com/mihonapp/mihon/pull/466))
- Crash when putting app in background while track date selection dialog is open ([@ivaniskandar](https://github.com/ivaniskandar)) ([`c348fac`](https://github.com/mihonapp/mihon/commit/c348fac78fac479fb123bd617c01c78b9ca851d5))
- Dates for saved images not following the specification (fixes date issue mainly on Samsung devices) ([@MajorTanya](https://github.com/MajorTanya)) ([#552](https://github.com/mihonapp/mihon/pull/552))
- Colors getting distorted when opening CMYK jpeg images ([@wwww-wwww](https://github.com/wwww-wwww)) ([#523](https://github.com/mihonapp/mihon/pull/523))

## [v0.16.5] - 2024-04-09

- Add `detekt` (kotlin code analyzer) to the project ([@theolm](https://github.com/theolm)) ([#216](https://github.com/mihonapp/mihon/pull/216))

## [v0.16.4] - 2024-02-27

- Bottom sheet UI issues on non-tablet devices ([@theolm](https://github.com/theolm)) ([#182](https://github.com/mihonapp/mihon/pull/182))
- Crash when switching screen while a list is scrolling ([@theolm](https://github.com/theolm)) ([#272](https://github.com/mihonapp/mihon/pull/272))
- Newly installed extensions not being recognized by Mihon ([@AwkwardPeak7](https://github.com/AwkwardPeak7)) ([#275](https://github.com/mihonapp/mihon/pull/275))
- Failing to refresh MAL token being inferred as token expiration ([@AntsyLich](https://github.com/AntsyLich)) ([`0f4de03`](https://github.com/mihonapp/mihon/commit/0f4de03d7a77b52490dc9a95e96a308b93b26e4f))

- "Flash screen on page change" making the screen full black ([@AntsyLich](https://github.com/AntsyLich)) ([`38d6ab8`](https://github.com/mihonapp/mihon/commit/38d6ab80ce868707829dbc81de4170afe3c2f2a5))
- Faulty MangaUpdates score in database ([@AntsyLich](https://github.com/AntsyLich)) ([`a024218`](https://github.com/mihonapp/mihon/commit/a024218410953a389b8af4880fa7ae6cc30124a2))
- Updating extension not reflecting correctly ([@AntsyLich](https://github.com/AntsyLich)) ([`cb06898`](https://github.com/mihonapp/mihon/commit/cb068984303f811692531bf6f14902ae118d8ac7))
- Inconsistent button height in "Data and storage" for some languages ([@theolm](https://github.com/theolm)) ([#202](https://github.com/mihonapp/mihon/pull/202))
- Chapter not being marked as read locally when refreshing Enhanced Trackers ([@Secozzi](https://github.com/Secozzi)) ([#219](https://github.com/mihonapp/mihon/pull/219))

- App icon not following the [specification](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive) ([@AntsyLich](https://github.com/AntsyLich)) ([`1849715`](https://github.com/mihonapp/mihon/commit/18497154183356bb0d469b27827f9f7d6b7a3130))
- MangaUpdates default score being set to -1.0 ([@AntsyLich](https://github.com/AntsyLich)) ([`99fd273`](https://github.com/mihonapp/mihon/commit/99fd2731f5d9d374700e89fa67d4d5bf611bbafa))

## [v0.16.3] - 2024-01-30

- Hide display cutoff setting in reader settings sheet if fullscreen is disabled ([@Riztard](https://github.com/Riztard)) ([#241](https://github.com/mihonapp/mihon/pull/241))
- Library update error filename to `mihon_update_errors.txt` from `tachiyomi_update_errors.txt` ([@mjishnu](https://github.com/mjishnu)) ([#253](https://github.com/mihonapp/mihon/pull/253))

- Backup now contains scanlator filter of a series ([@jobobby04](https://github.com/jobobby04)) ([#166](https://github.com/mihonapp/mihon/pull/166))
- App icon scaling ([@AntsyLich](https://github.com/AntsyLich)) ([`26815c7`](https://github.com/mihonapp/mihon/commit/26815c7356111394665467c1e81255ac9ee33c1a))
- Tracker OAuth client to Mihon's (fixes login issue for Shikimori tracker) ([@AntsyLich](https://github.com/AntsyLich)) ([`e3f33e2`](https://github.com/mihonapp/mihon/commit/e3f33e24f5e928ac8a85d1f500fd42d4715fc6b5))
- Tracker user agents ([@AntsyLich](https://github.com/AntsyLich), [@kitsumed](https://github.com/kitsumed)) ([`e3f33e2`](https://github.com/mihonapp/mihon/commit/e3f33e24f5e928ac8a85d1f500fd42d4715fc6b5))
- Crash log filename to `mihon_crash_logs.txt` from `tachiyomi_crash_logs.txt` ([@MajorTanya](https://github.com/MajorTanya)) ([#234](https://github.com/mihonapp/mihon/pull/234))
- Don't try to refresh MAL token after refresh token expires ([@AntsyLich](https://github.com/AntsyLich)) ([`32188f9`](https://github.com/mihonapp/mihon/commit/32188f9f65009a18250674ef1bd6e57d351c1fba))

- Branding to Mihon (for references we missed) ([@AntsyLich](https://github.com/AntsyLich)) ([`6539406`](https://github.com/mihonapp/mihon/commit/653940613d661eb371aab3b3c3a8181e4e308c43))
- Preview builds are now called Beta builds ([@AntsyLich](https://github.com/AntsyLich)) ([`3c3a1cd`](https://github.com/mihonapp/mihon/commit/3c3a1cd448ab1f653ddd12b2afe0cba38968d1b9))

- Branding to Mihon ([@AntsyLich](https://github.com/AntsyLich))
- Minimum supported Android version to 8 ([@AntsyLich](https://github.com/AntsyLich)) ([`dfb3091`](https://github.com/mihonapp/mihon/commit/dfb3091e380dda3e9bfb64bf5c9a685cf3a03d0e))

[unreleased]: https://github.com/mihonapp/mihon/compare/v0.20.2...main
[v0.20.2]: https://github.com/mihonapp/mihon/compare/v0.20.1...v0.20.2
[v0.20.1]: https://github.com/mihonapp/mihon/compare/v0.20.0...v0.20.1
[v0.20.0]: https://github.com/mihonapp/mihon/compare/v0.19.9...v0.20.0
[v0.19.9]: https://github.com/mihonapp/mihon/compare/v0.19.8...v0.19.9
[v0.19.8]: https://github.com/mihonapp/mihon/compare/v0.19.7...v0.19.8
[v0.19.7]: https://github.com/mihonapp/mihon/compare/v0.19.6...v0.19.7
[v0.19.6]: https://github.com/mihonapp/mihon/compare/v0.19.5...v0.19.6
[v0.19.5]: https://github.com/mihonapp/mihon/compare/v0.19.4...v0.19.5
[v0.19.4]: https://github.com/mihonapp/mihon/compare/v0.19.3...v0.19.4
[v0.19.3]: https://github.com/mihonapp/mihon/compare/v0.19.2...v0.19.3
[v0.19.2]: https://github.com/mihonapp/mihon/compare/v0.19.1...v0.19.2
[v0.19.1]: https://github.com/mihonapp/mihon/compare/v0.19.0...v0.19.1
[v0.19.0]: https://github.com/mihonapp/mihon/compare/v0.18.0...v0.19.0
[v0.18.0]: https://github.com/mihonapp/mihon/compare/v0.17.1...v0.18.0
[v0.17.1]: https://github.com/mihonapp/mihon/compare/v0.17.0...v0.17.1
[v0.17.0]: https://github.com/mihonapp/mihon/compare/v0.16.5...v0.17.0
[v0.16.5]: https://github.com/mihonapp/mihon/compare/v0.16.4...v0.16.5
[v0.16.4]: https://github.com/mihonapp/mihon/compare/v0.16.3...v0.16.4
[v0.16.3]: https://github.com/mihonapp/mihon/compare/v0.16.2...v0.16.3
[v0.16.2]: https://github.com/mihonapp/mihon/compare/v0.16.1...v0.16.2
[v0.16.1]: https://github.com/mihonapp/mihon/compare/v0.16.0...v0.16.1
[v0.16.0]: https://github.com/mihonapp/mihon/compare/a9c7cbf...v0.16.0
