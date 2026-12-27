# Salvage decisions — approved clean/workflow ports

Date: 2026-12-27  
Repository: `osphvdhwj/Animetail`  
Backup: `master-before-restore-2026-12-27` @ `85860370f877d94df105f39841d30c4cce63a84a`  
Restored fork base: `d8a1194a7fd4b1e815f8510fafb7cb87624fcd03`  
Week boundary: `36c15b3d45d927f8adb764dd09f28dde1e139a47`  
Master SHA immediately after approved CLEAN + workflow ports (before this record): `1ce7221f0ef3f889d12f57b66877008daf5b1411`

## Approved and ported

### CLEAN candidates
- All **51/51** approved CLEAN paths were copied as individual blobs from the backup onto restored master.
- Ported in small feature-group commits; no merge commit was created.
- Commits:
  - `7cd4d92b520b2859a969f992ff2a7dba4d68ec5a`
  - `b0c9fe23e7cc4ccad6cf35c510c5124846ce7900`
  - `32b8e7c567ab6d102bd8835a795c3ffb5a381df3`
  - `c15869bfb39dac0b4a20b48456d351a35454b49a`
  - `6ed5a8f659aaa78210cd63d901d2fb7ea720acb8`
  - `6c59b22cf74e88562cc3843284f5581f016c1251`
  - `2ca20b8847961b6a5a3ed79d133d3ea9d301bb5b`
  - `c027a9dd9369d67c2b5eee30982f5a7466b12f70`
  - `deed0f053919af1767d50786dbeb6fa7f43374ee`
  - `4bba0f86dadf119fd833beb631271ac98fdc8618`
  - `b7c8450878dad3bbe30976f74dd6060f35d944cb`
  - `1aef941d86690b1dbb6171fdf03c73b7b169d09a`
  - `bd36cc51fb757303c21b5f61dde6084fef65cddd`
  - `6568886317d159ea34e3ff126e4b3a082437feeb`
  - `373375a6c23fb29671c232ad403ac1a7c403b7ad`
  - `7efad17b24550c0714db71281d4ac9c4434a9be8`
- Tree verification: every one of the 51 approved paths now matches the backup blob. No CLEAN path remains unported.

### CI workflow
- Restored `.github/workflows/build_test_apk.yml` from the backup.
- Commit: `1ce7221f0ef3f889d12f57b66877008daf5b1411` — `salvage: restore CI workflow`.
- No manual workflow run was dispatched. No build was triggered.

## Deferred — no CONFLICT path ported

The original file comparison contains **284 CONFLICT paths**. They remain untouched. Group review targets:

### Downloads queue settings and Download Library
- `CHANGELOG.md` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadsTab.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/anime/AnimeDownloadQueueViewModel.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/manga/MangaDownloadQueueViewModel.kt` — CONFLICT

### Per-item Manga pause/resume
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloader.kt` — CONFLICT

### Local video resume
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt` — CONFLICT

### Hold-for-2x and speed HUD
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt` — CONFLICT

### Floating navigation
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt` — CONFLICT
- `app/src/main/java/eu/kanade/domain/ui/model/NavPillDensity.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/components/FloatingIslandNavigationBar.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt` — CONFLICT

### History collapsed groups and swipe defaults
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/history/anime/AnimeHistoryScreen.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/history/manga/MangaHistoryScreen.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/anime/AnimeHistoryTab.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/anime/AnimeHistoryViewModel.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/manga/MangaHistoryTab.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/manga/MangaHistoryViewModel.kt` — CONFLICT

### Anime4K integration
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/player/PlayerSettingsDecoderScreen.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt` — CONFLICT
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt` — CONFLICT
- `app/src/main/java/mihon/app/di/AppGraph.kt` — CONFLICT

### Aniyomi Plus detail presentation
- `app/src/main/java/eu/kanade/presentation/entries/anime/AnimeScreen.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/anime/components/AnimeInfoHeader.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/anime/components/RelatedAnimesRow.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/components/ItemCover.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/components/ItemHeader.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/components/MissingItemCountListItem.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/manga/MangaScreen.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/manga/components/MangaInfoHeader.kt` — CONFLICT
- `app/src/main/java/eu/kanade/presentation/entries/manga/components/RelatedMangasRow.kt` — CONFLICT

### Short diff-review notes

