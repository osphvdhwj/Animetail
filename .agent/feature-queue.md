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
- Reference: presentation/anime/details/; presentation/manga/details/
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 3. Video / Matroska metadata support
- Reference: DownloadedVideoMetadata.kt; MatroskaMetadata.kt
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 4. History collapsed groups + continue-watching row
- Reference: History screens, viewmodels, preferences
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 5. Local video resume
- Reference: PlayerViewModel and player persistence
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 6. Per-item Manga pause/resume
- Reference: MangaDownloader gating and UI toggles
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 7. Download queue sorting
- Reference: DownloadsTab, queue ViewModels, sort enum
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 8. SyncYomi device identification / sync lifecycle
- Reference: SyncYomiSyncService
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 9. Anime4K shader catalog integration
- Reference: Anime4K shaders and decoder integration
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 10. Downloads Library foundation
- Reference: ui/download/library, data, model, domain
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.

## 11. Tracker redesign
- Reference: Tracker workspaces: Home, Library, Discover, Profile
- STATUS: PENDING
- COMMIT: —
- NOTES: Not started.
