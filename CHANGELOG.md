# Changelog

## Unreleased

### Added

- iOS Mode: add an app-wide fluid motion and liquid glass system behind a new Settings > Appearance > "iOS Mode" toggle with an advanced sub-screen (motion, glass and blur, haptics, staggered entrances, parallax, animation speed 0.5x/1x/1.5x, and force enable on this device). Shared-element morphs and header collapse are not implemented in this pass. iOS Mode defaults to ON only on capable Tier 2 devices (Android 12+, not low-RAM, battery saver off), runs motion without blur on Tier 1, and allows minimal fades on Tier 0. System reduced motion (animator scale 0), reduced transparency, and battery saver are respected at runtime, and all changes apply live. When iOS Mode is OFF, the existing UI behavior is unchanged. New preferences are `pref_ios_mode_choice`, `pref_ios_motion`, `pref_ios_glass`, `pref_ios_haptics`, `pref_ios_shared_elements`, `pref_ios_header_collapse`, `pref_ios_stagger_entrances`, `pref_ios_parallax`, `pref_ios_motion_speed`, and `pref_ios_force_enable`. Glass keeps a single backdrop pass, uses a true black base on AMOLED, and tints from the Material color scheme.
- iOS Mode motion: add shared motion tokens to `DS.Motion` in `presentation-core` (tap, standard, shared-element, and thumb spring parameters, tap/standard/large/stagger durations, iOS easing, and press scale) with speed-aware helpers and reusable modifiers (`iosPressScale`, `iosStaggerEntrance`, `iosBadgeBump`) plus haptic helpers. The Anime/Manga switcher now uses a sliding thumb with stretch, bumping count badges, and haptic selection; category pills auto-center with a spring; the bottom navigation pill, icon scale, and tab content shared-axis slide use the same springs; library cards press to 0.97 with staggered entrances and `animateItem` reorder; dialogs scale and fade in; and bottom sheets use the spring with velocity dismiss.
- CI: add `.github/workflows/build_sync_upstream.yml`, which compiles app Kotlin and assembles a debug APK on push and pull request for `sync-upstream` (plus manual dispatch), and uploads the debug APK artifact.
- Updates: port the new preview Updates UI, including compact and grid layouts, calendar view, quick filters, group selection, display options, and new updates preferences. The existing Anime/Manga pill stays.
- Library update errors: record failed library update entries and show them on a new Library update errors screen from More.
- History: port the upstream History screen and its supporting infrastructure (history strings, overlay-tab height, 24-hour time format, time format preference, history layout). Cast and Discord integration were intentionally left out.

### Changed

- UI: flatten the shared top header backdrop to straight edges with no rounded corners. The Anime/Manga switcher uses larger labels and icons, keeps a 48dp touch target, and shows both counts in shared shaped badges. Category pills are wider and thinner, have no full-width capsule track, keep a 12dp gap under the switcher, and scroll the selected pill to the center with edge clamping. History now shows the shared Anime/Manga switcher in its top bar instead of a "History" title, and the switcher labels use localized string resources.
- UI: sit the top Anime/Manga switcher and the tab strip below it on one shared frosted header backdrop, so content blurs behind both with a single blur pass. The switcher and tab pills are thinner, the tab pills are wider, and their labels and icons are white. The tab strip now lives inside the header, so the gap between the two rows is smaller and tab content padding comes from the header height.
- Downloads: replace the two RecyclerView download queue screens with a shared Compose queue list with drag reorder, per-item move and cancel menus, and an anime queue summary card.
- Categories: share one category screen model between the Categories switcher and the Anime and Manga category tabs so they use the same state.
- Theme: refresh the default color scheme to a clean minimal palette (near-white / near-black surfaces with a single slate-blue accent) for both light and dark modes.
- UI: migrate Library (Anime and Manga), History, Browse, More, and their sub-pages to shared DS spacing tokens instead of raw dp literals, keeping the top Anime/Manga pill and navigation unchanged.
- UI: audit the mechanical DS spacing replacements and correct cases where a spacing token was used as a size or in arithmetic (icon sizes, corner radii, progress-bar thickness, scaled widths) to DS.Size, DS.radius, or raw dp values.
- UI: finish the audit in Library (Anime) components — button sizes, icon sizes, and corner radii now use DS.Size / DS.radius / raw dp instead of DS.Spacing tokens; Library (Anime) empty-state bottom clearance uses DS.navIslandBottomClearance.
- Downloads: merge the Downloads queue and Downloads Library into one Downloads page with a Queue/Library switch. The existing Anime/Manga pill stays.
- Categories: update the category cards and add button to the new preview shapes while keeping the existing Anime/Manga pill, header actions, and bulk selection.

### Fixed

- Build: fix Kotlin compile errors in `PillTabRow` (pass the `compact` flag to the pill item) and in history compact rows (read the haptics controller inside `selectableRow`) so the debug APK builds again. The CI APK workflow now runs `preBuild` before `assembleDebug` so the Rust native library is built first.
- Accessibility and i18n: HistoryPoster, HistoryCompactRow, ContinueCard, and ContinueCardWide now expose cover state descriptions, reveal/hide action labels, and cover content descriptions; adult-cover blur falls back to an opaque scrim under reduced motion, low-performance tier 1, or battery saver; reveal state is keyed to the entry/cover. New history and library-menu strings are propagated to i18n and i18n-tail locales with English fallback.
- Accessibility: blurred History covers no longer expose their title or episode text to screen readers until revealed; cover nodes expose explicit Reveal and Hide custom actions and announce state changes through a polite live region. Added the `history_hide_cover` string to the i18n locales with English fallback.
- UI: fix visual and layout bugs in iOS Mode. The Anime/Manga top switcher now uses text-only options with compact 8dp padding and an 84dp minimum width, so "Anime"/"Manga" and their badges fit on 360dp screens without mid-word truncation. `PillTabRow` now applies its padding as `LazyRow` content padding and centers the selected pill with a clamped scroll delta (`clamp(delta, 0..maxScroll)`), so the first category pill can no longer scroll off the start edge and the Browse tab row no longer clips its last tab. Categories no longer add the top bar inset twice, which removes the large gap between the settings switches and the list, and the list reserves 96dp bottom padding so the "+ Add" FAB never covers the last row. History now shows only the top Anime/Manga switcher (no duplicate tab row), and its blurred artwork banner behind the title is replaced by a flat neutral card surface in iOS Mode. Bottom content clearance now includes the measured bottom bar overlay height, the navigation bar inset, and a 16dp gap for Library, History, Browse, Home Feed, and Categories. `TabbedScreen` now uses zero window insets so the overlay clearance is not double-counted. Downloads now has one left-aligned full-width tab row (Anime, Manga, Library) instead of two stacked centered pill tracks, and its action buttons share one shape and height. iOS Mode large surfaces (header backdrop, bottom navigation, switcher tracks, category background) now use neutral charcoal/black glass instead of brown/rose dynamic tints; dynamic accents remain on small selected pills, badges, switches, and progress. The iOS top bar title is plain text instead of a capsule, Browse source search uses a rounded filled field, the bottom navigation bar is slimmer with a clean selected pill and a badge lifted above it, the History fast scroller uses a thin neutral thumb, and switches use consistent neutral off tracks with white thumbs.
- Downloads: restore item selection and long-press selection in the Compose download queue list so the top bar selection actions work again. Kept the legacy RecyclerView download queue adapters, view holders, items, layouts, and the flexible-adapter dependency.
- Startup: fix a crash (`UnsatisfiedLinkError`) after install. Kotlin `internal` name mangling changed Rust JNI method names, so the native engine methods are now non-internal and their names match the Rust exports.
- Downloads: localize the Downloading and Queued labels on the anime queue summary card through the existing tail string resources.
- Library: show the cover placeholder icon when an entry has no usable cover instead of a blank placeholder; image fetchers now fail into Coil's error state instead of returning a transparent image.
- Library: make the Play/Read button on every Anime and Manga card use the same cover-based color scheme as the tap-to-open detail screen. Card palette extraction now copies the bitmap to a software bitmap and shares the detail screen's extractor; the buttons use the scheme's primary container colors, so they match the detail screen's cover accent and no longer stay on the theme fallback color.
- Library: restore the preview category/group tab row by using the upstream scrollable tab row and shared tab-label layout instead of the custom drag tab row. The selected tab now uses the preview indicator and colors.
- Library: fix the Anime and Manga overflow (3-dot) menus by using the standard Material dropdown and menu items, and restore the top-bar action/content colors so the 3-dot button and toolbar icons are visible.
- UI: use the preview rounded filter, sort, overflow, and refresh icons across Library, entries, Updates, Browse, Upcoming, History, Downloads, and local media screens. Align pill and Library badge shape, padding, and text sizing with upstream.
- Navigation: move the floating pill bar into the Scaffold bottom bar so Scaffold padding includes its height and content does not scroll under it. The cast mini controller now stacks above the floating pill instead of overlapping it, and the pill keeps its transparent floating look.
- Navigation: keep the double-tap timestamp at HomeScreen state instead of per-item remember, so double-tap reselect survives layout changes and badge recompositions.
- Navigation: clear the tab icon content description when a count badge is shown so screen readers do not announce the tab title and badge twice.
- Navigation: always show labels on tablet navigation rail items regardless of the bottom bar label preference.
- Navigation: animate the Tracker and Home tab icons on selection in the bottom bar, rail, and floating pill so they match the animated vector tabs.
- Library: fix the unselected segment contrast in the top Anime/Manga switcher by using the theme content colors instead of white text on the pale surface.

### Improved

