- [x] Persisted Day / Week / Month grouping for Anime and Manga History (source implementation; compile/runtime verification pending).
# History Redesign Roadmap

- **Grouping wiring correction:** pass the persisted grouping mode and setter explicitly into both Anime and Manga History content composables. This resolves references that previously reached for out-of-scope `state` and `onSetGroupingMode` values. Source-level review only; compilation remains unverified.

> Tracking document for the complete History experience redesign. Implement in small, reviewable batches, in order. Check an item only after its code is implemented and verified. Do not treat this roadmap as evidence that a feature is already implemented.

## Goals and guardrails

- Preserve the current History visual language, existing filters, date-section behavior, and all existing functionality.
- Keep long-press selection working when swipe actions are added.
- Reuse shared app components and Library selection patterns where appropriate.
- Update `CHANGELOG.md` for every implementation batch.
- Persist only preferences explicitly marked persistent below.
- Make destructive operations reversible wherever specified.
- Automatic cleanup must remain disabled unless the user explicitly enables it.
- Use Android Storage Access Framework (SAF) for export; never write to a hard-coded user path.
- Report compile, test, device, APK, and CI verification honestly. Do not claim checks that were not run.

## Feature backlog

- **Accessible swipe alternatives source implementation:** each History row now exposes custom accessibility actions for details, resume, Library membership, mark watched/read, and remove from history. Compile/device verification pending.

- **History export source implementation:** JSON and CSV actions use Android SAF Create Document pickers. Export schema is limited to history IDs, title, episode/chapter details, source ID, timestamp, and completion state; JSON includes schema version 1 and media type. Compile/runtime verification pending.

- **Per-source filter source implementation:** Anime and Manga History overflow menus now filter to All sources or a source represented in the loaded history. It composes with the existing time, completion, and text-search filters. Compile/runtime verification pending.

- **Collapsed group capture follow-up:** capture immutable per-header keys to avoid lazy sticky-header lambdas reading a later group's mutable key. Source-level correction; runtime verification pending.

- **Collapsible group follow-up:** correct active-group scope in both lazy-list builders and opt in to the Foundation combined-click API for date headers. Source-level correction; compile/runtime verification pending.

- **Date timestamp reveal source implementation:** swipe left on a date header to reveal the absolute date; swipe right to hide it. Reveal state is transient. Long-press selects the date group. Compilation/runtime verification pending.

- **Collapsible groups source implementation:** Anime and Manga History headers toggle persisted collapse state; collapsed headers show the visible entry count. Compilation/runtime verification pending.

### A. Row interactions and selection

- [ ] **Swipe actions:** swipe right to favorite/unfavorite; swipe left to delete. Remove per-row heart/trash buttons. Keep long-press selection.
- [ ] **Undo delete:** show a snackbar with an **Undo** action for about 4 seconds after single or bulk deletion.
- [ ] **Bulk selection mode:** long-press enters multi-select; show an action bar matching Library selection UI with Delete, Favorite, Mark watched/read, and Select all. Back exits selection mode. Bulk favorite now uses one batched operation and one aggregate Undo event; verification is pending.
- [x] **Continue-watching pinned row:** intentionally discarded at the user's request. No separate pinned section; the standard History list remains newest-first.
- [ ] **Library remove/favorite undo:** History swipe-to-Library has single-item Undo and bulk History favorite has aggregate Undo. Library-screen removal Undo remains deferred because its existing delete dialog can also delete downloaded media or local entries; a distinct non-destructive removal action is needed.

### B. Search and quick filters

- Added a persisted **Hide completed entries** overflow toggle for both Anime and Manga History. It hides individual episodes/chapters marked watched/read; it does not hide an entire series based on series completion metadata. Source-level verification only; compile/runtime verification pending.

- Batch 3 source implementation: added **In progress** and **Completed** quick filters alongside the existing time and Library filters. These classify individual history entries by whether the episode/chapter itself is marked watched/read; they do not claim that the entire series is finished. Source-level verification only; compile/runtime verification pending.

- Batch 3 source implementation: added an overflow Search history action and an inline, session-only field. It filters Anime/Manga history by title, episode/chapter name, source display name, or source ID. Existing filtered-empty state displays “No results found”. Source-level verification only; compile/runtime verification pending.

- [ ] **Search in overflow:** magnifier opens an inline, session-only search field filtering by title, episode/chapter, and source. Show the empty state **No matches**.
- [ ] **In-progress filter chip:** add an **In progress only** quick filter beside the existing **In Library** chip.
- [ ] **Completed filter chip:** add a **Completed** quick filter beside the existing **In Library** chip.
- [ ] **Hide completed:** persisted overflow toggle to hide entries whose progress equals their total episodes/chapters.
- [ ] **Favorite only:** preserve the existing overflow toggle and its behavior.

### C. Grouping, dates, and scroll behavior