- **Downloads queue:** week adds persistent queue sort/settings wiring and Download Library overflow actions. Restored master still has the legacy grouped Anime/Manga queue ViewModels and existing queue actions; no injected `DownloadPreferences` dependency or queue settings dialog. The week patch adds `rememberSaveable` settings-dialog state, queue preferences to both ViewModels, and a Downloaded Library route.
- **Per-item pause/resume:** week adds a selection revision and per-item pause/resume gating to `MangaDownloader.kt`; restored master currently only maintains `_queueState` and the download coroutine scope. The UI list file in the backup is upstream-only, not a conflict target.
- **Local video resume:** week calls `persistLocalVideoResumePosition(pos)` after updating playback position and adds a resume policy. Restored master currently updates `_pos` and calls `onSecondReached`, without the persistence call. The policy class is a new week-created file, not a conflict file.
- **Hold-for-2x:** week changes the player HUD update from the old `DoubleSpeed` variant to `Speed` and adds an accessible hold button. Restored master has `isHoldingSpeed`/playback-speed state but does not contain the new button integration.
- **Floating navigation:** week wires style/density preferences into Home and Appearance and uses theme-aware on-surface contrast. Restored master has preference fields and a floating-pill component, but Home still renders `M3NavigationBarItem`; the wiring is incomplete. Appearance has a density entry already, so the group is partially overlapping.
- **History:** week persists Anime and Manga collapsed date groups and changes swipe defaults. Restored master renders date headers without collapsed-group state. Current swipe actions already have non-disabled defaults, so the swipe-default part needs a narrower diff review rather than wholesale replacement.
- **Anime4K:** week wires preset/quality preferences into decoder settings, PlayerActivity and AppGraph. Restored master decoder settings currently use `DecoderPreferences` only; player preferences and AppGraph have no Anime4K manager wiring. Shader catalog/manager/assets are new week-created files.
- **Aniyomi Plus detail presentation:** week applies `entryDetailsSection`, design-system spacing, bouncy press/ripple behavior and a smaller blur. Restored master still uses `MaterialTheme.padding`, `.blur(4.dp)`, and legacy click styling in several detail components. The source-description default expansion line is already present in restored master for Anime and Manga; do not reapply that part redundantly.

## N/A split — 382 remaining paths

The earlier total was 383. The workflow was one of those paths (it existed at the merge boundary but was missing from restored master); it has now been restored with explicit approval. Remaining N/A paths: **299 week-created files** and **83 upstream-only files**.

### (a) Created during the week — 299 paths

These files do not exist in the week-start merge tree and were added during the week. They are candidates for your batch approval; none has been ported.