- UI: enable Haze frosted glass by default and extend shared surfaces with category-coloured glass tints and a liquid rim. Navigation uses primary glass, top bars use secondary glass, cards use tertiary glass, and controls use their accent colour. Shared buttons and clickable surfaces now use the same frosted surface, and shared press feedback uses a liquid spring with slight squash and stretch. Existing installs migrate once to the new frosted default and lower tint opacity.
- UI: apply the preview More page row language across shared settings and list rows. Leading icons are rounded and primary-tinted with an 8dp gap, rows use 16dp side and vertical padding, titles use 16sp type, subtitles use smaller muted text, dividers appear only between sections, and section headers and logo headers follow the preview spacing. The values live in shared `DS` tokens.
- UI: add shared appearance-aware `Surface` and `Card`/`ElevatedCard`/`OutlinedCard` wrappers in `presentation-core`, and route app Material 3 surface and card call sites through them, so frosted glass, Haze blur, category-coloured tints, and the liquid rim apply consistently instead of leaving opaque containers.
- UI: add per-surface frosted-glass tint controls in Appearance settings (navigation, top bar, cards, and controls), with matching preference keys and one-time migration from the previous global tint opacity.
- UI: add a frosted-glass colour source setting (auto per surface, or primary, secondary, tertiary, surface, accent) so glass colours can be tuned as well as tint intensity.
- UI: make clickable shared cards animate Material 3 pressed, hovered, focused, and disabled elevation instead of always using the default elevation, while retaining frosted-glass coverage.
- UI: give non-clickable shared surfaces the same frosted-glass rim as clickable surfaces in frosted mode.
- Fixed: compile the shared Material 3 surface and card wrappers against the current Compose APIs.
- Library and entry details: share one off-main cover color-scheme cache. Scrolling the Library and opening a detail screen reuse cached cover schemes instead of regenerating them for every visible card on the main thread.
- UI: make top-bar controls floating frosted glass across the app. The shared top bar no longer draws a full-width background; the title/search capsule, Anime/Manga pill, search/sort/overflow actions, and other icon buttons are separate floating shapes with fully transparent gaps and edges. All controls in a top bar use the Top bar blur setting. On Library, Home, History, and paged screens (Browse, Updates, Stats, Categories, Storage), content now scrolls behind the floating top bar and category pill row, so Haze blurs whatever passes underneath; other screens keep their normal content inset and the same floating controls over the plain background. Shared Scaffold content is now the Haze source for its own bar, with shell scaffolds (MainActivity, HomeScreen) excluded to avoid ancestor-source conflicts.
- UI: unify the tab/pager strip below the Anime/Manga switcher into one shared Telegram-style pill row (`PillTabRow`). All tabs sit in a single rounded track; the selected tab is a tonal primary pill, and counts show in a small pill badge. Applied to Library category tabs, Library/Browse/History-style pager tabs (`TabbedScreen`: Browse, Stats, Categories, Storage, Updates), Tracker destination tabs, AniList and tracker-provider workspace tabs, and `TabbedDialog` tabs. `TabbedScreen` no longer has a fixed/scrolling tab-row choice; the shared row always scrolls horizontally and keeps the selected tab visible. New tab strips should use `PillTabRow` instead of Material `PrimaryTabRow` or `ScrollableTabRow`.
- Appearance: make the Blur (frosted glass) effect stronger. The default blur intensity is now 24 dp, the slider range is 0–48 dp, the tint is lighter (76% opacity by default) so more backdrop blur shows through, and the quality scales are wider. Low-memory AUTO cap is now 16 dp. Existing saved intensity values are boosted once by 1.5× (capped at 48 dp) and saved tint values are scaled by the new-default ratio, so low tints stay valid and the preference keys stay unchanged. Player HUD pills, sliders, the autoplay card, and the skip pill now use real Haze backdrop blur and keep the dark scrim as fallback when Haze is unavailable or the Controls blur toggle is off. The player Haze source moved from the HUD ancestor to a sibling backdrop layer behind the HUD (`zIndex = -1f`) so effects can sample it; Haze does not allow effects to sample an ancestor source. Shared clickable `Surface` and shared `Button` wrappers now draw through the shared appearance surface, and the navigation rail and player panels/sheets/sliders use the matching Navigation or Controls blur category. Backdrop blur is disabled on API < 31, when the system "Remove animations" setting is on, when the Android 16 QPR2+/17 "Reduce blur effects" setting (`disable_window_blurs`) or Samsung's reduce-transparency toggle (`accessibility_reduce_transparency`) is on, or when blur intensity is 0; AUTO mode caps blur at 16 dp on low-memory devices and 8 dp in battery saver. These settings are observed live, and the translucent/scrim fallback stays active.
- UI: route all icon-only action buttons (back, search, sort, overflow, close, and other toolbar icons) through one shared `AppIconButton` component and one `DS.radiusIconButton` shape token. The shared button draws a surface shape and uses the shared appearance surface, so future Material 3 shape and blur changes can be made once for every icon button.
- Navigation: floating pill styles are now distinct and selectable in Appearance: Expanding pill (selected item shows icon + label, others are icon-only), Glass icon + label (dark translucent capsule, icon above label for every item, inner highlight on the selected item), and Compact inner pill (dark capsule, inner pill on the selected item, compact labels on the other items).
- Navigation: floating pill animation now runs in the draw phase with stable bar height, so the indicator no longer re-measures the bar or recomposes the Home content. Removed the unthemed ripple from pill items to stop the white flash on tab change. Pill labels no longer show an ellipsis, and bar margins and item padding are balanced.
- Navigation: the floating pill now sits over the page content again instead of over an empty bottom strip. The bottom bar container has no background in floating or standard mode, so no extra strip or divider shows behind the bar.
- Navigation: the floating pill widget no longer uses the heavy blur/shadow surface path, and icon press/selection scale runs on the graphics layer.
- Navigation: allow two-line labels on bottom bar and rail items for long translations.
- Library: port the newer upstream Library screen actions and settings while keeping the fork's custom Library UI (media switcher pill, cover-derived Play/Read action colors, category tab drag reorder, and non-destructive Remove from Library with Undo). The overflow menu now explains each action, names the open tab for category updates, shows category updates only with several categories, shows Sync library only when a sync service is set up, adds Check everything now when manual updates would skip entries outside their predicted release, and adds Reindex downloads. Manual updates can now check every entry regardless of the predicted release time, and manual and category updates show different snackbars.
- Library: sorting by Random now keeps a separate seed per category and shows a Reshuffle library action in the top bar; changing the random sort reshuffles only the active category when categorized display settings are on.
- Library settings: add a Removing entries group with the Confirm before removing from library switch. When it is off, entries without downloads are removed right away; entries with downloads open a dialog that asks whether to delete the downloads. Reword the hidden-category and missing-chapter settings as show settings while keeping the stored preference keys and values unchanged.

### Fixed

- Build: fix the Kotlin compile errors from the master-copy merge (Discover padding and catalogue imports, Downloads Library adapters and screen, and the download queue sort menu) so `master` builds again.

- Navigation: paint the app background behind the bottom navigation area so no black window strip shows behind standard, floating, or local-video navigation bars. Floating pill selected capsule and item colors now use theme colors instead of hard-coded white. In floating pill mode, the pill overlays tab content so content scrolls behind it, and tabs receive bottom clearance from a shared navigation overlay inset instead of a reserved background strip. `TabbedScreen` forwards that clearance to nested tab content without adding it twice; Tracker workspace lists use the same inset.

- Build: resolve the three remaining Kotlin compile errors (History date grouping and the local-video URI helper).

### Other

- Docs: update the README feature list to cover the local media browser, network stream connections, and the floating pill navigation behavior.

### Added

- More → Play Video File: add mpvEx-style floating action buttons (Open File, Open Link, Recently Played; Play button in video lists), a direct Play Link URL dialog, an Add to playlist selection action, and folder hiding with a Hidden folders manager. Hidden folder names persist in the new `pref_local_video_blacklisted_folders` preference (default empty).

### Changed

- Downloads Library: add filesystem inspection for downloaded video/chapter files, size accounting, video duration/track metadata, Matroska track fallback, and focused file-index/Matroska tests. This is still an internal foundation; it is not yet connected to a Downloads Library screen.

- Downloads Library: add the first domain/model foundation for downloaded titles, files, storage usage, privacy filtering, item progress, playback ordering, sorting, and media metadata. Focused unit tests are included; filesystem discovery, screens, and device verification are still pending.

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
- History: give Anime and Manga tabs independent saveable lazy-list states so scroll position and sticky-date context can be restored when returning to each tab. Source-level implementation; runtime verification pending.
- History: fix the date-header selection callback in both Anime and Manga History so tapping a date selects the correct date group.
- History: ensure inline search respects the Hide completed filter in both Anime and Manga tabs.
- History: add a persisted Relative/Absolute date display toggle; absolute dates use dd/MM/yy formatting.
- History: add a persisted Hide completed entries toggle for Anime/Manga history, based on the watched/read state of individual history entries.
- History: add In progress and Completed quick filters based on the watched/read state of each history episode/chapter, alongside existing time and Library filters.
- History: add inline session-only search from the History overflow menu; filter by Anime/Manga title, episode/chapter name, source name, or source ID, with the existing no-results state.
- History: bulk favorite result snackbars now report skipped Anime/Manga entries and only show Undo when at least one change succeeded.
- Library: add a separate non-destructive Remove from Library action for selected Anime/Manga, with a 4-second Undo. It changes only Library membership and leaves downloads, local files, entry metadata, and history untouched.
- History: bulk favorite results now report skipped Anime/Manga entries (duplicates, missing entries, failed updates, or manual category selection required); Undo appears only when at least one change succeeded.
- History: bulk Anime/Manga favorite changes now run as one operation and show one aggregate Undo action restoring each item's previous Library membership. Duplicate matches and entries requiring manual category selection are skipped.
- History: show a 4-second Undo snackbar when a swipe changes an entry's Library membership; restore its previous favorite state when Undo is selected.
- History: add a Library-style bulk-selection action bar for Anime and Manga with select all, favorite toggle, mark watched/read, bulk delete, selected count, and Done/clear-selection action.
- History: replace per-row favorite/delete buttons with swipe-right favorite and swipe-left delete; keep long-press selection and shorten the existing Undo snackbar to 4 seconds.
- Navigation: show every label when bottom-bar labels are enabled, retain only the selected label when disabled, and keep Icons Only strictly icon-only.
- Navigation: keep standard and floating bars on the same appearance-aware navigation surface so blur follows the enabled/disabled preference and rounded surfaces clip their backgrounds.
- Navigation: apply the standard bar's rounded top shape to the Material surface itself as well as its appearance layer, preventing rectangular surface bleed at the corners.
- Menus: route app-bar and Library overflow items through the shared Animetail dropdown-item component.
- Sorting: standardize local-media sort choices on the shared checked menu-item presentation while retaining all existing sort orders.
- Standardize app-bar overflow menus and shared dropdown sizing/item presentation to match original Animetail; preserve existing menu actions and custom workflows.
- Route the Library overflow menu through the shared Animetail-style dropdown component.
- Restore the original Animetail three-dot overflow menu presentation on Anime and Manga detail screens while preserving all Aniyomi Plus actions.
- UI: neutralize Update card placeholder surfaces (cover placeholder grey instead of themed surface), unify card corner radius to 12dp, and unify grid spacing for Anime and Manga update cards.
- UI: redesign History day headers to Google Photos style (clean left-aligned, transparent, primary day+date line, secondary muted "N titles" line, sticky, tap to select the date group). Remove animateItem from History list rows. Convert clear-history to the 3-dot overflow menu. Improve bottom clearance and haptics for selection entry.
- History: wire hold+swipe paint-select across LazyColumn rows (per-item bounds mapped via LazyListState visible items), add Sort/Filters/Select all/Clear history to the 3-dot overflow menu, toggle date-group selection from the sticky header, and keep the bottom clearance (max(contentPadding, navIsland)+16dp).

