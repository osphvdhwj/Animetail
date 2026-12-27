# Resume checkpoint

Active item: 300. Audit HomeRoute/HomeViewModel first composition for synchronous database, preference, extension, or file work on Main; defer any synchronous first-frame service initialization while preserving state updates and lifecycle.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/cast/components/ConnectedCast.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeTab.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeFeedScreenModel.kt
- app/src/main/java/eu/kanade/tachiyomi/data/discover/cache/DiscoverCacheStore.kt (startup constructor file work identified for separate item)

Last passing checks:
- HomeScreen and Google Cast first-frame deferral static proxy: 6/6. CastManager creation and CastContext session lookup now wait until after a frame; listener lifecycle and null-state handling preserved.
- HomeFeed/MainActivity/widgets/MPV/external-player source audit: 12/12; extension insert cancellation: 11/11; HomeFeed generation declarations: 7/7.
- Audit artifact .agent/audit-3db0af08912b7a39743752d7c31c6189665df0d0.md is stale due subsequent code commits; current re-audit is pending.
- The latest build run is 52081030918 for commit 953ab009cdd7bfb7bad4cbd56bdd384b810d7820. The Build release APK step concluded failure, but the workflow job remains in post-cleanup and GitHub does not yet serve its logs. Do not claim build verification. This run predates later [skip ci] HomeFeed changes and current Cast manager follow-up commit 953ab009... was followed by another code commit; a later code push is required to verify the complete tree.

Pending CI run ID: 52081030918 (Build release APK step failed; overall job still in progress; retrieve logs once completed).

Exact next command:
- Poll workflow run 52081030918 until completed, then fetch job logs for job 161037606964 and inspect the failing Gradle task. If failure is caused by repository code, fix and push a correction (do not edit workflow); if infrastructure/configuration, stop for user decision. After CI diagnosis, finish the HomeRoute audit: confirm no remaining synchronous database/preference/extension/file work in first composition, inspect DiscoverCacheStore startup mkdirs as a separate backlog item, add a source proxy, update CHANGELOG for deferred Cast UI initialization, close item 300, and checkpoint.
