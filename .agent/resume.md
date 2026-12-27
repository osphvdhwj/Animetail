# Resume checkpoint

Active item: - [ ] 185. Add a concurrent storyboard LRU cache test covering IO prefetch writes, UI seek reads, cache clear, and late fetch completion.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/ThumbnailPlaybackGuard.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player/utils
- .agent/storyboard-preview-static-proxy.md
- .agent/storyboard-lifecycle-static-proxy.md

Last passing checks:
- Item 173: Tracker Home/catalogue regression coverage; static proxy 12/12 at .agent/tracker-home-catalogue-static-proxy.md.
- Item 175: in-memory SQLite-backed Anime/Manga History source-ID pagination tests; static proxy 11/11 at .agent/history-source-id-pagination-static-proxy.md.
- Item 178: NetworkStreamScreen/NetworkConnections source audit and phone fixes; static proxy 18/18 at .agent/network-stream-static-proxy.md.
- Item 180: local-video resume persistence wired into player progress/restart/pause/playlist lifecycle; static proxy 17/17 at .agent/local-video-resume-lifecycle-static-proxy.md.
- Item 181: Anime4K retained as documented internal-only catalog/manager/assets foundation; no user-facing control or playback callsite. Static proxy 8/8 at .agent/anime4k-integration-boundary-static-proxy.md.
- Item 184: added ThumbnailPlaybackGuard and wired atomic identity checks to metadata, prefetch, cached/on-demand tile and bitmap publication; tests cover stale metadata/tile, equal-but-distinct identities and clear. Static proxy 10/10 at .agent/storyboard-lifecycle-static-proxy.md.
- Item 210: Network Stream SAF picker permission prompt removed and saved-connection browser stacked full-width; static proxy 18/18.
- Item 211: read-only PlayerViewModel session-state accessor fixed the PlayerActivity visibility mismatch; static proxy 17/17.
- Item 213: Anime4K manager now refreshes all bundled files on first initialization; manager test source added; static proxy 8/8.
- Item 206: History cleanup changelog corrected for expired deleted-row purge; static proxy 6/6.
- Latest audit .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is stale after subsequent code commits. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch the current thumbnailTileCache declaration and every access site in PlayerViewModel; inspect existing tests and coroutine/test dependencies; implement a standalone synchronized access-order LRU policy/cache helper with deterministic concurrent read/write/clear/late-completion tests, then wire the ViewModel cache to it.
