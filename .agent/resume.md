# Resume checkpoint

Active item: - [ ] 181. Decide and implement the Anime4K playback integration boundary.

Files in flight:
- app/src/main/java/eu/kanade/tachiyomi/ui/player/Anime4KShaderCatalog.kt (locate exact path from recursive tree)
- app/src/main/java/eu/kanade/tachiyomi/ui/player/Anime4KShaderManager.kt (locate exact path from recursive tree)
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerActivity.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/PlayerViewModel.kt
- app/src/main/java/eu/kanade/tachiyomi/ui/player/settings/PlayerPreferences.kt
- Player Settings and MPV shader application paths
- .agent/backlog.md

Last passing checks:
- Item 173: Tracker provider Home feed/catalogue regression coverage; static proxy 12/12 at .agent/tracker-home-catalogue-static-proxy.md. JUnit/Compose/provider integration not run.
- Item 175: in-memory JdbcSqliteDriver tests for Anime/Manga source-ID pagination beyond first page; static proxy 11/11 at .agent/history-source-id-pagination-static-proxy.md. Gradle/JUnit not run.
- Item 178: NetworkStreamScreen/NetworkConnections source audit; static proxy 18/18 at .agent/network-stream-static-proxy.md.
- Item 180: wired local-video resume restore/save into PlayerViewModel/PlayerActivity lifecycle with local-URI and started-playback guards, five-second write throttle, pause/playlist force-save, completion removal, 100-entry bound, and tests. Static proxy 17/17 at .agent/local-video-resume-lifecycle-static-proxy.md. Gradle/JUnit/MPV/device checks not run.
- Item 210: Network Stream phone layout stacked full-width below Reset and SAF picker no longer requests broad media/storage permissions; CHANGELOG updated; static proxy 18/18.
- Item 211: PlayerViewModel session state now has private mutation and public read-only accessor for PlayerActivity; static proxy 17/17.
- Item 206: History cleanup changelog corrected to include expired deleted-row purge; static proxy 6/6.
- Latest audit .agent/audit-15e576b5259c6ab85b30f483a16b0bb8865821bd.md is stale after subsequent code commits. Re-audit before any DONE stop.
- No Gradle/JUnit/Compose/device checks or APK builds were run. GitHub connector has no local command runner.

Exact next command:
- Search the recursive Git tree for Anime4KShaderCatalog/Manager, fetch their full implementations and all shader asset paths, then inspect PlayerPreferences, PlayerActivity MPV setup, PlayerViewModel, PlayerControls, and Player Settings for existing shader option/apply/remove support. Determine whether the manager is safe to wire or should remain an explicitly internal foundation.
