# Resume checkpoint

Active item: - [ ] 184. Add storyboard lifecycle regression tests for a video with tiles followed by one without tiles, plus late metadata/tile responses after a video switch.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerObserver.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/utils/PlaybackEventGuard.kt
- app/src/test/java/eu/kanade/tachiyomi/ui/player
- .agent/storyboard-preview-static-proxy.md

Last passing checks:
- Item 173: Tracker provider Home feed/catalogue regression coverage; static proxy 12/12 at .agent/tracker-home-catalogue-static-proxy.md. JUnit/Compose/provider integration not run.
- Item 175: in-memory JdbcSqliteDriver tests for Anime/Manga source-ID pagination beyond first page; static proxy 11/11 at .agent/history-source-id-pagination-static-proxy.md. Gradle/JUnit not run.
- Item 178: NetworkStreamScreen/NetworkConnections source audit and phone fixes; static proxy 18/18 at .agent/network-stream-static-proxy.md.
- Item 180: local-video resume restore/save wired into PlayerViewModel/PlayerActivity lifecycle; static proxy 17/17 at .agent/local-video-resume-lifecycle-static-proxy.md. Gradle/JUnit/MPV/device checks not run.
- Item 181: chose and documented Anime4K as an internal catalog/manager/assets foundation, not a user-facing player feature; no settings or playback callsites. Static proxy 8/8 at .agent/anime4k-integration-boundary-static-proxy.md.
- Item 211: PlayerViewModel now exposes read-only isNetworkStreamSession while keeping mutation private; static proxy 17/17.
- Item 213: Anime4KShaderManager now overwrites stale non-empty files on first initialization; Anime4KShaderManagerTest source added; static proxy 8/8.
- Item 206: History cleanup changelog corrected to include expired deleted-row purge; static proxy 6/6.
- Item 210: Network Stream local SAF picker no longer requests broad permissions and saved connections browser stacks full-width below Reset; static proxy 18/18.
- Latest audit .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is stale after subsequent code commits. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Fetch PlayerViewModel storyboard metadata/tile fetch lifecycle, existing PlaybackEventGuard/thumbnail policy helpers and current player tests; design pure lifecycle policy tests for clearing old thumbnail state when the next video has no tiles and rejecting late async completions after playback identity changes.
