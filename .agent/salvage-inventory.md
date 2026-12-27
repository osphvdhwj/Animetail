# Salvage inventory — lost week

Date: 2026-12-27  
Repository: `osphvdhwj/Animetail`  
Target: `master` (inventory parent: `ff06cc0aff1078d9f6e839a354cb6841431ee968`)  
Backup: `master-before-restore-2026-12-27` @ `85860370f877d94df105f39841d30c4cce63a84a`  
Restored fork: `d8a1194a7fd4b1e815f8510fafb7cb87624fcd03`

## 1. Merge boundary and scope

Identified boundary:
- `36c15b3d45d927f8adb764dd09f28dde1e139a47` — `Merge Animetail Preview r10106 integration` (2026-12-22).
- Compare `d8a1194...36c15b3` reports merge-base `d8a1194`.
- Compare `36c15b3...8586037` reports merge-base `36c15b3`, with **1,883 descendant commits** on the backup.

The upstream/Preview integration and its imported second-parent history are excluded from bulk salvage. The descendants are the week-of-work candidate set. The later merge commits identified in that descendant history are:
- `b533c2c43706de978f5f5688c75d4a74f4eee207` — Merge pull request #20 from `ci/verify-master-build`.
- `f8b8ff804faaad9212ee883bc30a493495c00b50` and `8bcd0b654f7a288d64762c93eed84bb9ad2747b4` — Aniyomi Plus detail UI restoration merges.

All inspected commits report author `osphvdhwj`; author identity alone cannot separate manual work from AI-loop work. Classification therefore uses message format, feature/workflow signals, and the touched files. Irregular messages remain marked ambiguous rather than being asserted as manual with certainty.

## 2. Commit classification

**USER MANUAL / FEATURE CANDIDATES**
- `3d9f86b97f39808362b70273e6e9a1a36f6828d9` — `ci: restore arm64-v8a test APK workflow` — explicit workflow candidate; added `.github/workflows/build_test_apk.yml` (78 lines).
- `b4ef958f8b784b47b54d308eb0524f4ee59b7efe` — persistent download queue settings/sorting.
- `eb6cc2d9deb36ff58307eee6709cb75e2b1843f6` — link queue to Downloaded Library.
- `40d02f7643604601c60b16e4dcd022badf3b2e5b` — per-item Manga download pause/resume.
- `3bf043d11c33b60bff3edc764b8e83bf4e9cc27d` — Browse source sort/section policy.
- `1eaaa4b16d7d9d13d60967a3bef12e4c963dd1e9`, `242a703417fa6483e745a2eb27bfa0f81691fa0e` — local-video resume lifecycle/persistence.
- `8b87dcad3d9e199e337c3ad4ec0b419949e86569`, `c063d94941451ae01420271d14d459f9c0ee2866` — hold-for-2× and speed HUD.
- `94d38a332e9f623280ae092f36b07ea6e511a247` — floating navigation preferences.
- `4e487acda6b26dfcad0444f51ad0b4a280ecef65`, `365aab4d37bf9e5d604334ce5f29ca9974ab6c2a`, `b3d40c6a8ffa96329528f1d848a448a7857b53f0` — History collapse/continue row/swipe defaults.
- `254b3a074038df15b726d035d8e0ab85e24e25fe` — Network Stream credential/URI security.
- `e1e11f393ee4704936da52cc9e4f7793c207f8d9` — Anime4K playback integration.
- Irregular/ambiguous commit messages in the 1,883-commit range are candidates for review, not presumed upstream. They need individual approval if their intent is not clear from the feature groups above.

**AI LOOP WORK**
- Commit subjects use the loop's recurring forms: `chore:`, `audit:`, `fix:` / `fix(...):`, `docs:`, `test:`, `refactor:`, `style:`, `perf:`, and `restore:`.
- Representative code-fix clusters include Discover cache persistence/retry (`b13d702f43`, `dd30ec6776`, `bca3a832fb`), Home refresh lifecycle (`c523fc4b70`, `e5d8bbce33`), tracker import/sync serialization (`b7e2bed8fe`, `5ca958f765`, `f787456768`), Discover request-generation/cancellation guards (`34ed03174e`, `72abddd096`, `5352706ff0`), and MPV refresh ownership (`45f296b399`, `d8b8d7318a`).
- The 1,883 commits include many checkpoint, audit, test, and documentation-only commits. These should not be cherry-picked as a block; salvage only the implementation intent that still applies to restored-master files.

**UPSTREAM INHERITED**
- No separate upstream-descendant batch was identified after the boundary. The imported Preview/upstream history is within the excluded `36c15b3` merge and is not a port candidate.

## 3. File-level portability assessment

Recursive tree comparison:
- Boundary tree: 3,796 blobs.
- Restored master: 2,578 blobs.
- Backup: 4,086 blobs.
- Paths changed between boundary and backup: **718**.