| Created feature files | Commit subject(s) verified from file history |
|---|---|
| `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadQueueSettingsDialog.kt` | `feat(downloads): add persistent queue settings and sorting` |
| `app/src/main/java/eu/kanade/domain/source/service/SourceBrowsePolicy.kt` | `refactor: centralize browse source sort and section policies`; follow-up `fix: make Browse source sort modes affect section ordering` |
| `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurity.kt` | `refactor: isolate network credential and URI security helpers` |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xButton.kt` | `feat: add accessible hold for 2x player control` |
| `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicy.kt` | `feat: add local video resume lifecycle policy` |
| `app/src/main/java/eu/kanade/presentation/history/components/HistoryContinueWatchingRow.kt` | `feat(history): add continue watching row` |
| `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt`, `Anime4KShaderManager.kt` | `Connect Anime4K presets to MPV playback` |
| Anime4K shader assets under `app/src/main/assets/shaders/anime4k/` | `assets: bundle missing Anime4K shader <asset>`; `assets: include Anime4K shader MIT license` |
| `.agent/audit-<40-hex>.md` files | `audit: HEAD <same 40-hex>` (filename/subject pattern verified) |
| `.agent/appearance-surface-inventory.md` | `docs(agent): record full presentation surface inventory` |
| Remaining created tests, policy helpers, and static-proxy reports | The 299 paths are listed below. Their individual introducing subjects are not all independently mapped yet; no subject is guessed. See per-path commit history before approving any of these files. |

### .agent (AI-loop audit/backlog artifacts) (163)
- `.agent/AUDITS.md`
- `.agent/airing-permission-retry-static-proxy.md`
- `.agent/android-preference-store-enum-static-proxy.md`
- `.agent/anime-database-schema-atomic-static-proxy.md`
- `.agent/anime4k-catalog-static-proxy.md`
- `.agent/anime4k-integration-boundary-static-proxy.md`
- `.agent/appearance-surface-inventory-static-proxy.md`
- `.agent/appearance-surface-inventory.md`
- `.agent/audit-00d60cb0c6193a1993427e6964c7c453cf0d41b0.md`
- `.agent/audit-02c2cb1c816e1e288ec91a6548a9bed34723e0ff.md`
- `.agent/audit-0642d86239aa39d3ac40591de2a59cb90d98a4c9.md`
- `.agent/audit-0b9d743680e5a46ca4a07c9da8140fd0ab373b14.md`
- `.agent/audit-10ae44f149ff0544bdd31cba144d42b557e26adb.md`
- `.agent/audit-10d3fd95f3d21b008554860c135a8332e48734b6.md`
- `.agent/audit-11cbf75305a96643e263195de5583065f712876c.md`
- `.agent/audit-12d268f7b8cc5b6b806ca9bd5c61c6d3d4ac0b6e.md`
- `.agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md`
- `.agent/audit-2387cb1654bbaea5df4a32c31824a5e6460a0a11.md`
- `.agent/audit-259f6bc65fe4c84e0dadbf2fbc55b2592f1a128f.md`
- `.agent/audit-2605fa2ae4affe4de8c21e3567d008ca4be500a3.md`
- `.agent/audit-2e3275ca34c1db42a889fe30844331cd0bf9252b.md`
- `.agent/audit-2f8ceadc0a7af722fd97df304e63c8b8daa6fb30.md`
- `.agent/audit-30ead183df8b135b74e870d4cccb371c228d6dee.md`
- `.agent/audit-33f6b49062f50a542cc76536dcdd88a0907ad4b1.md`
- `.agent/audit-3c7f081799c223770b1936d0556d63d2751e487d.md`
- `.agent/audit-3db0af08912b7a39743752d7c31c6189665df0d0.md`
- `.agent/audit-41f5a9aba867d49f5978f51201430bd02865aa79.md`
- `.agent/audit-48ffe5314fac4e656337a1b55f2b64a1a975ec5a.md`
- `.agent/audit-4b0778658c07cb2b261f81ab9d8c1b97f5373faf.md`
- `.agent/audit-4bfd075efbf5b9d5d794a3f4f41afa0961ffa7cd.md`
- `.agent/audit-4f3276ad930ada26ae6988a07ecc755dacd65e55.md`
- `.agent/audit-52f57e447e030e2df58a8919cf01d8ea054c7008.md`
- `.agent/audit-5638fc14ee483f3588f03a55481f4db95b6c625b.md`
- `.agent/audit-5b8a4b64e23334e8fcf51bf8ee6c72aa8f668db3.md`
- `.agent/audit-74a0652dab8cb21e00664ecabb640d98b6883efa.md`
- `.agent/audit-782b6e8fea390db1cd75fd398e614f55abca9fda.md`
- `.agent/audit-82d3a256ef5855c03d9ffbb56550d898d3bb6f8e.md`
- `.agent/audit-88d7914deb73614a9192fbefafbe5f3fc78efaa7.md`
- `.agent/audit-995dbd29b2631c60e38feaf2ed810abb0a10e006.md`
- `.agent/audit-a50ea895f706a19a0ce4080ba4c462aa2e7764ca.md`
- `.agent/audit-a7256c07afb68c0f907d866f5d33a92301765eb5.md`
- `.agent/audit-a87c299d643f1e6665966b04dede09d20b02ab87.md`
- `.agent/audit-a8b62e6ccd45f14d0181307467a07fe8062abd85.md`
- `.agent/audit-a97f88fd6ea08a0a9cfe8f348ff6bb99ec5fa847.md`
- `.agent/audit-b024de9cad377e0e406d8237ec40cc6d978ba6f7.md`
- `.agent/audit-b3ea1a59c441e475c266fd2c67a26a8ba5cf4a34.md`
- `.agent/audit-b9a798345d0e12b4f5c5d885cc08ef2162a20331.md`
- `.agent/audit-b9e2efb49c6a52523952ade8f204e97ebf61059c.md`
- `.agent/audit-beb2fad7a58ae72de3bcd737298296dbc841a2d0.md`
- `.agent/audit-c0102df14c59ad1c6083168d599185e969f7dc66.md`
- `.agent/audit-cd8256e5d7e77bf2b036d6547eabcd3853c501f7.md`
- `.agent/audit-d1546b866eb82dbba079f3d1fd825f08c305dc88.md`
- `.agent/audit-d423769c38250948a14154f8937362312284524f.md`
- `.agent/audit-d6df8225b8ee23b8700774554ca8177cf55f5061.md`
- `.agent/audit-ddafe3059721030151c00bb8e559f3276a686fbf.md`
- `.agent/audit-de27af4a11e6a83a741babbc1f3b499a7bb93ba8.md`
- `.agent/audit-e2f85327fc1a6c17a6f5d3b15dd2518e21ffa265.md`
- `.agent/audit-ec5a5271fbd1327a7fea0adff3308431526017cb.md`
- `.agent/audit-f4689138e3f1754174490f98c3c06d59d200e041.md`
- `.agent/audit-f75a009298a3c3b1b90ce55d7d8d41c2dfe19136.md`
- `.agent/audit-fc983b89402f73e9f73b8cccfffed5621b0ee40d.md`
- `.agent/backlog.md`
- `.agent/backup-share-pending-intent-identity-static-proxy.md`
- `.agent/browse-source-compose-static-proxy.md`
- `.agent/browse-source-policy-static-proxy.md`
- `.agent/changelog-accuracy-static-proxy.md`
- `.agent/changelog-coverage-static-proxy.md`
- `.agent/changelog-heading-consolidation-static-proxy.md`
- `.agent/changelog-heading-syntax-static-proxy.md`
- `.agent/changelog-release-order-static-proxy.md`
- `.agent/coil-image-loader-static-proxy.md`
- `.agent/deeplink-intent-routing-static-proxy.md`
- `.agent/discover-cache-cancellation-static-proxy.md`
- `.agent/discover-cache-size-static-proxy.md`
- `.agent/discover-di-bindings-static-proxy.md`
- `.agent/download-browse-changelog-static-proxy.md`
- `.agent/download-item-pause-static-proxy.md`
- `.agent/extension-store-insert-cancellation-static-proxy.md`
- `.agent/extension-update-first-composition-static-proxy.md`
- `.agent/extension-update-main-thread-static-proxy.md`
- `.agent/external-player-result-static-proxy.md`
- `.agent/external-repo-migration-static-proxy.md`
- `.agent/failed-download-resume-static-proxy.md`
- `.agent/grouped-notification-auto-cancel-static-proxy.md`
- `.agent/grouped-notification-dismissal-race-static-proxy.md`
- `.agent/grouped-notification-dismissal-static-proxy.md`
- `.agent/grouped-notification-post-dismiss-serialization-static-proxy.md`
- `.agent/haze-category-gating-static-proxy.md`
- `.agent/haze-overlay-static-proxy.md`
- `.agent/haze-pipeline-static-proxy.md`
- `.agent/hidden-browse-extension-static-proxy.md`
- `.agent/history-changelog-static-proxy.md`
- `.agent/history-query-retention-static-proxy.md`
- `.agent/history-source-id-pagination-static-proxy.md`
- `.agent/hold-for-2x-static-proxy.md`
- `.agent/home-feed-candidate-allocation-static-proxy.md`
- `.agent/home-feed-generation-declaration-static-proxy.md`
- `.agent/home-feed-large-library-static-proxy.md`
- `.agent/home-feed-lifecycle-static-proxy.md`
- `.agent/home-feed-main-thread-static-proxy.md`
- `.agent/home-first-composition-static-proxy.md`
- `.agent/home-navigation-cast-lifecycle-static-proxy.md`
- `.agent/in-window-overlay-root-static-proxy.md`
- `.agent/legacy-airing-notification-cleanup-static-proxy.md`
- `.agent/local-media-shader-static-proxy.md`
- `.agent/local-video-recent-history-static-proxy.md`
- `.agent/local-video-resume-junit-import-static-proxy.md`
- `.agent/local-video-resume-lifecycle-static-proxy.md`
- `.agent/mainactivity-database-ready-static-proxy.md`
- `.agent/mainactivity-lazy-di-static-proxy.md`
- `.agent/migration-batch-failure-policy-static-proxy.md`
- `.agent/migration-replay-audit.md`
- `.agent/move-player-preferences-migration-static-proxy.md`
- `.agent/mpv-config-copy-static-proxy.md`
- `.agent/mpv-config-external-player-static-proxy.md`
- `.agent/navigation-active-tab-static-proxy.md`
- `.agent/navigation-intent-producer-static-proxy.md`
- `.agent/navigation-migration-static-proxy.md`
- `.agent/navigation-preferences-static-proxy.md`
- `.agent/network-stream-security-static-proxy.md`
- `.agent/network-stream-static-proxy.md`
- `.agent/notification-id-extra-static-proxy.md`
- `.agent/pending-intent-callsites-static-proxy.md`
- `.agent/pending-intent-hash-collision-static-proxy.md`
- `.agent/pending-intent-identity-static-proxy.md`
- `.agent/player-decoder-runtime-static-proxy.md`
- `.agent/player-decoder-static-proxy.md`
- `.agent/player-hud-preference-wiring-static-proxy.md`
- `.agent/player-hud-static-proxy.md`
- `.agent/player-stream-lifecycle-static-proxy.md`
- `.agent/preference-migration-static-proxy.md`
- `.agent/preference-replay-migrations-static-proxy.md`
- `.agent/release-kotlin-compilation-static-proxy.md`
- `.agent/resume.md`
- `.agent/rust-native-startup-static-proxy.md`
- `.agent/saf-sharing-runtime-static-proxy.md`
- `.agent/saf-sharing-static-proxy.md`
- `.agent/shortcut-id-compat-static-proxy.md`
- `.agent/sort-direction-one-sided-migration-static-proxy.md`
- `.agent/sorting-migration-atomic-static-proxy.md`
- `.agent/sorting-preference-repair-static-proxy.md`
- `.agent/standalone-extension-navigation-static-proxy.md`
- `.agent/start-screen-fallback-static-proxy.md`
- `.agent/startup-preferences-static-proxy.md`
- `.agent/startup-splash-static-proxy.md`
- `.agent/startup-task-order-static-proxy.md`
- `.agent/storyboard-lifecycle-static-proxy.md`
- `.agent/storyboard-lru-cache-static-proxy.md`
- `.agent/storyboard-preview-static-proxy.md`
- `.agent/subtitle-migration-skip-static-proxy.md`
- `.agent/thumbnail-playback-aba-static-proxy.md`
- `.agent/thumbnail-playback-static-proxy.md`
- `.agent/timestamp-visibility-runtime-static-proxy.md`
- `.agent/timestamp-visibility-static-proxy.md`
- `.agent/tracker-changelog-static-proxy.md`
- `.agent/tracker-home-catalogue-static-proxy.md`
- `.agent/tracker-offline-sync-static-proxy.md`
- `.agent/tracking-queue-malformed-value-static-proxy.md`
- `.agent/tracking-queue-media-isolation-static-proxy.md`
- `.agent/tri-state-enum-replay-migrations-static-proxy.md`
- `.agent/trust-extension-repo-static-proxy.md`
- `.agent/widget-flow-dispatcher-static-proxy.md`
- `.agent/widget-update-failure-isolation-static-proxy.md`

### app/src/androidTest/AndroidManifest.xml (1)
- `app/src/androidTest/AndroidManifest.xml`

### app/src/androidTest/java (7)
- `app/src/androidTest/java/eu/kanade/presentation/browse/BrowseSourcesScreensTest.kt`
- `app/src/androidTest/java/eu/kanade/presentation/browse/components/BrowseSourcesControlsTest.kt`
- `app/src/androidTest/java/eu/kanade/tachiyomi/data/backup/create/BackupOutputWriterSafIntegrationTest.kt`
- `app/src/androidTest/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStoreAtomicFileTest.kt`
- `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/FakeSafDocumentsProvider.kt`
- `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/InWindowOverlayFocusTest.kt`
- `app/src/androidTest/java/eu/kanade/tachiyomi/ui/more/LocalVideoCopyWorkerSafIntegrationTest.kt`

### app/src/main/assets (14)
- `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_S.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_Soft_L.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_Soft_M.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Restore_CNN_Soft_S.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Thin_Fast.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Thin_HQ.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Thin_VeryFast.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_CNN_x2_L.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_CNN_x2_M.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_CNN_x2_S.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_Denoise_CNN_x2_L.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_Denoise_CNN_x2_M.glsl`
- `app/src/main/assets/shaders/anime4k/Anime4K_Upscale_Denoise_CNN_x2_S.glsl`
- `app/src/main/assets/shaders/anime4k/LICENSE.txt`

### app/src/main/java (31)
- `app/src/main/java/eu/kanade/domain/source/service/SourceBrowsePolicy.kt`
- `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingFailurePolicy.kt`
- `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParser.kt`
- `app/src/main/java/eu/kanade/domain/track/store/DelayedTrackingQueueMigration.kt`
- `app/src/main/java/eu/kanade/presentation/history/components/HistoryContinueWatchingRow.kt`
- `app/src/main/java/eu/kanade/presentation/history/components/HistoryExport.kt`
- `app/src/main/java/eu/kanade/presentation/theme/AppearanceBlurPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/backup/create/BackupOutputWriter.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/backup/create/BackupRetentionPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/SourceFolderLocks.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/SynchronizedDownloadIndex.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/AnimeEpisodeLocks.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaChapterLocks.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSchedulingPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSpeedLimiter.kt`
- `app/src/main/java/eu/kanade/tachiyomi/data/track/trakt/TraktClientSecret.kt`
- `app/src/main/java/eu/kanade/tachiyomi/source/StubSourceSnapshot.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/browse/ExtensionsListScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackerDiscoverScreen.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/DownloadQueueSettingsDialog.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/history/HistoryPaginationPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/main/MainActivityStartupPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurity.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/ExternalPlayerResultPolicy.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuard.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuard.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCache.kt`
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/VerticalVideoMemory.kt`
- `app/src/main/java/eu/kanade/tachiyomi/util/system/TraceExtensions.kt`
- `app/src/main/java/mihon/core/migration/migrations/RepairSortingModeMigration.kt`