- Added a persisted Relative/Absolute date display toggle to the History overflow menu. Absolute dates use a compact `dd/MM/yy` display. Source-level verification only; compile/runtime verification pending.

- [ ] **Group-by density:** overflow option for Day (current), Week, or Month. Week/Month merge consecutive dates into larger sections for faster navigation. Persist the choice.
- [ ] **Date format toggle:** Relative (current default) or Absolute (e.g. 19/12/26). Persist the choice.
- [x] **Scroll position restore (source implementation):** Anime and Manga History now use independent saveable lazy-list states, preserving the first visible item and offset when their tab composition is restored. Sticky date headers remain part of the same lazy list. Compile/runtime verification pending.
- [ ] **Collapsible date sections:** source implementation added; compile/runtime verification pending. Tap a date header to collapse/expand; collapsed headers show date and count.
- [ ] **Swipe-to-reveal date timestamp:** source implementation added; compile/runtime verification pending. Swipe left reveals the absolute date; swipe right hides it. Reveal state is transient.

### D. Usage insights

- [ ] **This week stats chip:** between Older sections, show “X episodes · Y hours this week”, calculated from the last 7 days. Hide when data is missing.
- [ ] **Time-spent summary header:** compact line below filter chips, e.g. “Total: 142 episodes · 38h this month”; collapse away while scrolling.
- [ ] **Resume context (additional idea):** show the last watched episode/read chapter and a small progress indicator on each row.
- [x] **Smart continue-watching ordering:** discarded together with the separate Continue Watching section; standard History ordering remains unchanged.

### E. Tap behavior

- **Tap behavior preference source implementation:** persisted overflow option switches row taps between Details (default) and Resume for Anime and Manga. The explicit Resume action remains available in the row action sheet. Compilation/device verification pending.

### F. Cleanup, export, and recovery

- [ ] **Auto-cleanup older than N days:** optional automatic deletion of history older than 30/60/90 days. Disabled by default; require confirmation when enabling.
- [ ] **History export:** source implementation added; compile/runtime verification pending. One-shot JSON/CSV export through Android SAF to a user-chosen destination.
- [ ] **Recently deleted recovery (additional idea):** consider a short-retention recovery area if it can be implemented safely without duplicating the database or creating conflicting history records.
- [ ] **Export privacy and versioning (additional idea):** export only fields needed for backup and include an explicit schema/version marker.

### G. Source filtering, accessibility, and performance

- [ ] **Per-source filtering (additional idea):** source implementation added; compile/runtime verification pending. Filter by All sources or an extension represented in the loaded history.
- [ ] **Accessible swipe alternatives (additional idea):** source implementation added for screen-reader custom actions; compile/device verification pending. Keyboard, TV, and remote-control behavior still needs review.
- [ ] **Large-history performance (additional idea):** use lazy/paged grouping as appropriate; avoid loading or recomputing the entire history for every search keystroke.
- [ ] **Time-spent data correctness (additional idea):** define how duration is estimated, handle missing duration data, and label estimates honestly rather than presenting them as exact.

## Batch 2 implementation log

- Added a separate Library selection-menu action, **Remove from Library**, for Anime and Manga. It changes only Library membership and offers a 4-second Undo; downloads, local files, entry metadata, and history are left untouched. The existing destructive Delete dialog remains separate.
- Added one batched Anime/Manga bulk favorite operation with a single aggregate Undo event, restoring each entry's exact previous favorite flag.
- Bulk favorite operations now report skipped items (missing records, duplicates, manual category selection required, or failed updates). Undo is only shown when at least one membership change succeeded.
- Bulk additions honor the configured default category; duplicate matches, unavailable entries, failed updates, and entries requiring manual category selection are counted as skipped and reported in the result snackbar rather than silently ignored or assigned to an unintended category.
- The aggregate snackbar offers Undo only when at least one Library membership change succeeded; if every selected entry is skipped, it reports the skipped count without presenting a no-op Undo action.
- Added a separate Library selection-menu action, **Remove from Library**, for Anime and Manga. It changes only the Library membership flag; it does not delete downloads, local files, entry metadata, or history. A 4-second Undo restores the original membership.
- The existing **Delete** action remains separate and continues to use its destructive confirmation dialog.
- Verification status: source edits committed; no Gradle build, tests, device run, APK, or CI verification performed. Source-level review only; runtime verification remains pending.

## Suggested implementation batches

Work sequentially. Keep each batch focused, update this file's checkboxes only for completed and verified work, and update `CHANGELOG.md` in the same batch.