| Classification | Count | Rule |
|---|---:|---|
| CLEAN | **51** | Exists on restored master and blob matches boundary |
| CONFLICT | **284** | Exists on restored master but blob differs from boundary |
| N/A / SKIP | **383** | Missing from restored master or week-only new file |

### CLEAN paths (all 51)

- `.gitignore`
- `TRACKER_BACKEND.md`
- `app/src/main/java/eu/kanade/domain/discover/DiscoverPreferences.kt`
- `app/src/main/java/eu/kanade/domain/track/anime/service/DelayedAnimeTrackingUpdateJob.kt`
- `app/src/main/java/eu/kanade/domain/track/anime/store/DelayedAnimeTrackingStore.kt`
- `app/src/main/java/eu/kanade/domain/track/manga/service/DelayedMangaTrackingUpdateJob.kt`
- `app/src/main/java/eu/kanade/domain/track/manga/store/DelayedMangaTrackingStore.kt`
- `app/src/main/java/eu/kanade/domain/ui/model/NavBarStyle.kt`
- `app/src/main/java/eu/kanade/domain/ui/model/StartScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJob.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/discover/cache/DiscoverCacheStore.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadPendingDeleter.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadPendingDeleter.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/track/anilist/dto/ALSearchItem.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/track/kitsu/dto/KitsuListSearch.kt`
- `app/src/main/java/eu/kanade/tachiyomi/extension/anime/installer/RootInstallerAnime.kt`
- `app/src/main/java/eu/kanade/tachiyomi/extension/manga/installer/RootInstallerManga.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/DeepLinkScreenType.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/anime/DeepLinkAnimeActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/deeplink/manga/DeepLinkMangaActivity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeFeedScreenModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequest.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/reader/ReaderNavigationOverlayView.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/stats/StatsTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/stats/profile/ProfileScreenModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/stats/profile/ProfileStatsTab.kt`
- `app/src/main/java/mihon/core/migration/Migration.kt`
- `app/src/main/java/mihon/core/migration/migrations/EnumsMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/ExternalRepoMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MergeSortTypeDirectionMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MigrateRotationViewerValuesMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MigrateSortingModeMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MigrateToTriStateMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MigrateTriStateMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MigrationUtils.kt`
- `app/src/main/java/mihon/core/migration/migrations/MoveChapterPreferencesMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/MovePlayerPreferencesMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/NavigationOptionsMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/RenameEnumMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/ResetSortPreferenceRemovedMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/SubtitleAssEnumMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/VideoOrientationMigration.kt`
- `app/src/main/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigration.kt`
- `app/src/main/shortcuts.xml`
- `app/src/test/java/mihon/core/migration/MigratorTest.kt`
- `data/src/main/sqldelightanime/dataanime/excluded_scanlators.sq`
- `domain/src/main/java/tachiyomi/domain/history/anime/interactor/UpsertAnimeHistory.kt`
- `domain/src/main/java/tachiyomi/domain/history/manga/interactor/UpsertMangaHistory.kt`
- `presentation-widget/src/main/java/tachiyomi/presentation/widget/entries/anime/AnimeWidgetManager.kt`
- `presentation-widget/src/main/java/tachiyomi/presentation/widget/entries/manga/MangaWidgetManager.kt`

### CONFLICT examples

These paths exist on restored master but differ from the boundary; do not apply their backup diffs blindly:
- `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `CHANGELOG.md`
- `app/src/main/java/eu/kanade/domain/track/anime/interactor/TrackEpisode.kt`
- `app/src/main/java/eu/kanade/domain/track/manga/interactor/TrackChapter.kt`
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt`
- `app/src/main/java/eu/kanade/presentation/components/SegmentedPillSwitcher.kt`
- `app/src/main/java/eu/kanade/presentation/entries/anime/AnimeScreen.kt`
- `app/src/main/java/eu/kanade/presentation/entries/manga/MangaScreen.kt`
- `app/src/main/java/eu/kanade/presentation/history/components/HistoryMediaCard.kt`
- `app/src/main/java/eu/kanade/presentation/home/HomeFeedScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/App.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadsTab.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/anime/AnimeDownloadQueueViewModel.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/manga/MangaDownloadQueueViewModel.kt`

### N/A examples

These week-only or missing targets are not direct patch candidates under the current N/A rule:
- `.github/workflows/build_test_apk.yml` (special workflow candidate below)
- `app/src/main/java/eu/kanade/domain/source/service/SourceBrowsePolicy.kt`
- `app/src/main/java/eu/kanade/presentation/history/components/HistoryContinueWatchingRow.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xButton.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadQueueSettingsDialog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/ProviderMiniApps.kt`

## 4. Representative feature groups