### app/src/test/java (74)
- `app/src/test/java/animetail/feature/mpvfiles/MpvConfigCopyPolicyTest.kt`
- `app/src/test/java/eu/kanade/domain/source/service/SourceBrowsePolicyTest.kt`
- `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingFailurePolicyTest.kt`
- `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingQueueItemParserTest.kt`
- `app/src/test/java/eu/kanade/domain/track/store/DelayedTrackingStoreTest.kt`
- `app/src/test/java/eu/kanade/domain/ui/UiPreferencesNavigationTest.kt`
- `app/src/test/java/eu/kanade/presentation/history/anime/AnimeContinueWatchingItemsTest.kt`
- `app/src/test/java/eu/kanade/presentation/history/anime/AnimeHistoryExportTest.kt`
- `app/src/test/java/eu/kanade/presentation/history/components/HistoryContinueWatchingRowTest.kt`
- `app/src/test/java/eu/kanade/presentation/history/manga/MangaContinueReadingItemsTest.kt`
- `app/src/test/java/eu/kanade/presentation/history/manga/MangaHistoryExportTest.kt`
- `app/src/test/java/eu/kanade/presentation/theme/AppearanceBlurPolicyTest.kt`
- `app/src/test/java/eu/kanade/presentation/theme/colorscheme/CustomColorSchemeTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/AppStartupTasksTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/airing/AiringNotificationJobTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/backup/create/BackupOutputWriterTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/backup/create/BackupRetentionPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/coil/AnimeImageFetcherSourceTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/cache/DiscoverCacheCancellationTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/LocalTrackingStoreTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerLibraryCoordinatorTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerOptionalDetailsTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/discover/tracking/TrackerSyncLockTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/DownloadPausePolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/MangaChapterLocksTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/SourceFolderLocksTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/SynchronizedDownloadIndexTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadPendingDeleterTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeDownloadStoreObjectTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/AnimeEpisodeLocksTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadPendingDeleterTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSchedulingPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadSpeedLimiterTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/download/manga/MangaDownloadStoreObjectTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/track/TrackerScoreTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/track/bangumi/BangumiApiFallbackTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/track/bangumi/BangumiOAuthStateTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/data/track/trakt/TraktClientSecretTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/source/StubSourceSnapshotTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/deeplink/DeepLinkScreenTypeTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackingRequestGenerationTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/history/HistoryPaginationPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/HomeFeedCandidateDeduplicationTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/HomeFeedUpdateGenerationTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/home/NavigationTabVisibilityTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/main/MainActivityStartupPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserDocumentOperationsCancellationTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingResolveMimeTypeTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicyLocalUriTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicyMergeTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePlaybackPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/NetworkConnectionSecurityTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/NetworkStreamHeaderTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/DecoderCycleTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/ExternalPlayerResultPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/cast/CastLocalServerReadinessTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xSpeedPolicyTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/network/NetworkStreamRequestTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalogTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManagerTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuardTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuardTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailTileCacheTest.kt`
- `app/src/test/java/eu/kanade/tachiyomi/util/LocalHttpServerStreamTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/ExternalRepoMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/MigrateSortingModeMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/MigrationUtilsTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/MovePlayerPreferencesMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/NavigationOptionsMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/PreferenceReplayMigrationsTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/RepairSortingModeMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/TriStateAndEnumReplayMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/TrustExtensionRepositoryMigrationTest.kt`
- `app/src/test/java/mihon/core/migration/migrations/VideoPlayerPreferenceMigrationTest.kt`