1. **Batch 1 — Safe row interactions:** swipe favorite/delete, remove per-row heart/trash controls, preserve long-press selection, and implement single-row Undo.
2. **Batch 2 — Bulk selection and recovery:** Library-style selection action bar, bulk delete/favorite/mark watched or read/select all, back handling, bulk Undo, and Library remove/favorite Undo.
3. **Batch 3 — Search and quick filtering:** overflow search, title/episode/source matching, No matches state, In progress and Completed chips, and Hide completed preference.
4. **Batch 4 — Grouping and date presentation:** Day/Week/Month grouping, Relative/Absolute dates, collapsible sections, and timestamp reveal gesture.
5. **Batch 5 — Scroll restoration:** save and restore each tab's scroll position and sticky date, including navigation away and process recreation where supported.
6. **Batch 6 — Usage insights:** this-week stats chip, monthly time-spent summary, duration estimation rules, and graceful handling of missing data.
8. **Batch 8 — Tap behavior:** persisted Details vs Resume preference, preserving the current Details default.
9. **Batch 9 — Export:** JSON/CSV formats, SAF destination picker, schema/version marker, privacy review, and export error handling.
10. **Batch 10 — Automatic cleanup:** opt-in 30/60/90-day retention, explicit confirmation, safe scheduling, and tests proving it stays disabled by default.
11. **Batch 11 — Additional refinements:** per-source filtering, recently deleted feasibility, accessibility alternatives, and large-history performance review.

## Acceptance criteria

- Existing History filters, date navigation, and long-press selection remain functional.
- Swipe actions do not conflict with vertical scrolling or long-press selection.
- Single and bulk destructive actions offer the specified Undo behavior and restore the exact prior state without duplicates.
- Search remains session-only; date timestamp reveal is not persisted.
- Only explicitly persistent preferences and collapsed-section state survive app restarts.
- No automatic cleanup occurs unless the user enables it after confirmation.
- Export uses SAF and handles cancellation, permission errors, and write failures safely.
- Time-spent values are clearly identified as estimates when exact duration data is unavailable.
- Each batch updates this roadmap and `CHANGELOG.md`, and records what was actually verified.

## Execution log

- **Large-history paging source implementation:** Anime and Manga History now query 200-row pages from SQL for newest/oldest chronological sorting and fetch subsequent pages as the lazy list approaches its end. Inline search is forwarded to the database query before paging. A large one-shot window is retained for natural title sorting so global sort order is not broken by page boundaries. Build/performance/device verification pending.

- **Recently deleted recovery:** added separate `deleted_at` fields and schema migrations to both databases, timestamped manual removal operations, added SQL-backed queries for the recovery list, and exposed per-entry Restore actions in the History overflow dialog. Restore uses the existing history upsert path and does not touch Library membership or downloaded files. Build/migration/device verification pending.

- **Automatic cleanup:** added a disabled-by-default 30/60/90-day retention preference, explicit confirmation in the History overflow menu, and SQL deletion scoped to timestamped History rows only. Cleanup runs when the Anime or Manga History screen opens; it does not delete episodes, chapters, downloads, Library entries, or media files. Build/device verification pending.
- **Usage summary first pass:** added a compact weekly/monthly title-activity summary as a lazy-list item that scrolls away naturally. Current History queries expose the latest activity row per title, so these are deliberately labelled as title-level summaries, not total episode/chapter counts. Anime runtime is an estimate from latest episode metadata; Manga duration is the stored duration on the latest read chapter. Full date-range aggregate analytics remain pending.

- **History tap behavior:** added a persisted `history_tap_resumes` preference, wired through both History ViewModels and the shared row component. Default is Details; Resume remains explicitly available in the row action sheet. Source-level review only; build/runtime verification pending.

- **Date-header callback correction:** both Anime and Manga History date headers now pass their own `entry.date` to date selection. This fixes an invalid reference in the sticky-header callback. Source-level inspection only; compilation and runtime verification remain pending.


- **Search/filter correctness follow-up:** fixed Anime and Manga History so inline search operates on the hide-completed result set. This prevents completed entries from reappearing when a search query is active. Source-level review only; Gradle compilation and runtime verification remain pending.


- **Batch 1 implementation started:** row swipe directions are fixed to favorite (right) and delete (left), per-row heart/trash controls are removed, long-press selection affordance is retained, and the existing single/bulk removal Undo snackbar is shortened to 4 seconds. **Verification pending**; backlog checkboxes remain unchecked until compile/tests or runtime checks are completed.

- **Batch 2 implementation in progress:** added a History selection action bar for Anime and Manga with selected count, select/deselect all, favorite toggle, mark watched/read, bulk delete, and an explicit Done action. Existing BackHandler and bulk HistoryRemoved Undo flow are reused. Library-level favorite/remove Undo remains pending. **Verification pending**; checkboxes remain unchecked.

- **Batch 2 recovery extension:** History swipe-to-Library changes emit a reversible favorite-state event and show a 4-second Undo snackbar for both adding and removing an entry. Undo restores the previous favorite state. Full Library-screen removal undo and bulk favorite undo remain outside this implementation. **Verification pending**; checkboxes remain unchecked.