| Candidate | Representative commit(s) | File assessment | Why |
|---|---|---|---|
| Download queue settings/sorting + Download Library navigation | `b4ef958f8b784b47b54d308eb0524f4ee59b7efe`, `eb6cc2d9deb36ff58307eee6709cb75e2b1843f6` | 3 CONFLICT, 1 N/A | Existing queue files differ; new settings dialog absent. |
| Per-item download pause/resume | `40d02f7643604601c60b16e4dcd022badf3b2e5b`, `7b1cd7c07c621893b16dc63eb574155f05d5c6db` | CONFLICT | Existing downloader logic differs. |
| Browse source sorting/collapse | `3bf043d11c33b60bff3edc764b8e83bf4e9cc27d` | N/A | New policy file absent. |
| Local video resume | `1eaaa4b16d7d9d13d60967a3bef12e4c963dd1e9`, `242a703417fa6483e745a2eb27bfa0f81691fa0e` | 1 CONFLICT, 1 N/A | PlayerViewModel differs; resume policy absent. |
| Hold-for-2× / speed HUD | `8b87dcad3d9e199e337c3ad4ec0b419949e86569`, `c063d94941451ae01420271d14d459f9c0ee2866` | 1 CONFLICT, 1 N/A | PlayerControls differs; HoldFor2xButton absent. |
| Floating navigation preferences | `94d38a332e9f623280ae092f36b07ea6e511a247` | 1 CLEAN, 5 CONFLICT | NavBarStyle is unchanged; remaining shared UI/settings files differ. |
| History improvements | `4e487acda6b26dfcad0444f51ad0b4a280ecef65`, `365aab4d37bf9e5d604334ce5f29ca9974ab6c2a`, `b3d40c6a8ffa96329528f1d848a448a7857b53f0` | 7 CONFLICT, 1 N/A | Existing history files differ; ContinueWatching row absent. |
| Network Stream security | `254b3a074038df15b726d035d8e0ab85e24e25fe` | N/A | New security helper absent. |
| Tracker catalogue capability | `f27cf560f2e69d05cdf9ba4496876ca304c7e989` | N/A | ProviderMiniApps target absent. |
| Anime4K playback integration | `e1e11f393ee4704936da52cc9e4f7793c207f8d9` | 4 CONFLICT, 2 N/A | Player/settings files differ; shader catalog/manager absent. |
| Aniyomi Plus detail UI restoration | `96ef7485d21bad650a318f3c485cba9ea7300451`, `8bcd0b654f7a288d64762c93eed84bb9ad2747b4` | CONFLICT | Existing detail presentation files need intent-level reapplication. |

## 5. Workflow candidate — separate explicit approval

- Path: `.github/workflows/build_test_apk.yml`
- Commit: `3d9f86b97f39808362b70273e6e9a1a36f6828d9` — `ci: restore arm64-v8a test APK workflow` (78 lines).
- Present on backup, absent on restored master. N/A by the generic file rule, but surfaced as an explicit user-owned candidate per request.
- It will not be created, updated, enabled, or otherwise changed without separate explicit approval. No build was run or triggered.

## 6. Backlog reconciliation — items 92–158

Restored master has **no** `.agent/backlog.md`; the backup backlog is a later artifact and continues beyond item 158. Do not copy it wholesale.

Potentially applicable to restored-fork modules, subject to per-path status:
- Navigation preferences/tab behavior: 92–93, 97, 100–101, 112–113, 138, 150.
- Appearance/blur/theme: 90–91, 96–99, 105–109.
- Notifications/deep links/PendingIntent identity: 120–124, 130–134, 151–157.
- Preference migration/replay safety: 125–129, 135–145, 147–149.
- Player/decoder/Network Stream, History query/retention, Anime4K, Browse sorting, and download pause/resume: 164–180 are later backlog items outside the requested 92–158 window; they are noted as implementation candidates in Section 4, not counted as backlog items in this reconciliation.
- Remaining in-range items 114–117 and 139–145 cover intent producers, migration replay/failure policy, and audit evidence; item 158 is changelog traceability rather than a standalone feature.

Mixed or N/A because some implementations depend on week-only components: SAF fake-provider harness/LocalVideoCopyWorker (94); overlay focus/root components (96, 105–106); custom theme and appearance surfaces (98–99, 107–109); standalone extensions route/ProviderMiniApps (118–119, 138, 150); HistoryContinueWatchingRow; Anime4K shader catalog/manager; DownloadQueueSettingsDialog; NetworkConnectionSecurity; SourceBrowsePolicy; HoldFor2xButton.

Reconciliation policy: keep restored master as the base; carry forward only DONE items whose implementation can be re-established on restored-master files. Drop items that reference imported Preview-only or absent week-only types. Detailed DONE-item reconciliation is deferred until the user approves implementation groups.

## 7. Approval gate

**STOP — USER-DECISION REQUIRED.** This inventory is the only intended change in Phase 1. No application code, tests, workflow files, or backlog content have been ported. The CI workflow requires separate explicit approval.