### data/src/main/sqldelight (1)
- `data/src/main/sqldelight/migrations/49.sqm`

### data/src/main/sqldelightanime (1)
- `data/src/main/sqldelightanime/migrations/151.sqm`

### data/src/test/java (3)
- `data/src/test/java/tachiyomi/data/DatabaseBindingsTest.kt`
- `data/src/test/java/tachiyomi/data/HistoryQueryRegressionTest.kt`
- `data/src/test/java/tachiyomi/data/HistoryRestoreQueryTest.kt`

### docs/development/TRAKT_OAUTH.md (1)
- `docs/development/TRAKT_OAUTH.md`

### docs/superpowers/plans/2026-12-24-aniyomi-plus-build-baseline.md (1)
- `docs/superpowers/plans/2026-12-24-aniyomi-plus-build-baseline.md`

### domain/src/main/java (1)
- `domain/src/main/java/tachiyomi/domain/history/interactor/HistoryRetentionPolicy.kt`

### domain/src/test/java (1)
- `domain/src/test/java/tachiyomi/domain/history/HistoryRetentionPolicyTest.kt`

### (b) Upstream-only — 83 paths

These exist in the upstream-integration boundary but not in the restored 4-month fork. They are marked **SKIP, UPSTREAM-ONLY** and will not be ported.

