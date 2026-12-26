# Autonomous engineering backlog

Branch policy: `master` only. No CI/workflow edits and no APK builds.
Verification note: run the narrowest available tests/static checks; Gradle build execution is unavailable through the GitHub connector, so never report build verification unless run locally.

Status legend: `[ ]` pending, `[x]` completed.

1. [x] Implement History row swipe-to-favorite and swipe-to-remove interactions while retaining accessible alternatives and long-press selection. Files: `app/src/main/java/eu/kanade/presentation/history/components/HistoryMediaCard.kt`, Anime/Manga history item composables and screens. Verify: focused Compose tests or existing UI tests; inspect both Anime and Manga call sites and accessibility semantics.
2. [x] Add reliable Undo for single History deletion, restoring the exact prior history state without duplicate rows; additionally fix per-series delete undo to snapshot all database rows beyond the visible page and preserve Manga read duration. Files: Anime/Manga History ViewModels, screens, history interactors/repositories. Verify: unit tests for delete/undo ordering and re-fetch state.
3. [x] Complete bulk History selection actions and undo-safe bulk removal; ensure Back exits selection. Existing Anime/Manga screens already expose Select all, Favorite, Mark watched/read, Delete, and Done; BackHandler exits selection, and bulk removal emits a four-second Undo event. Verified by inspecting both ViewModels and tab event collectors. Files: Anime/Manga History screens and ViewModels. Verify: ViewModel tests for selected IDs, bulk state restoration, and selection clearing.
4. [x] Add a compact continue-watching/reading row for up to five recent in-progress Anime and Manga entries; deduplicate by series, order by actual activity timestamp, show Anime progress, and resume on tap. Files: Anime/Manga History screen content and shared History components. Verify: UI tests for empty, 3–5 entries, completed exclusion, and resume callback.
5. [x] Audit and complete session-only History search plus in-progress/completed quick filters. Existing shared HistoryTimeFilter exposes IN_PROGRESS/COMPLETED, search is rememberSaveable session state, filters title/episode/chapter/source, and empty results render No results found; Hide completed is preference-backed. Files: Anime/Manga History screen content and filter state. Verify: tests for title/episode/source matching and empty-result behavior.
6. [ ] Implement persisted Day/Week/Month grouping and Relative/Absolute date formatting without changing the default Day/Relative behavior. Files: Anime/Manga History state, ViewModels, grouping/date components and preference storage. Verify: grouping boundary tests (week/month/year) and preference round-trip tests.
7. [ ] Preserve independent History scroll positions and sticky-date context across tab switches. Files: Anime/Manga History tabs/screens and navigation state. Verify: Compose state-restoration tests for both tabs.
8. [ ] Add persistent collapsible History date sections with item counts. Files: Anime/Manga History screen content and date-header components. Verify: state persistence, count accuracy, and expand/collapse UI tests.
9. [ ] Audit History time-spent summaries and weekly/monthly statistics for duration correctness and missing-data handling. Files: Anime/Manga History ViewModels, stats models/interactors and UI. Verify: unit tests for missing/zero durations, date boundaries, and estimated-vs-exact labels.
10. [ ] Implement opt-in, disabled-by-default History auto-cleanup with explicit confirmation and safe date cutoffs. Files: Anime/Manga History preferences, ViewModels, cleanup interactors and settings UI. Verify: cutoff tests, disabled-default test, and restart persistence.
11. [ ] Harden JSON/CSV History export through SAF, including schema/version and safe output-stream error handling. Files: Anime/Manga History screens and export serializers. Verify: serializer tests, escaping/Unicode cases, and SAF cancellation/error paths.
12. [ ] Eliminate Anime/Manga source-folder rename races with active download filesystem operations without serializing unrelated downloads. Files: Anime/Manga DownloadManager, Downloader, locks and provider paths. Verify: coroutine concurrency tests for download-vs-rename and distinct-source parallelism.
13. [ ] Audit download-cache reads/mutations for consistent synchronization, not only disk snapshot writes. Files: Anime/Manga DownloadCache and all cache call sites. Verify: concurrent mutation/read tests and lock-order review.
14. [ ] Add targeted regression tests for pending-delete retry behavior and partial filesystem deletion failures. Files: Anime/Manga pending deleters and download managers. Verify: fake filesystem/provider tests for retry, missing source, and partial deletion.
15. [ ] Audit repository TODO/FIXME/HACK markers and recently changed download/player/history paths for concrete error-handling defects. Files: files identified by the source audit; record exact paths before editing. Verify: each finding gets a focused test or a reproducible static check; skip stale/non-actionable comments with rationale.

## Audit notes
- Current branch at setup: `master`; it is the only branch.
- Existing open issues include History redesign (#14) and CI maintenance requests. CI workflow changes are explicitly out of scope and will not be made.
- No GitHub Actions workflow files were present in the current repository tree at setup.
- The repository's existing Unreleased changelog already records several download lifecycle/cache fixes.
- GitHub connector can inspect and commit source changes, but it does not run Gradle; compilation/tests remain unverified unless an execution environment becomes available.