All notable changes to this project will be documented in this file.

The format is a modified version of [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
- `Added` - for new features.
- `Changed ` - for changes in existing functionality.
- `Improved` - for enhancement or optimization in existing functionality.
- `Removed` - for now removed features.
- `Fixed` - for any bug fixes.
- `Other` - for technical stuff.

## [Unreleased]

### Fixed
- Phase 1 (top bars, categories, overflow, hero): the played-media top bar keeps only search inline and moves settings, layout, columns, and sort into the overflow menu, so titles no longer clip on narrow screens; `PillTabRow` fades its viewport edges while more pills exist, so a peeking tab no longer looks cut mid-word; the library overflow groups `Update` (library, current category, check everything), `Sync`, reindex, and random entry into at most four top-level items with inline update sub-options; the Categories tab adds a pluralized category count caption and disclosure chevrons on the default-category and include/exclude rows; History hero cards now blur adult covers with tap-to-reveal behind the existing `historyBlurAdultCovers` preference, reset the reveal when a pager page is recycled, and expose the cover state and the reveal action to accessibility services.
- Phase 1: Downloads queue now uses localized labels, lifecycle-aware storage refresh, idle-state handling, pluralized item counts, and 48dp touch targets; History covers use a neutral placeholder with adult-cover blur/tap-to-reveal behind historyBlurAdultCovers; timeline thumbnails show a neutral placeholder; day headers expose selection semantics; drag-select documents near-edge auto-scroll as not implemented; PillTabRow labels use ellipsis and expose full-name content descriptions; library overflow drops long subtitles and renames the category update action to "Update category"; stats adds an all-time scope caption and clearer metric names and keeps status counts mutually exclusive; docs no longer claim unimplemented header collapse, pill stretch, or shared-element morphs.

### Changed
- Split `RustCoreEngine` into domain-focused engines (`RustLibraryEngine`, `RustTrackerEngine`, `RustPlayerEngine`, `RustSyncEngine`, `RustMediaEngine`); `RustCoreEngine` remains a delegating facade so existing callers are unchanged. Native JNI declarations stay in `RustCoreEngine` as the single native boundary. `*Kotlin` parity helpers are now internal to their engine. Added `RustLibraryEngineTest` to establish the public-interface test pattern.

### Improved

- UI: align the Library, detail headers, menus, and theme closer to upstream Animetail. Library language/source badges use the vibrant tertiary accent, the anime list uses flat rows like the manga list, detail headers use the upstream title style and action button contrast, the bottom action sheet uses the upstream shape, shared dropdown menus use the control surface with upstream width and padding, sort arrows use the rounded icon style, and section headers use semibold weight. The top Anime/Manga pill, cover-derived continue colors, category tab reorder, and navigation flow are kept unchanged.
- Theme: keep each dark color scheme's own surfaces instead of replacing them with neutral grey, and use near-black surface containers only for AMOLED. This restores the color in themed dark modes and keeps Monet dynamic colors more vibrant while preserving light/dark contrast.

- Anime and Manga entry details: restore the original Animetail information-header layout, spacing, typography, cover backdrop, metadata density, tag presentation, and unclipped title/metadata while retaining Aniyomi Plus source, notes, tracking, playback, and chapter/episode actions.
- Anime and Manga entry details: restore the original adaptive episode grid, source-page description collapse default, and detail content spacing without changing existing list, download, progress, or selection behavior.
- Anime and Manga detail supporting components: restore original section-header insets, cover corner shape and click treatment, missing-item spacing, and related-title row density. Keep Aniyomi Plus artwork callbacks, source-specific actions, and related-item enhancements.
- Anime episode and Manga chapter rows: restore original list-row insets, interaction treatment, metadata spacing and typography while retaining Aniyomi Plus watch-progress, download indicators, swipe actions, selection, filler/bookmark and file-size features.


### Improved
- Anime and Manga entry details: restore the original Animetail information-header layout, spacing, typography, cover backdrop, metadata density, tag presentation, and unclipped title/metadata while retaining Aniyomi Plus source, notes, tracking, playback, and chapter/episode actions.
- Anime and Manga entry details: restore the original 128 dp adaptive episode grid, source-page description collapse default, and detail content spacing without changing existing list, download, progress, or selection behavior.

- Library: restore the original Animetail Anime/Manga card presentation, including cover proportions, title overlays, badges, grid spacing, and list rows while retaining cover-derived Play/Read action colors.
- Library: restore the original three-dot overflow dropdown with clearly separated library/category refresh, sync, and random-entry actions.
- Library: keep the original filter/sort/display/group settings workflow; category tabs retain drag reordering with the original full-width selected indicator.
- Library: restore the original full-width top app bar layout on Anime and Manga screens instead of the fork's extra header wrapper and unused folding-header logic.
- Library: standardize the Anime/Manga mode pill with white icons and labels in both states; the active option retains its animated selected surface and stronger typography.
- Navigation: keep standard and floating bottom-navigation icons and labels white in selected and unselected states; use a restrained translucent white selected indicator so it does not obscure the content.
- Library: preserve the existing thumbnail-derived Play/Read action colors, luminance-aware glyph contrast, and theme fallback for missing or unreadable artwork.

### Fixed
- Build: handle the optional shared Haze state safely when attaching the navigator backdrop source, fixing the Kotlin type mismatch.
- Build: fix the floating navigation label font-size type mismatch so debug APK compilation succeeds.
- Playlists: show "No playlists yet" empty state with a Create playlist action instead of the device-videos empty message.
- Extensions: initialize install-permission state from the actual permission and re-check on return; remove the now-unimplemented iOS Mode header-collapse setting from Advanced settings.

### Improved
- CI: make test APK builds manual-only to avoid wasting runner time on every push; reuse the Gradle daemon and build cache for faster requested builds.

### Changed

- History: 3-dot overflow menu replaces clean button (filter / favorite-only / clear-all); total-entry count removed; cards compressed; date strip stays pinned below the filters and updates on scroll.
- Add `history_favorite_only` and `history_clear_all` for the History overflow menu.
- Tracker > AniList Stage 3: stats block (mean score, totals, status distribution, score histogram), airing schedule section, last-sync timestamp, inline error retry, not-logged-in CTA.
- Tracker > AniList: workspace list/edit sheet plus remote AniList search and add-to-list flow with status selection; results identify entries already in the local AniList list.
- Tracker: replaced the mixed Discover destination with a dedicated seven-section application shell, provider directory, and local-library statistics.

### Other
- Tracker: added a provider-by-provider rebuild research and architecture baseline covering the seven core destinations, independent provider workspaces, API capability boundaries, offline-first contracts and implementation phases.

### Added
- Library: play/read card icons now use the loaded thumbnail's vibrant/dominant palette color with a luminance-based black/white glyph; missing or failed covers retain the theme primary-container color.

### Changed
- Popup migration: dialogs, sheets, and menus moved to in-window overlays so Haze blur applies to them; remaining platform-window popups keep translucent fallback.
- Appearance: renamed Frost Glass to Blur; enabled category-gated Haze on in-window navigation bars, AppBar/Library/Browse/LocalVideo top bars and strips, shared cards/pills/buttons and player controls; Reader/LocalVideo surfaces use the matching top-bar/control categories, with translucent fallback where native media layers cannot provide a Compose backdrop; added advanced quality, tint opacity and per-category controls. AUTO caps blur intensity at 10 dp below a 192 MB memory class.
- Appearance: connected the shared Haze state to the active navigator content so navigation and top-bar surfaces can sample the screen behind them; made the app and Local Video scaffolds transparent so rounded navigation surfaces do not reveal an opaque black/solid parent strip.


### Fixed
- Local Video: save and restore folder/video sort selections through a Compose Saver, preventing crashes when the screen state is saved.
- CI: locate release APKs recursively under the actual Gradle variant output directory before packaging the test artifact.
- CI: run Kotlin compilation in the Gradle process with a 5 GiB heap, disable parallel project execution, and cap Gradle workers to reduce compiler memory exhaustion.
- Build: split the Tracker product shell into smaller Compose functions to prevent Kotlin backend heap exhaustion during release compilation.
- Build: repaired Kotlin compile failures in filter propagation, browse source imports, category drag-handle scope import, duplicate AppBar shape import, navigation padding overload, and player queue accessibility labels.
- Navigation: restored Library tab tap / double-tap (reselect) in bottom nav bar.
- Tracker > AniList: Stage 1 edit/delete dialogs moved to in-window overlays (blur-compatible).
- Tracker > AniList: Stage 2 dialogs moved to in-window overlays (blur-compatible) and Anime/Manga selector switched to shared pill switcher.
- UI: rounded adaptive sheet tops with gesture-bar clearance; unified Library Filter, Sort, Display and Group tabs with a 40–80% height range and scrolling; standardized overflow menu surfaces and compact neutral items.
- Entry Details: fixed episode/chapter filtering by passing downloadedOnly from UI state instead of reading global preference inside domain filter (fixes 0 episodes when Downloaded only is active).
- Entry Details: fixed cover-theme surface/text contrast and title/author wrapping for Anime and Manga; chapter titles now constrain to available row width.
- History: record Anime playback and local video recents only after MPV confirms playback has started; opening a file or a failed launch no longer counts as played.

### Changed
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
- Appearance: Frost Glass uses the existing Haze backdrop blur. Standard mode remains unchanged; API < 31 falls back to translucent surfaces.
- More → Play Video File: empty, loading, and permission-required states aligned with mpvEx layout; state actions and behavior preserved.
- More → Play Video File: video thumbnail container and shape aligned with the shared design system (appearance-aware surface, 12dp radius).
- More → Play Video File: video grid card container, shape, selection tint, duration/progress overlays, and title/metadata hierarchy aligned with mpvEx grid card; playback and click handlers preserved.
- More → Play Video File: video list row container, shape, selection tint, thumbnail sizing, overlays, and title/metadata hierarchy aligned with mpvEx list row; playback and click handlers preserved.

### Fixed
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

### Added
- Browse/Sources: search by name/language, sort menu with persistence, section counts, collapsible sections.
- Download queue: settings dialog (concurrent, speed limit, Wi-Fi only, auto-delete, retry, notifications, multi-thread MP4), per-item pause/resume, retry execution, notification gating, persistent queue sorting.
- Download queue: global pause/resume and confirmed clear queue controls.
- Network Stream: Local Network connections (SMB/FTP/WebDAV) with encrypted credentials, connection manager, remote folder browsing, and direct playback via mpv URL schemes.
- More → Play Video File: Blacklist selection action — exclude selected videos from the library; manage the blacklist from the More menu.
- More → Play Video File: Play selection action — play one or more selected local videos as a queue in library order.
- More → Play Video File: Info selection action — view details for selected local video(s).
- More → Play Video File: Share selection action — share one or more selected local videos via Android's share sheet.
- Appearance settings: new Blur intensity slider controlling backdrop blur strength in Frosted Glass and Liquid Glass modes (0–32 dp, default 16).
- Player: accessible hold-to-2× control; existing surface gestures unchanged.
- Player: add an explicit local-file intent and initialize local playback independently of network-stream sessions.

### Known limitations
- Appearance blur: same-window app overlays (sheets, alert dialogs, dialogs and anchored dropdown menus) sample the activity's Haze source. TooltipBox popups remain separate by design; native reader pages and MPV SurfaceView/video layers are not Compose sources, and third-party/system windows remain outside the app overlay host.

### Removed
- Remove the unused Diegopyl `torrentserver-aniyomi` dependency; retain the Secozzi TorrServer implementation.
- Remove the unused Conscrypt Android dependency and its native debug-symbol packaging entry; rely on the platform TLS provider.

- T1 (EPUB metadata → Rust) is complete; all CI gates pass except the source-already-formatted check, which is not enforceable until [Issue #10](https://github.com/osphvdhwj/Animetail/issues/10) lands.


### Improved
- **Local media format detection**: Move deterministic directory, ZIP/CBZ, RAR/CBR, and EPUB classification into the Rust core. Kotlin retains filesystem probing and archive access; legacy 7z/CB7/TAR/CBT archive support remains intact, and unknown extensions gain ZIP/RAR signature detection. Kotlin compile coverage is tracked in [Issue #11](https://github.com/osphvdhwj/Animetail/issues/11).
- **EPUB metadata extraction**: Move package XML metadata selection and ISO-8601 date normalization into the Rust core. Kotlin retains EPUB package discovery/XML serialization and applies the returned fields; absent optional metadata no longer interrupts import.

### Improved
- **SAF file browser rows**: Port MPV Extended's compact, wrapping metadata-chip treatment to document-tree list rows and extract a shared file-row component. Valid zero-byte files retain their size label; unavailable sizes remain omitted.

### Improved
- **Local media sort menu**: Extract the browser sort control and visibly mark the currently active ordering, following MPV Extended's explicit active-choice treatment while retaining Animetail's persisted sort preference.

### Improved
- **Recently played video cards**: Port MPV Extended's italic, tertiary-colored title treatment to local video list and grid cards, driven by Animetail's existing playback history without introducing a second tracking store.

### Fixed
- **Local media selection scope**: Make app-bar Select all and Invert actions respect the active folder and search query, matching the selection bar and preserving selections outside the visible scope.

### Improved
- **Local media browser app bar**: Centralize title resolution for selection, nested folders, playlists, and primary destinations so the header always reflects the active browser context.

### Improved
- **Local media folder cards**: Add compact duration badges over folder preview thumbnails in grid and list modes, following MPV Extended's folder-card information hierarchy.

### Improved
- **Local media playback progress**: Move resume progress from card footers onto thumbnail edges, matching MPV Extended's compact preview treatment. Apply the shared selection marker to MediaStore and SAF list thumbnails as well as grid cards.

### Improved
- **Local media card selection feedback**: Add a subtle primary-color preview scrim and outline when a video or SAF item is selected, with shared sizing and spacing tokens for status markers.

### Improved
- **Local media grid cards**: Use wrapping metadata chips in video tiles and a shared status-marker component across video and SAF cards; selection consistently takes priority over folder decoration.

### Improved
- **Local media browser metadata presentation**: Replace dense inline metadata strings with compact, wrapping chips across MediaStore list/grid cards and SAF file cards. Remove a duplicated date-added label from list rows.

### Improved
- **Video browser metadata**: Port MPV Extended-style optional date-added metadata into Animetail list and grid cards, controlled by a persisted local-media setting. Missing or invalid MediaStore timestamps are omitted.

### Improved
- **SAF grid density**: Add an in-browser column-count control for grid mode, cycling through one to five columns and persisting the choice through the existing local-media preference. Apply the same density to Files, Home folders, and the video library.

### Fixed
- **SAF size sorting**: Keep provider-reported zero-byte files in known-size ordering while placing files with unavailable size metadata after known values.

### Fixed
- **SAF unknown file sizes**: Preserve whether a document provider actually supplied a valid size, so unavailable sizes are not incorrectly reported as zero-byte files in aggregate or per-item details.

### Improved
- **SAF file details**: Show aggregate file/folder counts, known total size, unavailable size count, combined MIME types, and latest modification time alongside the selected item details.

### Added
- **SAF file sharing**: Add selected-file sharing through Android Sharesheet, including multi-file streams, provider MIME resolution, and temporary read grants. Folders are excluded from file sharing.

### Improved
- **SAF folder creation and rename**: Route document-tree mutations through the dedicated operations layer and validate trimmed display names, reserved dot names, path separators, control characters, and content-provider URIs before requesting provider changes.

### Fixed
- **SAF delete and folder-cycle validation**: Validate the full delete batch before touching storage, reject duplicate or non-content source URIs consistently, and use path-segment-aware fallback checks when a document provider cannot determine folder ancestry.


### Fixed
- **SAF file-operation preflight**: Reject duplicate or invalid source URIs before starting a copy/move batch, centralize request validation, and use path-boundary checks for folder-cycle fallback detection so similarly prefixed sibling folders are not mistaken for descendants.


### Improved
- **MPV Extended-style browser sorting**: Added A–Z/Z–A name ordering and both date directions to the MediaStore library and SAF document listings. Unknown timestamps remain last in reverse date modes, folders stay grouped ahead of files, and the selected order persists through the existing local-media sort preference.


### Fixed
- **Recents ordering**: The Recents destination and its Home shortcut now always sort by last-played time, independent of the library's selected sort mode. Library and playlist sorting continue to honor the user's chosen order.


### Improved
- **MPV Extended-style browser navigation**: Rounded the primary Home/Recents/Playlists/Files navigation surface and added hierarchical system-back handling. Back now clears active selection first, then unwinds folder, playlist, or SAF directory navigation before leaving the browser.


### Improved
- **MPV Extended-style bulk selection**: Added select-all and invert-selection actions to the local media selection toolbar. Both operate on the currently visible folder/search scope while preserving selections outside that scope; select-all is disabled when the visible set is already selected.

### Improved
- **SAF breadcrumb navigation**: Replaced plain-text path links with compact selected chips and middle-path collapsing, keeping the storage root and current folder reachable on deep paths.

### Improved
- **Local video list redesign**: Reworked list entries into compact, landscape-thumbnail rows with clearer selection feedback and consolidated duration, size, resolution, folder, and resume metadata.

### Improved
- **Local video grid redesign**: Replaced oversized poster cards with compact, density-aware tiles; moved duration onto the preview, tightened metadata, and clarified selection feedback.

### Improved
- **SAF file-type filtering**: Replaced the hidden type dropdown with persistent, horizontally scrollable filter chips; changing a filter still clears stale selections and respects operation locking.

### Improved
- **Local media folder browsing**: Unified folder grid/list rows and added aggregate video count, total size, and combined duration metadata with overflow-safe totals.

### Improved
- **Local media frontend polish**: Added a one-tap clear-selection action, actionable search-empty state, filled selected navigation icons, clearer playlist availability, and compact playlist rows with dedicated play and overflow actions.

### Improved
- **Local media browser frontend foundation**: Replaced the icon-only bulk toolbar with labelled, horizontally scrollable actions; centralized the Home/Recents/Playlists/Files navigation; standardized the library empty state and added a playlist section header. Rename is shown only for a single MediaStore item.

### Fixed
- **Legacy SAF move recovery safety**: Migrate an old pending move only when its completed-copy journal exactly matches every source; incomplete or malformed records are downgraded to interrupted so originals are never offered for deletion without verified copies.

### Fixed
- **SAF completion journal integrity**: A source can be marked complete only when its final destination name matches the name already reserved in the operation journal; repeated completion remains idempotent without allowing the recorded name to drift.

### Fixed
- **SAF batch filename reservations**: Include other sources' journaled reservations when choosing names and reject case-insensitive reservation collisions or attempts to silently change an existing source reservation. Provider-assigned names are checked transactionally before being persisted.

### Fixed
- **SAF destination replacement state guard**: Permit destination changes only for operations blocked by a storage-permission failure, preventing active or terminal journal entries from being redirected.

### Fixed
- **SAF operation state transitions**: Validate journal state changes against the operation lifecycle, allowing retries and move approval outcomes while preventing completed or declined operations from regressing to active states.


### Fixed
- **SAF worker input validation**: Preserve source URI entries through WorkManager enqueue and reject null, blank, malformed, non-content, or duplicate sources before creating a journal or touching destination storage.

### Fixed
- **SAF destination-change recovery**: When a permission-blocked operation is redirected to a different folder, clear destination-specific completion markers and reserved names atomically so every source is copied into the new destination. Regranting access to the same folder retains completed work.

### Fixed
- **SAF retry journal validation**: Reject retry records with blank/duplicate source rows, mismatched totals, invalid completed counts, or malformed URIs instead of silently filtering corrupt journal entries.

### Fixed
- **SAF destination filename bounds**: Keep collision-suffixed copy names within the 240-character provider limit, preserve extensions where possible, and avoid truncating UTF-16 surrogate pairs.

### Fixed
- **SAF clipboard URI validation**: Reject a paste when any saved clipboard URI cannot be parsed instead of silently omitting that source and potentially clearing a partially invalid move clipboard.

### Improved
- **SAF partial delete recovery**: Keep items that the storage provider failed to delete selected after refresh, making failed deletions easy to identify and retry without reselecting the entire batch.

### Fixed
- **SAF partial move retry**: Remove successfully moved items from the move clipboard after a partial batch, leaving only failed items queued so retrying does not target items that already moved.

### Improved
- **SAF folder destination validation**: Use the document provider's child-document relationship check to block copying or moving a folder into its own descendant, retaining a document-ID fallback for providers that do not implement the check.
- **SAF folder copy/move selection**: Folder entries can now be selected as operation sources alongside files when a separate destination folder is selected; provider support determines whether folder copying is available.
- **SAF file details**: The details dialog now scrolls for large selections and shows the containing folder, URI, unavailable metadata states, and an explicit notice when a selection exceeds the 20-item display limit.
- **SAF browser filtered empty states**: Explain whether search, type filtering, or both removed all visible results, and provide a one-tap clear-filters action.
- **SAF operation state consistency**: Disable folder navigation, type-filter changes, storage-root switching, and refresh while a document-provider mutation is active; keep active rename/create dialogs from being dismissed mid-operation.
- **SAF single-item operations responsiveness**: Run folder creation and item renaming through the IO dispatcher, prevent overlapping document-provider mutations, and keep playback/navigation blocked only while the operation is active.
- **SAF file operations responsiveness**: Run document-provider copy and move batches on the IO dispatcher, check cancellation between items, reject self/descendant destinations, and show in-progress feedback without blocking browser navigation.
- **SAF operation exclusivity**: Prevent overlapping copy/move batches and block file selection or playback while a batch is running, avoiding stale selections and competing document-provider mutations.
- **SAF bulk deletion responsiveness**: Execute multi-item document-provider deletion on the IO dispatcher, check cancellation between items, and report partial success without blocking the browser.

### Improved
- **SAF file sorting and metadata**: Keep folders alphabetically grouped before files, place entries with unavailable size/date metadata after known values, and show consistent file type and modified-date details in Grid and List views.


### Improved
- **Local media browser SAF thumbnails**: Respect the existing thumbnail-display preference in SAF Grid/List, propagate coroutine cancellation during thumbnail decoding, and reject recycled bitmap cache entries to prevent stale previews.


### Added
- **Anime4K shader foundation for the MPV player**: Added the Anime4K shader catalog and manager plus bundled Anime4K shader assets, including CNN restoration and common preprocessing/debanding/detail filters. Shader availability depends on renderer/device support.
- **Live seek-frame previews**: Extract actual frames from the playing video around the seek position, scale and cache preview frames, serialize retriever access, and ignore stale requests; use the source thumbnail as a fallback for unsupported/protected streams.
- **Tracker synchronization recovery**: Added provider-level recovery for failed syncs, queued-edit visibility, actionable conflict resolution, remote conflict detection, conflict refresh/clearing, and Trakt watchlist import.

### Changed
- **Download and playback settings surfaces**: Refreshed the Download Queue, Storage, and Play Video pages while keeping them within the app's shared visual language.
- **Release build setup**: Standardized the APK workflow on JDK 21 and added explicit installation of Rust's `aarch64-linux-android` target before the native Rust build.

### Fixed
- **Tracker sync edge cases**: Preserve sync preferences during library refresh, avoid retry loops for disconnected tracker accounts, and correct conflict collection scope during provider imports.

### Build status
- The consolidated `master` source has not yet produced a verified release APK. The 2026-12-09 GitHub Actions build stopped in `:app:buildRustCore` because the Android Rust target standard library was not installed. The release workflow is being updated to install that target explicitly; do not treat this source snapshot as a published APK.

### Added
- **mpvEx M3 Expressive Player UI Port**: Completely overhauled the video player HUD to match the Material 3 Expressive design from [mpvEx](https://github.com/marlboro-advance/mpvEx).
  - `ControlsSurface` circular/pill button system with optional frosted glass background (`LocalHidePlayerButtonsBackground`)
  - `ControlsGroup` for automatic spacing of related circular controls
  - `FilledControlsButton` for high-emphasis primary actions
  - Animated squiggly / standard / thick `MpvExSeekbar` with Canvas-drawn wavy sine-wave, A-B loop gold markers, chapter dots, and detached vertical pill thumb
  - `SeekbarWithTimers` wiring new seekbar with Monospace `VideoTimer`
  - `SlideToUnlock` pill (200×64dp) replacing the corner lock button — 85% swipe threshold, haptic on unlock, Lock→LockOpen crossfade
  - `SpeedControlSlider` expandable speed stops bar (0.5×–4×) with `CompactSpeedIndicator` collapsed pill
  - `SeekPlayerUpdate` HUD overlay ("MM:SS [+00:10]" in Monospace) shown while seeking
  - `SpeedPlayerUpdate` HUD animating expanded → compact after 1500 ms
  - Monospace title pill + `basicMarquee` chapter pill in `CurrentChapter` and `TopLeftPlayerControls`
  - Circular back button in `TopLeftPlayerControls`
  - Decoder badge pill + quick-cycle tap in `TopRightPlayerControls`
  - Autoplay switch + Cast/Audio/Subtitle/Quality/More as individual circular buttons in `TopRightPlayerControls`
  - 56dp Prev/Next + 64dp Play/Pause circular buttons with `CircularProgressIndicator` loading state in `MiddlePlayerControls`
  - Scrollable bottom-left row: Lock, ScreenRotation, Speed pill, Repeat, A-B text pill, CurrentChapter
  - Frame Navigation expandable pill (`−1f | Camera | +1f`) in `BottomRightPlayerControls`
  - Slim 10dp rounded `BrightnessSlider` / `VolumeSlider` with `ControlsSurface` card wrapper
  - `SeekbarStyle` preference (`Wavy` / `Standard` / `Thick`) in `PlayerPreferences`
  - `hidePlayerButtonsBackground` ("Minimal HUD") preference toggle in `MoreSheet`
  - mpvEx-style Sleep Timer header in `MoreSheet` with Quick Presets (15 m / 30 m / 45 m / 60 m)
  - Dark `mpvExPlayerScheme` (`surfaceContainer #1E1B24`) applied around the whole player controls tree

### Added (previous session)
- **Unified Frosted Glass & Spring Design System (`DS`)**: Added core `DS` tokens, specular glass surface modifiers (`glassSurface`, `glassIsland`, `glassBento`, `glassPill`, `playerFrostedGlass`), and shared-`MutableInteractionSource` bouncy press helpers (`bouncyPress`, `bouncyClickable`, `bouncyCombinedClickable`) inside `presentation-core` and re-exported in `:app`.
- **Frosted Dialogs (`AppAlertDialog`)**: Added a unified frosted dialog wrapper (`DS.radiusBento`, hairline border, high-legibility `0.96f` overlay fill) and migrated Browse, History, Library, Updates, Extensions, and Settings list dialogs.
- **Native Rust Core Engine (`rust/animetail_core` & `RustCoreEngine`)**: Added Rust-backed title canonicalization, fuzzy relevance ranking, natural sorting, entry filtering, video aspect/gesture/A-B loop math, and storage path sanitization packaged as `libanimetail_rust.so` (`arm64-v8a`) with JVM fallback and `RustCoreEngineTest` unit coverage.

### Changed & Improved
- **Whole-App UI Consistency Overhaul**:
  - Updated `AdaptiveSheet` (mobile top-24dp sheet with drag handle and internal navigation-bar padding), `TabbedDialog`, `TabbedScreen`, `AppBar`, `DropdownMenu`, `Chip`, `SectionCard`, `Pill`, `CollapsibleBox`, `ActionButton`, `Button`, `AppFloatingActionButton`, `SpeedDialFab`, and `EntryBottomActionMenu`.
  - Redesigned the morphing `FloatingIslandNavigationBar`, streamlined `MoreScreen`, cleaned up `AnimeHistoryItem` / `MangaHistoryItem`, and refreshed `LibraryMediaSwitcher`, `LibraryTabs`, `LibraryBadges`, `ItemCover`, and `AnimeCover`.
  - Overhauled **Discover** (`TrackingTab`, `DailyALDiscoverComponents`), **Video Player HUD** (`PlayerControls`, `TopLeft/TopRight/Middle/BottomLeft/BottomRightPlayerControls`, `SeekBar`, `CurrentChapter`, `ExpandableCard`, `OutlinedNumericChooser`), and **Manga Reader** (`ReaderAppBars`, `BottomReaderBar`, `ChapterNavigator`, `GeneralSettingsPage`, `ColorFilterPage`) with frosted surfaces and spring motion.
  - Grouped Settings items visually per `PreferenceGroup` while preserving flat `LazyColumn` virtualization and search highlight scrolling; unified Bento Stats margins/cards, `StorageScreenContent`, `OnboardingScreen`, `UniversalTrackerSyncDashboard`, `AnimeInfoHeader`/`MangaInfoHeader`, and `download_item.xml`.
  - Enabled scrollable Browse tabs (`Sources` / `Extensions`) with full non-truncated labels.

### Fixed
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

### Improved
- Show updates and upcoming filter icon as active for categories ([@Secozzi](https://github.com/Secozzi)) ([#3772](https://github.com/mihonapp/mihon/pull/3772))
- Show scores in MangaUpdates search results (and authors for `id:` prefix searches) ([@MajorTanya](https://github.com/MajorTanya)) ([#3795](https://github.com/mihonapp/mihon/pull/3795))
- Remove whitespace from MAL and MB `id:` prefix search inputs before searching ([@MajorTanya](https://github.com/MajorTanya)) ([#3793](https://github.com/mihonapp/mihon/pull/3793))

### Fixed
- Fixed app and extension update check running again on configuration change ([@AntsyLich](https://github.com/AntsyLich)) ([#3708](https://github.com/mihonapp/mihon/pull/3708))
- Fixed MangaBaka user start/finish dates drifting in negative offset timezones ([@MajorTanya](https://github.com/MajorTanya)) ([#3711](https://github.com/mihonapp/mihon/pull/3711))
- Fixed MangaBaka scores being wrong when score step size was set to > 1 ([@MajorTanya](https://github.com/MajorTanya)) ([#3740](https://github.com/mihonapp/mihon/pull/3740))

## [v0.20.4] - 2026-08-05
### Fixed
- Fixed some dates being wrongly shown as "Today" or otherwise closer in time ([@MajorTanya](https://github.com/MajorTanya)) ([#3696](https://github.com/mihonapp/mihon/pull/3696))
- Swapped keyEvent listeners for left and right keyboard arrow keys as they were swapped in the code causing the opposite of the desired behavior([@alphastark](https://github.com/alphastark)) ([#2219](https://github.com/aniyomiorg/aniyomi/pull/2219))
- Fix some malformed translated strings that made the player quit when Aniskip was enabled ([@686udjie](https://github.com/686udjie)) ([#2217](https://github.com/aniyomiorg/aniyomi/pull/2217))

## [v0.20.3] - 2026-08-04
### Added
- Add Category filtering for the Updates tab ([@MajorTanya](https://github.com/MajorTanya)) ([#3589](https://github.com/mihonapp/mihon/pull/3589))
- Add Category filtering for the Upcoming calendar ([@MajorTanya](https://github.com/MajorTanya)) ([#3607](https://github.com/mihonapp/mihon/pull/3607))

### Changed
- Update default user agent to Chrome 149 ([@AntsyLich](https://github.com/AntsyLich)) ([#3678](https://github.com/mihonapp/mihon/pull/3678))

### Improved
- Spoof `Sec-CH-UA` client hints in WebView to match the user agent ([@AntsyLich](https://github.com/AntsyLich)) ([#3678](https://github.com/mihonapp/mihon/pull/3678))

### Fixed
- Fixed extension installation with shizuku installer ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#3676](https://github.com/mihonapp/mihon/pull/3676))
- Fixed `X-Requested-With` spoofing leaking to unrelated callers ([@AntsyLich](https://github.com/AntsyLich)) ([#3678](https://github.com/mihonapp/mihon/pull/3678))
- Fixed reader loading indefinitely in some scenarios ([@AntsyLich](https://github.com/AntsyLich)) ([#3686](https://github.com/mihonapp/mihon/pull/3686))
- Fixed MyAnimeList error for list entries with partial start/finish reading dates by setting those dates to either Jan 1st or 1st of the month ([@MajorTanya](https://github.com/MajorTanya)) ([#3573](https://github.com/mihonapp/mihon/pull/3573))

## [v0.20.2] - 2026-08-01
### Added
- Add Tokyo Night Theme ([@xMohnad](https://github.com/xMohnad)) ([#3502](https://github.com/mihonapp/mihon/pull/3502))

### Changed
- Detect Shizuku with permission check ([@Small-Ku](https://github.com/Small-Ku)) ([#3565](https://github.com/mihonapp/mihon/pull/3565))

### Improved
- Library search ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#3554](https://github.com/mihonapp/mihon/pull/3554))
  - Support logical operators (`&&`, `||`, `-`), implicit `AND` separators, and nested expressions with `()`
  - Add comparison operators (`>`, `>=`, `<`, `<=`, `=`) for `id`, `added`, `fetchinterval` / `fi`, `nextupdate` / `nu`, `unread`, `read`, and `total` (Uses `yyyy-MM-dd` dates for `added` and `nextupdate`)
  - Support field-specific prefixes (`title`, `author`, `artist`, `description` / `desc`, `genre` / `tag`, `source` / `src`, `source_id` / `src_id`, `notes` / `note`, `language` / `lang`) and empty field matching (`""`, `''`)
- Always use Private installer to update privately installed extensions ([@MajorTanya](https://github.com/MajorTanya)) ([#3614](https://github.com/mihonapp/mihon/pull/3614))

### Fixed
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

### Changed
- Change all reference of extension repo to extension store ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Change the term "Obsolete" to "Orphaned" for extensions ([@AntsyLich](https://github.com/AntsyLich)) ([#3383](https://github.com/mihonapp/mihon/pull/3383))
- Don't use GMS to detect if GMS is available ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3525](https://github.com/mihonapp/mihon/pull/3525))

### Improved
- Show usernames in Tracking settings ([@MajorTanya](https://github.com/MajorTanya)) ([#3533](https://github.com/mihonapp/mihon/pull/3533))

### Fixed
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
### Added
- Add support for `tachiyomix` 1.6 extensions ([@AntsyLich](https://github.com/AntsyLich))
- Add support for `tachiyomix` extension index format ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Add vertical chapter navigator for long strip mode ([@AntsyLich](https://github.com/AntsyLich)) ([#3377](https://github.com/mihonapp/mihon/pull/3377))
- Add option to open app settings from system settings ([@JFronny](https://github.com/JFronny)) ([#3180](https://github.com/mihonapp/mihon/pull/3180))

### Changed
- Change the term "extension repo" to "extension store" ([@AntsyLich](https://github.com/AntsyLich)) ([#3349](https://github.com/mihonapp/mihon/pull/3349))
- Change the term "Obsolete" to "Orphaned" for extensions ([@AntsyLich](https://github.com/AntsyLich)) ([#3383](https://github.com/mihonapp/mihon/pull/3383))
- Remove text limit of manga notes ([@AntsyLich](https://github.com/AntsyLich)) ([#3410](https://github.com/mihonapp/mihon/pull/3410))
- Tweak Catppuccin color scheme for clarity ([@xenitane](https://github.com/xenitane)) ([#3436](https://github.com/mihonapp/mihon/pull/3436))
- Update app shortcuts to use app icon color scheme ([@NGB-Was-Taken](https://github.com/NGB-Was-Taken)) ([#2835](https://github.com/mihonapp/mihon/pull/2835))

### Improved
- Batch database operations during backup restore for improved performance ([@Lolle2000la](https://github.com/Lolle2000la)) ([#3267](https://github.com/mihonapp/mihon/pull/3267))

### Fixed
- Add missing `outlineVariant` color to Nord theme ([@CompileConnected](https://github.com/CompileConnected)) ([#3184](https://github.com/mihonapp/mihon/pull/3184))
- Continue reading button missing when unread filter is off ([@AntsyLich](https://github.com/AntsyLich)) ([#3382](https://github.com/mihonapp/mihon/pull/3382))
### Improved
- Allow options in mpv.conf to override options set by `AniyomiMPVView` ([@Secozzi](https://github.com/Secozzi)) ([#151](https://github.com/quickdesh/Animiru/pull/151))

## [v0.19.9.0] - 2026-04-12
### Added
- MPV: Implement MpvConfig for file management and custom button setup ([#375](https://github.com/Dark25/animetail2/pull/375))
- Add dedicated "Support Us" screen ([@AntsyLich](https://github.com/AntsyLich)) ([#3200](https://github.com/mihonapp/mihon/pull/3200))
- One time popup asking for donation from long time users ([@AntsyLich](https://github.com/AntsyLich)) ([#3203](https://github.com/mihonapp/mihon/pull/3203))

### Changed
- Don't prompt users to enable Google Play services if disabled or unavailable ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3152](https://github.com/mihonapp/mihon/pull/3152))
- Make "Support Us" more prominent in More screen ([@AntsyLich](https://github.com/AntsyLich)) ([#3196](https://github.com/mihonapp/mihon/pull/3196))

### Improved
- Show informative error when trying to add unapproved titles to list on MAL ([@MajorTanya](https://github.com/MajorTanya)) ([#3155](https://github.com/mihonapp/mihon/pull/3155))
- Show AniList publishing type based on country of origin ([@zweimach](https://github.com/zweimach)) ([#3100](https://github.com/mihonapp/mihon/pull/3100))

### Fixed
- Fix AniList user list item fetch erroring ([@AntsyLich](https://github.com/AntsyLich)) ([#3220](https://github.com/mihonapp/mihon/pull/3220))
- Fix app trying to split long strip when not needed ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3121](https://github.com/mihonapp/mihon/pull/3121))
- Fix regression with installing/updating extensions ([@AntsyLich](https://github.com/AntsyLich))

### Other
- Translations update from Hosted Weblate ([#3141](https://github.com/mihonapp/mihon/pull/3141), [#3222](https://github.com/mihonapp/mihon/pull/3222))
- Update aboutLibraries to v14.0.1
- Update kotlinx.serialization to v1.11.0
- Update moko.resources to v0.26.3
- Update Compose BOM to v2026.04.00
- Update Firebase BOM to v34.12.0

## [v0.19.7] - 2026-03-23
Same as v0.19.6

## [v0.19.6] - 2026-03-23
### Fixed
- Fix app crashing when trying to add extension repo with existing signature ([@AntsyLich](https://github.com/AntsyLich)) ([`cb0e329`](https://github.com/mihonapp/mihon/commit/cb0e329))
- Potentially fix 'database is locked' crash ([@AntsyLich](https://github.com/AntsyLich)) ([`f8e82b9`](https://github.com/mihonapp/mihon/commit/f8e82b9))
- Fix occasional crash when mass installing/uninstalling extension using `PackageManager` ([@AntsyLich](https://github.com/AntsyLich)) ([`42daa3f`](https://github.com/mihonapp/mihon/commit/42daa3f))
- Fix app crash on startup on some Android TV ([@AntsyLich](https://github.com/AntsyLich)) ([`b40f1d3`](https://github.com/mihonapp/mihon/commit/b40f1d3))

## [v0.19.5] - 2026-03-20
### Changed
- Retry in reader now redownloads image ([@AntsyLich](https://github.com/AntsyLich)) ([#3089](https://github.com/mihonapp/mihon/pull/3089))

### Fixed
- Fix performance regression introduced in v0.19.4 ([@AntsyLich](https://github.com/AntsyLich)) ([#3082](https://github.com/mihonapp/mihon/pull/3082))
- Fix duplicate key crash in duplicate detection ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3040](https://github.com/mihonapp/mihon/pull/3040))
- Fix MangaUpdates HTTP 4XX errors ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3021](https://github.com/mihonapp/mihon/pull/3021))
- Fix WebView JavaScript dialogs popup after screen is closed ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3041](https://github.com/mihonapp/mihon/pull/3041))
- Fix extension actions disappearing after installing and uninstalling in same session ([@leodyversemilla07](https://github.com/leodyversemilla07)) ([#3049](https://github.com/mihonapp/mihon/pull/3049))

## [v0.19.4] - 2026-02-25
### Added
- Added a description for the horizontal seek gesture setting ([@kenkoro](https://github.com/kenkoro)) ([#2224](https://github.com/aniyomiorg/aniyomi/pull/2224))
- Added settings to hide episode and chapter timestamps when extensions provide bad data
- Automatically remove downloads on Suwayomi after reading, configurable via extension settings ([@cpiber](https://github.com/cpiber)) ([#2673](https://github.com/mihonapp/mihon/pull/2673))
- Display author & artist name in MAL search results ([@MajorTanya](https://github.com/MajorTanya)) ([#2833](https://github.com/mihonapp/mihon/pull/2833))
- Add filter options to Updates tab ([@MajorTanya](https://github.com/MajorTanya)) ([#2851](https://github.com/mihonapp/mihon/pull/2851))
- Add bookmarked chapters to chapter download options ([@NarwhalHorns](https://github.com/NarwhalHorns)) ([#2891](https://github.com/mihonapp/mihon/pull/2891))
- Add `src:` prefix to search the library by source ID ([@MajorTanya](https://github.com/MajorTanya)) ([#2927](https://github.com/mihonapp/mihon/pull/2927))
  - Add `src:local` as a way to search for Local Source entries ([@MajorTanya](https://github.com/MajorTanya)) ([#2928](https://github.com/mihonapp/mihon/pull/2928))

### Changed
- Update tracker icons ([@AntsyLich](https://github.com/AntsyLich)) ([#2773](https://github.com/mihonapp/mihon/pull/2773))
- Add a small increment to chapter number before comparison to fix progress sync issues for Suwayomi ([@cpiber](https://github.com/cpiber)) ([#2657](https://github.com/mihonapp/mihon/pull/2675))
- Add all pages of adjacent chapters in the UI instead of only the first or last three ([@AntsyLich](https://github.com/AntsyLich)) ([#2995](https://github.com/mihonapp/mihon/pull/2995))
- Going back now first clears search query on browse extension tab ([@cuong-tran](https://github.com/cuong-tran)) ([#2906](https://github.com/mihonapp/mihon/pull/2906))
- Automatic library updates now run even when connected to a VPN ([@AntsyLich](https://github.com/AntsyLich)) ([#2773](https://github.com/mihonapp/mihon/pull/2773))

### Improved
- Minimize memory usage by reducing in-memory cover cache size ([@Lolle2000la](https://github.com/Lolle2000la)) ([#2266](https://github.com/mihonapp/mihon/pull/2266))
- Optimize MAL search queries ([@MajorTanya](https://github.com/MajorTanya)) ([#2832](https://github.com/mihonapp/mihon/pull/2832))
- Reword download reindexing message to avoid confusion ([@MajorTanya](https://github.com/MajorTanya)) ([#2874](https://github.com/mihonapp/mihon/pull/2874))
- Rework internals for better performance ([@Lolle2000la](https://github.com/Lolle2000la)) ([#2955](https://github.com/mihonapp/mihon/pull/2955))
- Optimize tracked library filter ([@NarwhalHorns](https://github.com/NarwhalHorns)) ([#2977](https://github.com/mihonapp/mihon/pull/2977))
- Make volume gesture the same sensitivity as brightness ([@jmir1](https://github.com/jmir1))
- Utilize tracker for library duplicate detection ([@NarwhalHorns](https://github.com/NarwhalHorns)) ([#2977](https://github.com/mihonapp/mihon/pull/2978))
### Fixed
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
### Fixed

- Fix Hosters feature detection (again) ([@hollowshiroyuki](https://github.com/hollowshiroyuki)) ([#2216](https://github.com/aniyomiorg/aniyomi/pull/2216))

## [v0.18.1.3 - 2025-10-26
### Fixed

- Fix source Seasons/Hosters feature detection ([@hollowshiroyuki](https://github.com/hollowshiroyuki)) ([#2195](https://github.com/aniyomiorg/aniyomi/pull/2195))
- Fix shared download cache messing up downloaded episodes detection ([@choppeh](https://github.com/choppeh)) ([#2184](https://github.com/aniyomiorg/aniyomi/pull/2184))
- Fix Shikimori anime tracking ([@danya140](https://github.com/danya140)) ([#2205](https://github.com/aniyomiorg/aniyomi/pull/2205))

## [v0.18.1.0] - 2025-10-02
### Fixed

- Fix list view resetting scroll upon exiting child ([@quickdesh](https://github.com/quickdesh)) ([#1982](https://github.com/aniyomiorg/aniyomi/pull/1982))
- Fix episode number parsing ([@Secozzi](https://github.com/Secozzi)) ([#2096](https://github.com/aniyomiorg/aniyomi/pull/2096))
- Fix tracking menu not opening on add to library ([@Secozzi](https://github.com/Secozzi)) ([#2098](https://github.com/aniyomiorg/aniyomi/pull/2098))
- Fix stop/continue anime download button ([@Secozzi](https://github.com/Secozzi)) ([#2099](https://github.com/aniyomiorg/aniyomi/pull/2099))
- Fix creating/restoring backups between mihon and aniyomi ([@Secozzi](https://github.com/Secozzi)) ([#2117](https://github.com/aniyomiorg/aniyomi/pull/2117))

### Added

- Add support for new parameters from ext lib 16 ([@quickdesh](https://github.com/quickdesh)) ([#1982](https://github.com/aniyomiorg/aniyomi/pull/1982))
- Add player settings to the main settings screen ([@jmir1](https://github.com/jmir1)) ([#2081](https://github.com/aniyomiorg/aniyomi/pull/2081))
- Add seasons support ([@Secozzi](https://github.com/Secozzi)) ([#2095](https://github.com/aniyomiorg/aniyomi/pull/2095))

## [v0.18.0.1] - 2025-07-06
### Fixed

- Fix crash on migration ([@Secozzi](https://github.com/Secozzi)) ([#2079](https://github.com/aniyomiorg/aniyomi/pull/2079))

## [v0.18.0.0] - 2025-07-05
### Added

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

### Improved

- Show "Now" instead of "0 minutes ago" ([@Secozzi](https://github.com/Secozzi)) ([#1715](https://github.com/aniyomiorg/aniyomi/pull/1715))
- Add headers when using 1dm as external player ([@Secozzi](https://github.com/Secozzi)) ([#2032](https://github.com/aniyomiorg/aniyomi/pull/2032))
- feat: add navbar preferences for updates, history, and label visibility ([#189](https://github.com/aniyomiorg/aniyomi/pull/1674))
- feat: implement repository hide/show functionality
- feat: add support for repository icon extensions

### Fixed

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

### Other

- Merge from mihon until 0.16.5 ([@Secozzi](https://github.com/Secozzi)) ([#1663](https://github.com/aniyomiorg/aniyomi/pull/1663))
  - Merge until latest mihon commits ([@Secozzi](https://github.com/Secozzi)) ([#1693](https://github.com/aniyomiorg/aniyomi/pull/1693))
  - Merge until latest mihon commits (v0.17.0) ([@Secozzi](https://github.com/Secozzi)) ([#1804](https://github.com/aniyomiorg/aniyomi/pull/1804))
  - Merge until latest mihon commits (v0.18.0) ([@Secozzi](https://github.com/Secozzi)) ([#1863](https://github.com/aniyomiorg/aniyomi/pull/1863))
- Remove ACRA crash report analytics ([@jmir1](https://github.com/jmir1)) ([`d3c6a15`](https://github.com/aniyomiorg/aniyomi/commit/d3c6a159d82ca239c10e8f5822c3b2046c5545f2), [`5ae35c8`](https://github.com/aniyomiorg/aniyomi/commit/5ae35c891b90ae927200185641240280effaf667))

## [v0.16.4.3] - 2024-07-01
### Fixed

- Fix extensions disappearing due to errors with the ClassLoader ([@jmir1](https://github.com/jmir1)) ([`959f84a`](https://github.com/aniyomiorg/aniyomi/commit/959f84ab41859f90c458c076d83d363ae086e47f))

## [v0.16.4.2] - 2024-07-01
### Fixed

- Hotfix to eliminate all proguard issues causing errors and crashes ([@jmir1](https://github.com/jmir1)) ([`a8cd723`](https://github.com/aniyomiorg/aniyomi/commit/a8cd7233dfdf26c98ff86b1871a7ac5774379b5e), [`a7644c2`](https://github.com/aniyomiorg/aniyomi/commit/a7644c268153fc0b9f10c27202591f960c6f6384), [`5045fa1`](https://github.com/aniyomiorg/aniyomi/commit/5045fa18ce5a1faa2130f1a33609e43d8453f078))

## [v0.16.4.1] - 2024-07-01
### Fixed

- Hotfix release to address errors with extensions ([@jmir1](https://github.com/jmir1)) ([`98d2528`](https://github.com/aniyomiorg/aniyomi/commit/98d252866e17beba7d9a4d094797e23c05ead6c1))

## [v0.16.4.0] - 2024-07-01
### Fixed

- Fix pip not broadcasting intent in A14+ ([@quickdesh](https://github.com/quickdesh)) ([#1603](https://github.com/aniyomiorg/aniyomi/pull/1603))
- Fix advanced player settings crash in android ≤ 10 ([@perokhe](https://github.com/perokhe)) ([#1627](https://github.com/aniyomiorg/aniyomi/pull/1627))

### Improved

- Hide the skip intro button if the skipped amount == 0 ([@abdallahmehiz](https://github.com/abdallahmehiz)) ([#1598](https://github.com/aniyomiorg/aniyomi/pull/1598))

### Other

- Merge from mihon until mihon 0.16.2 ([@Secozzi](https://github.com/Secozzi)) ([#1578](https://github.com/aniyomiorg/aniyomi/pull/1578))
  - Merge from mihon until 0.16.4 ([@Secozzi](https://github.com/Secozzi)) ([#1601](https://github.com/aniyomiorg/aniyomi/pull/1601))
## [v0.17.0] - 2024-10-26
### Added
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

### Changed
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

### Improved
- Reader performance
  - Avoid unnecessary copying when processing reader image ([@FooIbar](https://github.com/FooIbar)) ([#691](https://github.com/mihonapp/mihon/pull/691))
  - Significantly improve performance when loading extremely long images in long strip mode ([@FooIbar](https://github.com/FooIbar)) ([#692](https://github.com/mihonapp/mihon/pull/692))
  - Use `Bitmap.Config.HARDWARE` if possible to improve image loading speed ([@wwww-wwww](https://github.com/wwww-wwww)) ([#687](https://github.com/mihonapp/mihon/pull/687))
  - Improve preloading in long strip mode ([@FooIbar](https://github.com/FooIbar)) ([#1076](https://github.com/mihonapp/mihon/pull/1076))
- Performance when looking up specific files ([@raxod502](https://github.com/raxod502)) ([#728](https://github.com/mihonapp/mihon/pull/728))
- Chapter number parsing ([@Naputt1](https://github.com/Naputt1)) ([`6a80305`](https://github.com/mihonapp/mihon/commit/6a80305d6c572da6c08c0c69f5c25ff26ecf7383))
- Error message on restoring if backup decoding fails ([@vetleledaal](https://github.com/vetleledaal)) ([#1056](https://github.com/mihonapp/mihon/pull/1056))

### Removed
- Legacy download folder names no longer supported ([@AntsyLich](https://github.com/AntsyLich)) ([`e55e5f6`](https://github.com/mihonapp/mihon/commit/e55e5f6f64f872475d370d6ce0c186e2601776e4))
- Remove legacy broken source and history backup ([@AntsyLich](https://github.com/AntsyLich)) ([`518abf0`](https://github.com/mihonapp/mihon/commit/518abf032ccb9bb45d197927be2a5faca4167d29))
- Remove more unnecessary permissions from Firebase dependency ([@AntsyLich](https://github.com/AntsyLich)) ([`02af9b1`](https://github.com/mihonapp/mihon/commit/02af9b1acf9f590d29560bc3fc90d206e8e6e1af))
  - Fix mishap in `02af9b1` ([@AntsyLich](https://github.com/AntsyLich)) ([`f22767d`](https://github.com/mihonapp/mihon/commit/f22767d863a0fa001f93f24092cd5ade87350502))

### Fixed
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

### Other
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

## [v0.16.5] - 2024-04-09
### Added
- Relative date for up to a week in the future ([@sirlag](https://github.com/sirlag)) ([#415](https://github.com/mihonapp/mihon/pull/415))
- Advance setting to install custom color profiles ([@wwww-wwww](https://github.com/wwww-wwww)) ([#523](https://github.com/mihonapp/mihon/pull/523))

### Changed
- Permanently enable 32-bit color mode ([@wwww-wwww](https://github.com/wwww-wwww)) ([#523](https://github.com/mihonapp/mihon/pull/523))

### Fixed
- Wrong dates in Updates and History tab due to time zone issues ([@sirlag](https://github.com/sirlag)) ([#402](https://github.com/mihonapp/mihon/pull/402))
  - Fix extra date header introduced by parent PR ([@sirlag](https://github.com/sirlag)) ([#415](https://github.com/mihonapp/mihon/pull/415))
  - Fix build time in about screen displayed in UTC ([@AntsyLich](https://github.com/AntsyLich)) ([`aed53d3`](https://github.com/mihonapp/mihon/commit/aed53d3bdc85ce0e899fbb90b9f9cad0f1b86480))
- App infinitely retries tracker update instead of failing after 3 tries ([@MajorTanya](https://github.com/MajorTanya)) ([#411](https://github.com/mihonapp/mihon/pull/411))
- Crash on Pixel devices (was introduced due to compose update) ([@AntsyLich](https://github.com/AntsyLich)) ([`ab06720`](https://github.com/mihonapp/mihon/commit/ab067209661eceefc04c65f6bdbfcaa8a1264651))
- Crash when opening some heif/heic images ([@az4521](https://github.com/az4521)) ([#466](https://github.com/mihonapp/mihon/pull/466))
- Crash when putting app in background while track date selection dialog is open ([@ivaniskandar](https://github.com/ivaniskandar)) ([`c348fac`](https://github.com/mihonapp/mihon/commit/c348fac78fac479fb123bd617c01c78b9ca851d5))
- Dates for saved images not following the specification (fixes date issue mainly on Samsung devices) ([@MajorTanya](https://github.com/MajorTanya)) ([#552](https://github.com/mihonapp/mihon/pull/552))
- Colors getting distorted when opening CMYK jpeg images ([@wwww-wwww](https://github.com/wwww-wwww)) ([#523](https://github.com/mihonapp/mihon/pull/523))

## [v0.16.4] - 2024-02-27
### Changed
- Don't include custom user agent for MAL (circumvents MAL block) ([@AntsyLich](https://github.com/AntsyLich)) ([`085ad8d`](https://github.com/mihonapp/mihon/commit/085ad8d44637c375a8ed24aba3a6f75f5b0cc9ee))

## [v0.16.3] - 2024-01-30
### Added
- Copy extension debug info when clicking logo or name in the extension details screen ([@MajorTanya](https://github.com/MajorTanya)) ([#271](https://github.com/mihonapp/mihon/pull/271))

### Changed
- Hide display cutoff setting in reader settings sheet if fullscreen is disabled ([@Riztard](https://github.com/Riztard)) ([#241](https://github.com/mihonapp/mihon/pull/241))
- Library update error filename to `mihon_update_errors.txt` from `tachiyomi_update_errors.txt` ([@mjishnu](https://github.com/mjishnu)) ([#253](https://github.com/mihonapp/mihon/pull/253))

### Fixed
- Bottom sheet UI issues on non-tablet devices ([@theolm](https://github.com/theolm)) ([#182](https://github.com/mihonapp/mihon/pull/182))
- Crash when switching screen while a list is scrolling ([@theolm](https://github.com/theolm)) ([#272](https://github.com/mihonapp/mihon/pull/272))
- Newly installed extensions not being recognized by Mihon ([@AwkwardPeak7](https://github.com/AwkwardPeak7)) ([#275](https://github.com/mihonapp/mihon/pull/275))
- Failing to refresh MAL token being inferred as token expiration ([@AntsyLich](https://github.com/AntsyLich)) ([`0f4de03`](https://github.com/mihonapp/mihon/commit/0f4de03d7a77b52490dc9a95e96a308b93b26e4f))

### Other
- Add `detekt` (kotlin code analyzer) to the project ([@theolm](https://github.com/theolm)) ([#216](https://github.com/mihonapp/mihon/pull/216))

## [v0.16.2] - 2024-01-28
### Changed
- Backup now contains scanlator filter of a series ([@jobobby04](https://github.com/jobobby04)) ([#166](https://github.com/mihonapp/mihon/pull/166))
- App icon scaling ([@AntsyLich](https://github.com/AntsyLich)) ([`26815c7`](https://github.com/mihonapp/mihon/commit/26815c7356111394665467c1e81255ac9ee33c1a))
- Tracker OAuth client to Mihon's (fixes login issue for Shikimori tracker) ([@AntsyLich](https://github.com/AntsyLich)) ([`e3f33e2`](https://github.com/mihonapp/mihon/commit/e3f33e24f5e928ac8a85d1f500fd42d4715fc6b5))
- Tracker user agents ([@AntsyLich](https://github.com/AntsyLich), [@kitsumed](https://github.com/kitsumed)) ([`e3f33e2`](https://github.com/mihonapp/mihon/commit/e3f33e24f5e928ac8a85d1f500fd42d4715fc6b5))
- Crash log filename to `mihon_crash_logs.txt` from `tachiyomi_crash_logs.txt` ([@MajorTanya](https://github.com/MajorTanya)) ([#234](https://github.com/mihonapp/mihon/pull/234))
- Don't try to refresh MAL token after refresh token expires ([@AntsyLich](https://github.com/AntsyLich)) ([`32188f9`](https://github.com/mihonapp/mihon/commit/32188f9f65009a18250674ef1bd6e57d351c1fba))

### Fixed
- "Flash screen on page change" making the screen full black ([@AntsyLich](https://github.com/AntsyLich)) ([`38d6ab8`](https://github.com/mihonapp/mihon/commit/38d6ab80ce868707829dbc81de4170afe3c2f2a5))
- Faulty MangaUpdates score in database ([@AntsyLich](https://github.com/AntsyLich)) ([`a024218`](https://github.com/mihonapp/mihon/commit/a024218410953a389b8af4880fa7ae6cc30124a2))
- Updating extension not reflecting correctly ([@AntsyLich](https://github.com/AntsyLich)) ([`cb06898`](https://github.com/mihonapp/mihon/commit/cb068984303f811692531bf6f14902ae118d8ac7))
- Inconsistent button height in "Data and storage" for some languages ([@theolm](https://github.com/theolm)) ([#202](https://github.com/mihonapp/mihon/pull/202))
- Chapter not being marked as read locally when refreshing Enhanced Trackers ([@Secozzi](https://github.com/Secozzi)) ([#219](https://github.com/mihonapp/mihon/pull/219))

### Other
- Make `last_modified_at` field in database be `0` on insert ([@kaiserbh](https://github.com/kaiserbh)) ([#113](https://github.com/mihonapp/mihon/pull/113))
- Remove usage of `.not()` where possible in code ([@AntsyLich](https://github.com/AntsyLich)) ([`3940740`](https://github.com/mihonapp/mihon/commit/39407407f282dbb7fa972b12053c26b3e3bd66d8))
- Use type-safe project accessors ([@theolm](https://github.com/theolm)) ([#194](https://github.com/mihonapp/mihon/pull/194))
- Legacy tracker model properties now has the same type as the domain ones ([@AntsyLich](https://github.com/AntsyLich)) ([#245](https://github.com/mihonapp/mihon/pull/245))

## [v0.16.1] - 2024-01-18
### Changed
- Branding to Mihon (for references we missed) ([@AntsyLich](https://github.com/AntsyLich)) ([`6539406`](https://github.com/mihonapp/mihon/commit/653940613d661eb371aab3b3c3a8181e4e308c43))
- Preview builds are now called Beta builds ([@AntsyLich](https://github.com/AntsyLich)) ([`3c3a1cd`](https://github.com/mihonapp/mihon/commit/3c3a1cd448ab1f653ddd12b2afe0cba38968d1b9))

### Fixed
- App icon not following the [specification](https://developer.android.com/develop/ui/views/launch/icon_design_adaptive) ([@AntsyLich](https://github.com/AntsyLich)) ([`1849715`](https://github.com/mihonapp/mihon/commit/18497154183356bb0d469b27827f9f7d6b7a3130))
- MangaUpdates default score being set to -1.0 ([@AntsyLich](https://github.com/AntsyLich)) ([`99fd273`](https://github.com/mihonapp/mihon/commit/99fd2731f5d9d374700e89fa67d4d5bf611bbafa))

## [v0.16.0] - 2024-01-16
### Changed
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

### iOS Mode pass 2 (beta)
- Swipe between Anime/Manga with rubber-band edges and spring settle; count badges bump on first appearance; category pills stretch on direction change.
- Header title collapse (spring scale + fade) driven by scroll offset; search bar expand/collapse morph; dropdown menus scale from their anchor.
- iOS switch bump on toggle, spring progress fill (history), player controls fade + slide.
- Press feedback now works on Tier 1 devices. All changes stay behind iOS Mode; OFF keeps the baseline behavior.