- `.github/workflows/beta_release.yml` — SKIP, UPSTREAM-ONLY
- `.github/workflows/temporary-upstream-integration.yml` — SKIP, UPSTREAM-ONLY
- `.github/workflows/whole_app_migration.yml` — SKIP, UPSTREAM-ONLY
- `BETA_TESTING.md` — SKIP, UPSTREAM-ONLY
- `TRACKER_REBUILD_RESEARCH.md` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/presentation/browse/components/BrowseSourcesControls.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/presentation/download/DownloadQueueList.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/presentation/library/components/LibraryOverflowMenu.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/player/PlayerSettingsLocalMediaScreen.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/presentation/player/components/HosterPriorityList.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/backup/BackupStream.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/DownloadStreamRelay.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/download/anime/ParallelRangeStream.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/opdetect/OpeningEndingDetectionJob.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/player/service/SourceServerLeases.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/track/comick/Comick.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/data/track/comick/ComickInterceptor.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/ProviderMiniApps.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/discover/TrackerProductShell.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/anime/AnimeDownloadProgress.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/library/DownloadedTitlesViewModel.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/library/data/DownloadedManga.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/download/library/data/HiddenDownloadIds.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserDocumentOperations.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharing.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoCopyWorker.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoRecentHistoryPolicy.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicy.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/more/NetworkConnections.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/cast/EpisodeCastSender.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/cast/components/ConnectedCast.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/cast/direct/DirectCastActivity.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/cast/dlna/DlnaCastActivity.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/HoldFor2xButton.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/components/sheets/HosterPrioritySheet.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/loader/HosterPriority.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderCatalog.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/shaders/Anime4KShaderManager.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/VideoAspectMpv.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/mihon/core/migration/migrations/ContentWarningMigration.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/mihon/core/migration/migrations/HorizontalSwipeGestureMigration.kt` — SKIP, UPSTREAM-ONLY
- `app/src/main/java/mihon/core/navigation/AppNavGraph.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/presentation/components/FloatingIslandNavigationBarLayoutTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/data/backup/BackupStreamTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/DownloadReadAheadTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/data/download/anime/DownloadStreamRelayTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/data/notification/NotificationsTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/data/player/service/SourceServerLeasesTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackerHomeFeedTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/discover/TrackerProviderStateTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/download/anime/AnimeDownloadProgressTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalFileOperationStateTransitionInterruptedTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingAcceptsUniqueUrisTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingFallsBackForMixedMimeTypesTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingRejectsDuplicateUrisTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingRejectsEmptySelectionTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingRejectsFileSchemeTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingRejectsMixedSchemesTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalMediaBrowserSharingUsesCommonMimeTypeTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyClampTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyDuplicateTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyInvalidTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyLimitTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyNormalizeTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyReadTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyRemoveTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumePolicyUpsertTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumeProgressCapsAtDurationTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumeProgressExactEndTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumeProgressNoDurationTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumeProgressNoPositionTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumeProgressNormalFractionTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/eu/kanade/tachiyomi/ui/more/LocalVideoResumeProgressSubsecondDurationTest.kt` — SKIP, UPSTREAM-ONLY
- `app/src/test/java/mihon/core/migration/migrations/HorizontalSwipeGestureMigrationTest.kt` — SKIP, UPSTREAM-ONLY
- `core/navigation/src/main/kotlin/mihon/core/navigation/AppRoutes.kt` — SKIP, UPSTREAM-ONLY
- `data/src/main/java/tachiyomi/data/DatabaseBindings.kt` — SKIP, UPSTREAM-ONLY
- `data/src/main/java/tachiyomi/data/backup/RestoreRepositoryImpl.kt` — SKIP, UPSTREAM-ONLY
- `data/src/main/sqldelight/data/excluded_scanlator.sq` — SKIP, UPSTREAM-ONLY
- `data/src/main/sqldelight/data/manga_category.sq` — SKIP, UPSTREAM-ONLY
- `domain/src/main/java/tachiyomi/domain/backup/repository/RestoreRepository.kt` — SKIP, UPSTREAM-ONLY
- `domain/src/main/java/tachiyomi/domain/history/anime/interactor/CleanupAnimeHistory.kt` — SKIP, UPSTREAM-ONLY
- `domain/src/main/java/tachiyomi/domain/history/manga/interactor/CleanupMangaHistory.kt` — SKIP, UPSTREAM-ONLY
- `presentation-core/src/main/java/tachiyomi/presentation/core/components/InWindowOverlay.kt` — SKIP, UPSTREAM-ONLY

## Explicit stop state

- CLEAN candidates: **51 ported**.
- Workflow: **restored**, no manual run.
- CONFLICT candidates: **284 deferred**, none ported.
- N/A: **299 week-created awaiting batch decision; 83 upstream-only skipped**.
- Backlog: not reconciled or copied.
- Builds: none.
- Upstream merges: none.
- Only `master` was changed; no new branches created.

**STOP — USER-DECISION REQUIRED.** Await per-group CONFLICT approval and separate batch approval/rejection for the 299 created files. The 83 upstream-only files are excluded.


## Salvage decision round 2 — 2026-12-27

- **Decision 1 — SKIP:** all 163 `.agent/` audit/checkpoint files from the broken-master era are excluded from salvage; none will be ported.
- **Decision 2 — CONDITIONAL APPROVAL:** approve the 136 non-`.agent/` week-created candidates as a candidate set, conditional on import/reference resolution against restored `master`. Only RESOLVES and SELF-CONTAINED files may be ported; BROKEN-IMP files remain excluded.


## Final salvage tally — 2026-12-27

- **64 files ported** from the week-of-2026-12-22 backup after import audit: 25 source files (24 app + 1 domain), 36 tests (2 Android tests + 34 app unit tests), 1 data-test, and 2 repository docs.
- Port commits:
  - `340cc86f3e65c2de45c5194f6a5ac7b68b79087e` — source policies/helpers (12 files)
  - `3516126d84168954706a83ea2d2a56f7cde2ce19` — source policies/migrations (13 files)
  - `6d0f0ab6ce19bfb9c949aece684b7134acedc9eb` — Android/unit tests (12 files)
  - `0f39e1eec5e14ee253d3dded909a0c4cbaeacaa5` — tracking/download tests (12 files)
  - `7bf2a141cb22442dbed17bf6350de33dc54f5ef7` — playback/migration tests (12 files)
  - `3aa475df367067df0d0c85cbe90d9a435db42585` — data tests (1 file)
  - `3756e8d07d76aad00fc9fef3d7b842c9c82030ac` — docs (2 files)
- **72 files skipped**: 56 BROKEN-IMP (including the Android test manifest), 2 incompatible SQLDelight migrations, and 14 Anime4K shader/license assets that are dead without integration.
- All remaining CONFLICT groups are **deferred indefinitely**: the week's changes depended on upstream APIs absent from restored master. No CONFLICT group was ported.
- No workflow files were edited, no workflow reruns were triggered, and no builds were run.

**Salvage complete — STOP for user decision.** Confirm whether to close salvage and move on.
