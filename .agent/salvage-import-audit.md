# Salvage import audit — round 2

Backup: `85860370f877d94df105f39841d30c4cce63a84a`  
Restored master at audit: `f181ecb4dac42c27bd908951840c449deadc3c5c`  
Week boundary: `36c15b3d45d927f8adb764dd09f28dde1e139a47`

Scope: all 136 non-`.agent/` files created after the week boundary. The 163 `.agent/` files are excluded by the recorded decision. Kotlin classification checks explicit project imports plus same-package references to candidate/upstream-only declarations; generated Moko `MR` and library extension imports are not treated as source files. This is a source-tree import audit only; no build was run.

| file | classification | missing imports (if any) |
|---|---|---|
| `app/src/androidTest/AndroidManifest.xml` | BROKEN-IMP | FakeSafDocumentsProvider (provider class absent on master) |
| `app/src/androidTest/java/eu/kanade/presentation/browse/BrowseSourcesScreensTest.kt` | BROKEN-IMP | AnimeSourceUiModel; MangaSourceUiModel |
| `app/src/androidTest/java/eu/kanade/presentation/browse/components/BrowseSourcesControlsTest.kt` | BROKEN-IMP | BrowseSourcesControls (upstream-only) |
| `app/src/androidTest/java/eu/kanade/tachiyomi/data/backup/create/BackupOutputWriterSafIntegrationTest.kt` | BROKEN-IMP | StringPreferenceValue; FakeSafDocumentsProvider |
| `app/src/androidTest/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStoreAtomicFileTest.kt` | SELF-CONTAINED | — |
| `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/FakeSafDocumentsProvider.kt` | SELF-CONTAINED | — |
| `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/InWindowOverlayFocusTest.kt` | BROKEN-IMP | AppDropdownMenuItem; InWindowOverlay; InWindowOverlayRoot |
| `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/LocalVideoCopyWorkerSafIntegrationTest.kt` | BROKEN-IMP | FakeSafDocumentsProvider |
| `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_S.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_Soft_L.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_Soft_M.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_Soft_S.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Thin_Fast.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Thin_HQ.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Thin_VeryFast.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_CNN_x2_L.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_CNN_x2_M.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_CNN_x2_S.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_Denoise_CNN_x2_L.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_Denoise_CNN_x2_M.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_Denoise_CNN_x2_S.glsl` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/assets/shaders/anime4k/LICENSE.txt` | SKIP-ASSET | dead without Anime4K integration |
| `app/src/main/java/eu/kanade/domain/source/service/SourceBrowsePolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingFailurePolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParser.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingQueueMigration.kt` | RESOLVES | — |
| `app/src/main/java/eu/kanade/presentation/history/components/HistoryContinueWatchingRow.kt` | BROKEN-IMP | DS; bouncyClickable; ItemCover |
| `app/src/main/java/eu/kanade/presentation/history/components/HistoryExport.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt` | BROKEN-IMP | AppearanceBlurQuality |
| `app/src/main/java/eu/kanade/tachiyomi/data/backup/create/BackupOutputWriter.kt` | BROKEN-IMP | BackupWriter |
| `app/src/main/java/eu/kanade/tachiyomi/data/backup/create/BackupRetentionPolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/SourceFolderLocks.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/SynchronizedDownloadIndex.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeEpisodeLocks.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaChapterLocks.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSchedulingPolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSpeedLimiter.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/data/track/trakt/TraktClientSecret.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/source/StubSourceSnapshot.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/browse/ExtensionsListScreen.kt` | BROKEN-IMP | animeExtensionsTab; mangaExtensionsTab |
| `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackerDiscoverScreen.kt` | BROKEN-IMP | DailyALAiringRail; DailyALAnimeRail; DailyALMangaRail; DailyALSegmentedPicker; DailyALWebsiteSelector |
| `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadQueueSettingsDialog.kt` | BROKEN-IMP | DownloadQueueSort |
| `app/src/main/java/eu/kanade/tachiyomi/ui/history/HistoryPaginationPolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivityStartupPolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurity.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/ExternalPlayerResultPolicy.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuard.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuard.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCache.kt` | SELF-CONTAINED | — |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/VerticalVideoMemory.kt` | BROKEN-IMP | tachiyomi.core.common.util.system.logcat |
| `app/src/main/java/eu/kanade/tachiyomi/util/system/TraceExtensions.kt` | SELF-CONTAINED | — |
| `app/src/main/java/mihon/core/migration/migrations/RepairSortingModeMigration.kt` | RESOLVES | — |
| `app/src/test/java/animetail/feature/mpvfiles/MpvConfigCopyPolicyTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/domain/source/service/SourceBrowsePolicyTest.kt` | BROKEN-IMP | SourceBrowsePolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingFailurePolicyTest.kt` | BROKEN-IMP | DelayedTrackingFailurePolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParserTest.kt` | BROKEN-IMP | DelayedTrackingQueueItemParser (same-package source absent on master) |
| `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingStoreTest.kt` | RESOLVES | — |
| `app/src/test/java/eu/kanade/domain/ui/UiPreferencesNavigationTest.kt` | BROKEN-IMP | isDynamicColorAvailable; AppearanceStyle |
| `app/src/test/java/eu/kanade/presentation/history/anime/AnimeContinueWatchingItemsTest.kt` | RESOLVES | — |
| `app/src/test/java/eu/kanade/presentation/history/anime/AnimeHistoryExportTest.kt` | RESOLVES | — |
| `app/src/test/java/eu/kanade/presentation/history/components/HistoryContinueWatchingRowTest.kt` | BROKEN-IMP | HistoryContinueWatchingRow (same-package source absent on master) |
| `app/src/test/java/eu/kanade/presentation/history/manga/MangaContinueReadingItemsTest.kt` | RESOLVES | — |
| `app/src/test/java/eu/kanade/presentation/history/manga/MangaHistoryExportTest.kt` | RESOLVES | — |
| `app/src/test/java/eu/kanade/presentation/theme/AppearanceBlurPolicyTest.kt` | BROKEN-IMP | AppearanceBlurQuality; AppearanceStyle; AppearanceSurfaceCategory; isAppearanceSurfaceCategoryEnabled; shouldApplyAppearanceBlur |
| `app/src/test/java/eu/kanade/presentation/theme/colorscheme/CustomColorSchemeTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/AppStartupTasksTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJobTest.kt` | BROKEN-IMP | notificationPendingIntentData |
| `app/src/test/java/eu/kanade/tachiyomi/data/backup/create/BackupOutputWriterTest.kt` | BROKEN-IMP | StringPreferenceValue |
| `app/src/test/java/eu/kanade/tachiyomi/data/backup/create/BackupRetentionPolicyTest.kt` | BROKEN-IMP | BackupRetentionPolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/coil/AnimeImageFetcherSourceTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/discover/cache/DiscoverCacheCancellationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStoreTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinatorTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerOptionalDetailsTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerSyncLockTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicyTest.kt` | BROKEN-IMP | DownloadPausePolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/MangaChapterLocksTest.kt` | BROKEN-IMP | MangaChapterLocks |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/SourceFolderLocksTest.kt` | BROKEN-IMP | SourceFolderLocks (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/SynchronizedDownloadIndexTest.kt` | BROKEN-IMP | SynchronizedDownloadIndex (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadPendingDeleterTest.kt` | BROKEN-IMP | FakeSharedPreferences |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadStoreObjectTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeEpisodeLocksTest.kt` | BROKEN-IMP | AnimeEpisodeLocks (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadPendingDeleterTest.kt` | BROKEN-IMP | FakeSharedPreferences |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSchedulingPolicyTest.kt` | BROKEN-IMP | MangaDownloadSchedulingPolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSpeedLimiterTest.kt` | BROKEN-IMP | MangaDownloadSpeedLimiter (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadStoreObjectTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/track/TrackerScoreTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/track/bangumi/BangumiApiFallbackTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/track/bangumi/BangumiOAuthStateTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/data/track/trakt/TraktClientSecretTest.kt` | BROKEN-IMP | TraktClientSecret (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/source/StubSourceSnapshotTest.kt` | BROKEN-IMP | StubSourceSnapshot (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/deeplink/DeepLinkScreenTypeTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackingRequestGenerationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/history/HistoryPaginationPolicyTest.kt` | BROKEN-IMP | HistoryPaginationPolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/home/HomeFeedCandidateDeduplicationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/home/HomeFeedUpdateGenerationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt` | BROKEN-IMP | AnimeRoute; DownloadQueueRoute; ExtensionListRoute; MangaRoute |
| `app/src/test/java/eu/kanade/tachiyomi/ui/main/MainActivityStartupPolicyTest.kt` | BROKEN-IMP | MainActivityStartupPolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserDocumentOperationsCancellationTest.kt` | BROKEN-IMP | LocalMediaBrowserDocumentOperations (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingResolveMimeTypeTest.kt` | BROKEN-IMP | LocalMediaBrowserSharing (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicyLocalUriTest.kt` | BROKEN-IMP | LocalVideoRecentHistoryPolicy (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicyMergeTest.kt` | BROKEN-IMP | LocalVideoRecentHistoryPolicy (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePlaybackPolicyTest.kt` | BROKEN-IMP | LocalVideoResumePolicy (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurityTest.kt` | BROKEN-IMP | redactUriUserInfo |
| `app/src/test/java/eu/kanade/tachiyomi/ui/more/NetworkStreamHeaderTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/DecoderCycleTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/ExternalPlayerResultPolicyTest.kt` | BROKEN-IMP | ExternalPlayerResultPolicy (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/cast/CastLocalServerReadinessTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xSpeedPolicyTest.kt` | BROKEN-IMP | HoldFor2xSpeedPolicy (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequestTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalogTest.kt` | BROKEN-IMP | Anime4KShaderCatalog (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManagerTest.kt` | BROKEN-IMP | Anime4KShaderManager (upstream-only) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuardTest.kt` | BROKEN-IMP | PlaybackEventGuard (same-package source absent on master) |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuardTest.kt` | BROKEN-IMP | ThumbnailPlaybackGuard |
| `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCacheTest.kt` | BROKEN-IMP | ThumbnailPlaybackGuard; ThumbnailTileCache |
| `app/src/test/java/eu/kanade/tachiyomi/util/LocalHttpServerStreamTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/mihon/core/migration/migrations/ExternalRepoMigrationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/mihon/core/migration/migrations/MigrateSortingModeMigrationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/mihon/core/migration/migrations/MigrationUtilsTest.kt` | BROKEN-IMP | mihon.domain.extension.model.ContentWarning |
| `app/src/test/java/mihon/core/migration/migrations/MovePlayerPreferencesMigrationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/mihon/core/migration/migrations/NavigationOptionsMigrationTest.kt` | RESOLVES | — |
| `app/src/test/java/mihon/core/migration/migrations/PreferenceReplayMigrationsTest.kt` | BROKEN-IMP | eu.kanade.tachiyomi.ui.player.PlayerOrientation |
| `app/src/test/java/mihon/core/migration/migrations/RepairSortingModeMigrationTest.kt` | BROKEN-IMP | AnimeLibrarySort; MangaLibrarySort |
| `app/src/test/java/mihon/core/migration/migrations/TriStateAndEnumReplayMigrationTest.kt` | BROKEN-IMP | Debanding; VideoAspect; SubtitleAssOverride |
| `app/src/test/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigrationTest.kt` | SELF-CONTAINED | — |
| `app/src/test/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigrationTest.kt` | SELF-CONTAINED | — |
| `data/src/main/sqldelight/migrations/49.sqm` | SKIP-SQL | incompatible migration chain |
| `data/src/main/sqldelightanime/migrations/151.sqm` | SKIP-SQL | incompatible migration chain |
| `data/src/test/java/tachiyomi/data/DatabaseBindingsTest.kt` | SELF-CONTAINED | — |
| `data/src/test/java/tachiyomi/data/HistoryQueryRegressionTest.kt` | BROKEN-IMP | tachiyomi.mi.data.AnimeDatabase |
| `data/src/test/java/tachiyomi/data/HistoryRestoreQueryTest.kt` | BROKEN-IMP | tachiyomi.mi.data.AnimeDatabase |
| `docs/development/TRAKT_OAUTH.md` | RESOLVES | — |
| `docs/superpowers/plans/2026-12-24-aniyomi-plus-build-baseline.md` | RESOLVES | — |
| `domain/src/main/java/tachiyomi/domain/history/interactor/HistoryRetentionPolicy.kt` | SELF-CONTAINED | — |
| `domain/src/test/java/tachiyomi/domain/history/HistoryRetentionPolicyTest.kt` | BROKEN-IMP | historyRetentionCutoff |

## Non-Kotlin decisions

- 13 Anime4K GLSL shaders + `LICENSE.txt`: **dead without integration; skip**. The shader manager/catalog and player integration are absent from restored master.
- SQLDelight migrations `49.sqm` and `151.sqm`: **incompatible schema; skip unless explicitly requested for rewrite**. Required predecessor migrations are absent from restored master.
- Android test manifest: **BROKEN-IMP**; its provider class is only present as a separate candidate, not in restored master at audit time.
- `TRAKT_OAUTH.md` and the Aniyomi Plus build-baseline plan: **RESOLVES**; both describe the restored app/repository. The build plan's superseded restrictions remain documented as written.

## Totals

- Candidate files: 136
- Classification counts: BROKEN-IMP=56, SELF-CONTAINED=54, SKIP-ASSET=14, RESOLVES=10, SKIP-SQL=2
- Kotlin files: 117; non-Kotlin files: 19.
- Port eligibility is limited to **RESOLVES** and **SELF-CONTAINED**. BROKEN-IMP, SQLDelight migrations, and Anime4K assets are excluded.
