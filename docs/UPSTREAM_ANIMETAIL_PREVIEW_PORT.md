# Animetail Preview Upstream Feature Port

Reference: [Animetail-preview nightly releases](https://github.com/Animetailapp/Animetail-preview/releases)
Source of truth: [Animetailapp/Animetail](https://github.com/Animetailapp/Animetail)
Audited upstream revision: `7bee7f162eb3d0fce4f008c7626e44d36d1337d4` (2026-12-19; nightly r10106).
Target baseline: `134aa0652da91a0df131a6ebdf4230939ad01485` (Aniyomi Plus Tracker branch at audit time).

## Porting rules

- This is a feature-port plan, not permission to replace the fork wholesale with upstream.
- Audit each capability against the current Aniyomi Plus implementation before coding: matching file paths do not prove matching behavior, and different file hashes do not prove a feature is absent.
- Preserve the fork's local-first architecture, Kotlin/Rust boundaries, package/application identity, and existing data migrations.
- All UI must use the existing Animetail design language and shared `:presentation-core` / `DS` tokens. Do not import a second design system or copy upstream UI blindly.
- Keep the current Tracker redesign on its own PR. Port upstream features on this branch and open a separate PR after checks.
- Port behavior with focused tests. Do not add placeholder controls for backend capabilities that do not exist.
- Do not import the preview repository's release-signing secrets, Discord webhook notifications, or CI credentials. Those are distribution infrastructure, not app features. No Discord app integration is wanted.

## Feature batches

Status legend: `[ ]` not yet audited/ported; `[~]` audited or partially implemented; `[x]` ported and verified.

### A. Downloads Library (upstream PR #656)
- [ ] Dedicated Anime and Manga Downloads Library reachable from More and Browse, including when no sources are installed.
- [~] Local Anime/Manga downloaded-media adapters backed by the fork's existing download caches and repositories; exclude titles assigned to hidden categories using the existing hidden-category flag. UI catalogue, navigation and empty/error states remain pending.
- [ ] Downloaded-title catalogue with search, filtering, sorting (title/recent/size/count), media tabs and empty/error states.
- [ ] Downloaded-title detail pages with episode/chapter lists, artwork, metadata, file information and item actions.
- [ ] Batch select, play, cast and delete actions with correct episode ordering and safe confirmation behavior.
- [~] Storage usage breakdown, large-download reporting and downloaded file/media metadata inspection (basic file-size indexing and video metadata fallback are ported; catalog integration, thumbnails and UI remain pending).
- [ ] Downloads mini cast player and tap-to-cast behavior where supported.
- [ ] Rotation/tablet behavior and minimum card sizing.
- [~] Pure domain decisions and tests for filtering, sorting, playback order, storage accounting, hidden-category visibility, media metadata and grid sizing (ported; CI verification pending).

### B. Casting and device playback
- [ ] DLNA device discovery, connection, playback, controls and auto-advance (PR #661).
- [ ] Direct Cast queue ordering, reconnect handling, background LAN proxy stability and session recovery (PRs #660, #670, #672).
- [ ] Google Cast connecting/loading states, replay of completed episodes, queue persistence and reliable disconnect cleanup (PRs #650, #662, #673).
- [ ] Redesigned Cast player, queue, failed-episode retries and multi-title episode queues (PRs #616, #617, #648, #674, #675, #676).
- [ ] Cast from Library selection and Continue action; preserve selection until dispatch actually succeeds (PR #648).
- [ ] Cast action in Anime Updates selection toolbar (PR #678).
- [ ] Optional setting to always play new episodes on the cast device (PR #674).
- [ ] Receiver duration reporting, playback-speed reset for new episodes and robust HLS/audio handling (PRs #625, #638, #676).
- [ ] Correct suffix/oversized byte ranges and Content-Length/HEAD responses from the local media server (PRs #671, #677).

### C. Library management and update experience
- [ ] Unified progress banner for library update, sync, backup and restore, deduplicating overlapping jobs (PR #651, #663).
- [ ] Per-entry library update error screen and actionable failure details (PR #652).
- [ ] Explain library update actions; show skipped entries and reasons (PR #642).
- [ ] Manual update option to ignore predicted release-period restrictions; scheduled updates retain normal restrictions (PR #662).
- [ ] Optional notifications summarizing skipped entries (PR #662).
- [ ] Update one category or all categories; check every entry now; random entry action and contextual summaries (PR #662).
- [ ] Keep update progress and download indicators accurate after reindexing and overlapping work (PRs #636, #658).
- [ ] Smart update prediction anchored on the newest release when last-update metadata is missing (PR #668).
- [ ] Use tracker next-episode airing time for smart updates (PR #669).
- [ ] Show upcoming entries on their actual release days and keep airing metadata out of anime backups (PRs #680, #681).
- [ ] Wait for extensions before updating the Anime Library (PR #653).
- [ ] Custom update intervals advance from each check, including checks with no changes (PR #641, #667).

### D. Download engine and queue reliability
- [ ] Parallel downloads across sources with bounded range/read-ahead behavior (PR #606).
- [ ] Download relay, local-server lifetime and extension-local-server playback/download compatibility (PRs #600, #601, #627, #630).
- [ ] Retry failed downloads with fresh links from the same server; do not request new links after a 509 quota response (PRs #628, #629).
- [ ] Reorder download queues without restarting unrelated downloads (PR #632).
- [ ] Avoid notification races during parallel downloads (PR #640).
- [ ] Correct multi-file torrent playback and HLS segments disguised as other file types; proxy separate HLS audio tracks (PRs #618, #625).
- [ ] Keep manga downloads alive while the reader reorders the queue (PR #622).
- [ ] Correct download ordering by episode/chapter number with source order as fallback (PR #679).
- [ ] FFmpeg 9.1 player/download integration and failure classification, subject to current dependency and ABI compatibility (PRs #614, #633).

### E. Reader and player refinements
- [x] Setting to hide the Reader auto-scroll bar (PR #623); hiding the control also pauses auto-scroll so it cannot remain running without a visible stop control.
- [ ] Hide Reader menu when tapping to turn a page (PR #624).
- [ ] Restore Webtoon zoom to page width after pinching near the page width (PR #637).
- [ ] Keep player orientation correct on tablets and avoid unnecessary activity recreation (PRs #619, #656).
- [ ] Preserve selected subtitles/audio per source and order hosters by exact name, audio and quality (PRs #602, #604).
- [ ] Handle source-local server video playback and HLS/audio synchronization edge cases (PRs #601, #612, #625).
- [ ] Keep custom player buttons and Lua seek progress correct (PR #659).
- [ ] Close empty quality sheets correctly and resume playback from a finished quality-sheet download (PRs #605, #613).

### F. Tracker and sync
- [x] Update tracker progress once when an episode is completed (PR #634): gate the watched-threshold transition per loaded episode so repeated player ticks do not repeatedly call remote trackers; loading another episode re-arms completion..
- [ ] Preserve Simkl watched dates and migrate Simkl to OAuth 2.0 + PKCE (PR #595).
- [ ] Comick OAuth client and anime tracking, only if the current tracker adapter architecture can support it safely (PR #596).
- [ ] Kitsu anime tracking and simple-rating compatibility fixes (PRs #610, #611).
- [x] Identify devices in SyncYomi requests (PR #664): send stable device ID, device name, app name (Aniyomi Plus) and app version on both pull and push requests..
- [x] Do not sync on app launch when only resume-triggered sync is enabled (PR #666); app-start runs on the first process foreground and app-resume only on later foregrounds..

### G. Stability and data integrity
- [ ] Avoid duplicate library progress reporting when backups and syncs overlap (PR #663).
- [ ] Keep Direct Cast batches in submitted order and ignore receiver statuses older than the joined session (PRs #670, #675).
- [ ] Keep Google Cast queues through transient session drops (PR #672).
- [ ] Do not persist transient airing time in Anime backup payloads (PR #681).
- [ ] Keep source and download operations alive only while consumers still need them (PR #627).
- [ ] Prevent stale hosters from a previous episode appearing in the current episode (PR #620).
- [ ] Preserve metadata/cache subscriptions correctly and propagate cancellation in the Downloads Library (PR #656).

## Audit notes

- The preview repository itself is a nightly release mirror. Its README identifies `Animetailapp/Animetail` as the source code repository.
- At the audited revisions, none of the latest 70 upstream commit SHAs appeared in the first 100 commits of the fork's master history. This is a commit-history comparison, not proof that every behavior is absent from the fork.
- A recursive tree comparison found substantial divergence (910 upstream-only paths and 1,898 shared paths with different blob hashes). Therefore, wholesale merge/cherry-pick is unsafe; each batch needs code-level adaptation.
- First port batch: corrected launch-versus-resume sync timing from upstream PR #666 and fixed the fork's Anime seen/open trigger setters, which previously persisted the Manga chapter trigger values. Added lifecycle parity tests.
- Second port batch: added SyncYomi device-identification headers from upstream PR #664. Uses the app's existing persistent device ID and the installed Aniyomi Plus version.
- Third port batch: added the one-shot episode completion guard from upstream PR #634, including tests for repeated ticks, same-episode reloads and switching between episodes.
- Fourth port batch: added the Reader auto-scroll bar visibility setting from upstream PR #623, including the settings toggle and lifecycle-aware stopping of auto-scroll when the bar is hidden.
- The current target has substantial fork-specific work (including History, Local Video, Rust and Tracker). Preserve it.
- Downloads Library foundation batch: added the upstream domain rules, typed catalog/title/file/state models and focused unit tests for media formatting, playback order, storage usage, hidden-category visibility, downloaded-item filters and largest-download selection.
- Downloads Library file-inspection batch: added downloaded-file size/name indexing, temporary-folder exclusion, video/chapter file metadata, MediaExtractor/MediaMetadataRetriever video metadata and Matroska track fallback, with focused tests. These helpers are not yet wired into the catalog adapters or screens.
- Downloads Library adapter batch: added a shared DownloadedMedia contract, Anime/Manga adapters backed by the existing local download caches and repositories, cache-index waiting, and SQLDelight queries that exclude titles assigned to hidden categories. This deliberately maps upstream secret-category filtering to the fork's existing hidden-category flag; no new category schema or setting is introduced.
- Current next batch: wire the adapters into a dedicated Downloads Library ViewModel and entry points, then build the catalogue/detail screens and batch actions using the shared Animetail design system. Casting remains a separate integration batch.
