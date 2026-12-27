# Resume checkpoint

Active item: - [ ] 189. Run DecoderCycleTest and verify the TopRight decoder badge cycles active MPV hwdec values on device.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/TopRightPlayerControls.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/controls/PlayerControls.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player/DecoderCycleTest.kt
- .agent/player-decoder-static-proxy.md
- .agent/backlog.md

Last passing checks:
- Item 173: Tracker Home/catalogue regression coverage; static proxy 12/12 at .agent/tracker-home-catalogue-static-proxy.md.
- Item 175: in-memory SQLite-backed Anime/Manga History source-ID pagination tests; static proxy 11/11 at .agent/history-source-id-pagination-static-proxy.md.
- Item 178: NetworkStreamScreen/NetworkConnections source audit and phone fixes; static proxy 18/18 at .agent/network-stream-static-proxy.md.
- Item 180: local-video resume restore/save wired into player lifecycle; static proxy 17/17 at .agent/local-video-resume-lifecycle-static-proxy.md.
- Item 181: Anime4K retained as a documented internal-only foundation; static proxy 8/8 at .agent/anime4k-integration-boundary-static-proxy.md.
- Item 184: ThumbnailPlaybackGuard serializes video identity with storyboard metadata/tile/bitmap publication; static proxy 10/10 at .agent/storyboard-lifecycle-static-proxy.md.
- Item 185: synchronized access-order ThumbnailTileCache and concurrency/LRU test sources; static proxy 10/10 at .agent/storyboard-lru-cache-static-proxy.md.
- Item 187: SAF Sharesheet source audit; static proxy 7/7 at .agent/saf-sharing-static-proxy.md. JUnit/device checks not run.
- Item 210: Network Stream SAF picker no longer requests broad permissions and saved-connection browser stacks full-width; static proxy 18/18.
- Item 211: read-only PlayerViewModel session-state accessor fixed PlayerActivity visibility mismatch; static proxy 17/17.
- Item 213: Anime4K manager refreshes bundled assets on first initialization; manager test source added; static proxy 8/8.
- Item 206: History cleanup changelog corrected to include expired deleted-row purge; static proxy 6/6.
- Latest audit .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is stale after subsequent code commits. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch DecoderCycleTest, Decoder.kt, TopRightPlayerControls, PlayerControls, and PlayerViewModel decoder state/cycle methods; verify cycle order/wrap and actual mpv hwdec property application, then replace unavailable JUnit/device execution with a source-level proxy and retain runtime verification as a separate backlog item.
