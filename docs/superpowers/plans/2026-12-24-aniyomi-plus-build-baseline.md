# Aniyomi Plus Build Baseline Repair Plan

> **Superseded policy (2026-12-26):** The maintainer requires a single `master` branch, no GitHub Actions/CI workflows, and no APK builds during routine code work. The release-build goal and workflow/APK verification steps below are inactive unless the maintainer explicitly requests an APK. Continue source-level compatibility work with focused tests and compile-only Gradle tasks; never add CI automation.

> **For agentic workers:** Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** Restore a compiling Aniyomi Plus arm64-v8a standard release build without removing existing app features.

**Architecture:** Keep the fork's existing Navigation3, Metro DI, player, tracker, and backup architecture. Repair compile failures at their source by matching current declarations and implementations; do not silence errors by disabling functionality. Validate each coherent batch with focused unit tests and compile-only Gradle tasks; do not assemble an APK unless explicitly requested.

**Tech Stack:** Kotlin, Jetpack Compose, AndroidX Navigation3, Metro DI, Gradle, Rust Android target.

**Spec:** AGENTS.md, docs/architecture/OVERVIEW.md, docs/development/AI_WORKFLOW.md, docs/development/FEATURES.md.

## Global Constraints

- Preserve existing user-facing features; do not remove functionality to silence compiler errors.
- Keep the standard application identity and com.harry.aniyomiplus package.
- [Superseded] APK production is outside routine code work and requires an explicit maintainer request.
- Do not enable image decoder, WebGPU, Media3, or ProGuard narrowing.
- [Superseded] Do not gate code work on an APK artifact or automated workflow.
- Do not use TinyFish.

## Review Focus

- Tracker APIs and DTOs: preserve login, search, library sync, and progress updates while matching current API signatures.
- Local/network video playback: preserve playlist ordering, next/previous behavior, subtitles, and headers.
- Library and download state: preserve selection, secret-category lock state, sorting, filtering, and queue behavior.
- Navigation and settings: preserve every route and action while migrating away from obsolete Voyager APIs.
- Backup/restore: preserve Anime and Manga backup metadata, including custom fields.

---

### Task 1: Build and navigation baseline

**Files:** BrowseTab, Anime/Manga SourcesTab, SettingsMainScreen, ProfileStatsTab, LocalVideoScreen, PlayerSettingsLocalMediaScreen, MoreTab.

- [x] Remove stale static BrowseTab callbacks and route extension-tab actions through the parent pager.
- [x] Migrate local-video and profile routes away from Voyager to Navigation3.
- [x] Keep conditional library sync actions nullable and hidden when unavailable.
- [Inactive] Do not run a release workflow; use compile-only Gradle checks when available.

### Task 2: Library and download compatibility

**Files:** MangaLibraryViewModel, AnimeLibraryViewModel, Anime/MangaViewModel, Anime/MangaDownloadCache, SyncYomiSyncService, episode helper files.

- [x] Remove duplicate declarations and restore persisted secret-category backing state.
- [x] Match download-directory return types and remove duplicate index methods.
- [x] Align next-unread/next-unseen helpers with current download-manager contracts.
- [ ] Add or verify regression coverage for filtered watch order and secret-library relocking.

### Task 3: Player and media compatibility

**Files:** PlayerActivity, PlayerViewModel, NetworkStreamRequest, PlayerPreferences, CastMediaBuilder, CastMiniController, player controls and settings screens.

- [x] Route local file playback through the network-stream player path, including playlist navigation.
- [ ] Reconcile player preference types, Cast APIs, and control imports without disabling player features.
- [ ] Verify local playlist next/previous, normal network stream playback, and standard anime playback.

### Task 4: Extensions, trackers, and backup

**Files:** Anime/Manga ExtensionsViewModel and store services; AniList, Kitsu, Simkl, Shikimori, Bangumi, Hikka trackers; backup creator/restorer.

- [x] Align extension search with current loaded/available/not-loaded model variants.
- [ ] Reconcile tracker DTOs and API method signatures against current declarations.
- [ ] Preserve backup/restore coverage for Anime and Manga metadata.

### Task 5: Compose/UI and final verification

**Files:** Remaining failing Compose components, settings widgets, history screens, migration screens, and category ViewModels.

- [ ] Fix missing imports, obsolete Compose APIs, nullable callback contracts, and non-exhaustive state handling.
- [Inactive] Do not run a release/APK build under the current maintainer policy.
- [Inactive] No uploaded APK artifact is expected under the current maintainer policy.
- [ ] Request a fresh code review and leave PR #21 open until approval.
